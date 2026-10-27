package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 数据同步节点执行器：{@code sync / unstructured} 两类节点按 JSON 规格做「源表 → 目标表」搬运（设计 §5.4、§6）。
 *
 * <p>一期增强：
 * <ul>
 *   <li>支持 {@code source.type=upstream}：从上游节点的输出（staging 物化表或内联 JSON）抽取数据；</li>
 *   <li>支持外部输出登记：将写入成功的目标表 {@code target.table} 登记为 {@code external} 输出，供下游继续引用。</li>
 * </ul>
 */
@Service("DevSyncNodeExecutor")
public class SyncNodeExecutor implements DevNodeExecutor {

    /** 表名 / 字段名安全校验：只允许字母数字下划线、点（schema.table），杜绝 SQL 注入 */
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_$.]*$");

    @Autowired
    private DevTargetResolver targetResolver;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Override
    public boolean supports(String nodeType) {
        return DevNodeConstants.SYNC_NODE_TYPES.contains(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String script = ctx.getTask().getCodeContent();
        if (script == null || script.trim().isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "节点未填写同步规格，无法执行");
        }

        JSONObject spec;
        try {
            spec = JSONUtil.parseObj(script);
        } catch (RuntimeException e) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                    "同步节点的脚本必须是 JSON 规格（source / target / columnMapping），解析失败：" + rootMessage(e));
        }
        JSONObject source = spec.getJSONObject("source");
        JSONObject target = spec.getJSONObject("target");
        if (source == null || target == null) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                    "同步规格缺少 source / target 节点，无法确定源表与目标表");
        }

        boolean isUpstreamSource = "upstream".equalsIgnoreCase(DevValues.str(source.getStr("type")));
        String sourceTable = DevValues.str(source.getStr("table"));
        String targetTable = DevValues.str(target.getStr("table"));

        if (targetTable.isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "同步规格的 target.table 必填");
        }
        if (!IDENTIFIER.matcher(targetTable).matches()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "目标表名称不合法：" + targetTable);
        }

        DevNodeOutput upOutput = null;
        String sourceConnect = null;

        if (isUpstreamSource) {
            String upstreamNode = DevValues.str(source.getStr("node"));
            if (upstreamNode.isEmpty()) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "source.type=upstream 时必须指定 source.node");
            }
            String outputName = DevValues.firstNonEmpty(source.getStr("output"), DevNodeConstants.DEFAULT_OUTPUT_NAME);
            String upstreamCatalogId = ctx.getUpstreamCatalogMap().get(upstreamNode);
            if (upstreamCatalogId == null || upstreamCatalogId.isEmpty()) {
                upstreamCatalogId = upstreamNode;
            }

            upOutput = outputStore.findActive(ctx.getFlowRunId(), upstreamCatalogId, outputName);
            if (upOutput == null) {
                return DevNodeResult.fail(DevNodeConstants.ERR_INPUT_MISSING,
                        "读取上游[" + upstreamNode + "]输出失败：未找到可用的输出记录 " + outputName);
            }
            if (upOutput.getExpireDate() != null && upOutput.getExpireDate().isBefore(LocalDateTime.now())) {
                return DevNodeResult.fail(DevNodeConstants.ERR_INPUT_EXPIRED,
                        "上游[" + upstreamNode + "]的输出已过期，请先重跑上游节点");
            }
            if (upOutput.isTable()) {
                sourceTable = upOutput.getTableName();
                sourceConnect = upOutput.getConnectId();
                if (sourceTable == null || sourceTable.isEmpty()) {
                    return DevNodeResult.fail(DevNodeConstants.ERR_INPUT_MISSING,
                            "上游[" + upstreamNode + "]输出没有表名，无法作为同步源");
                }
            }
        } else {
            if (sourceTable.isEmpty()) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "同步规格的 source.table 必填");
            }
            if (!IDENTIFIER.matcher(sourceTable).matches()) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "源表名称不合法：" + sourceTable);
            }
            sourceConnect = DevValues.firstNonEmpty(DevValues.str(source.getStr("connect_id")),
                    ctx.getTask().getTargetConnectId());
        }

        List<ColumnMapping> mappings;
        try {
            mappings = readMappings(spec, source, target, ctx, upOutput);
        } catch (RuntimeException e) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, e.getMessage());
        }

        String condition = buildCondition(source, ctx);
        String writeMode = DevValues.str(target.getStr("writeMode")).isEmpty()
                ? "append" : DevValues.str(target.getStr("writeMode")).toLowerCase();
        int concurrency = DevValues.intValue(spec.get("concurrency"), 1);
        String targetConnect = DevValues.firstNonEmpty(DevValues.str(target.getStr("connect_id")),
                ctx.getTask().getTargetConnectId());

        DevTargetResolver.Target targetTarget;
        try {
            targetTarget = targetResolver.resolve(targetConnect);
        } catch (RuntimeException e) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(e));
        }

        long readRows = 0;
        long writeRows = 0;
        boolean targetCreated = false;

        // 分流：如果上游输出是 inline，直接从内存 JSON 批量写目标库，无需打开源数据库连接
        if (isUpstreamSource && upOutput != null && upOutput.isInline()) {
            // 内联数据没有数据库上下文，source.where 无法求值：明确拒绝，避免“过滤条件被静默忽略”
            if (condition != null && !condition.isEmpty()) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                        "上游[" + DevValues.str(source.getStr("node")) + "]是内联输出（" + upOutput.getRowCount()
                                + " 行），不支持 source.where 过滤；请把上游交付形态改为 table，"
                                + "或删掉 where 并在 columnMapping 里自己排除不需要的列");
            }
            ctx.info("读取上游内联输出数据流进行同步（共 " + upOutput.getRowCount() + " 行）");
            try (Connection targetConnection = targetTarget.getDataSource().getConnection()) {
                targetCreated = ensureTargetTableForInline(targetConnection, targetTable, mappings, ctx);
                if ("overwrite".equals(writeMode)) {
                    ctx.warn("writeMode=overwrite：先清空目标表 " + targetTable + " 再写入");
                    try (PreparedStatement clear = targetConnection.prepareStatement("DELETE FROM " + targetTable)) {
                        clear.executeUpdate();
                    }
                }
                String insertSql = "INSERT INTO " + targetTable + " (" + joinColumns(mappings, false) + ") VALUES ("
                        + placeholders(mappings.size()) + ")";
                JSONArray array = JSONUtil.parseArray(upOutput.getInlineJson());
                // 预检：内联首行必须包含全部映射源字段，避免写入时静默填 null
                if (!array.isEmpty() && array.get(0) instanceof JSONObject) {
                    JSONObject first = array.getJSONObject(0);
                    List<String> missing = new ArrayList<>();
                    for (ColumnMapping mapping : mappings) {
                        if (!containsKeyIgnoreCase(first, mapping.source)) {
                            missing.add(mapping.source);
                        }
                    }
                    if (!missing.isEmpty()) {
                        return DevNodeResult.fail(DevNodeConstants.ERR_INPUT_MISSING,
                                "上游内联输出缺少源字段：" + String.join(", ", missing)
                                        + "；请检查 columnMapping 或上游输出列");
                    }
                }
                readRows = array.size();
                try (PreparedStatement write = targetConnection.prepareStatement(insertSql)) {
                    int pending = 0;
                    for (int i = 0; i < array.size(); i++) {
                        JSONObject row = array.getJSONObject(i);
                        for (int colIndex = 0; colIndex < mappings.size(); colIndex++) {
                            String srcCol = mappings.get(colIndex).source;
                            Object val = getFieldIgnoreCase(row, srcCol);
                            write.setObject(colIndex + 1, val);
                        }
                        write.addBatch();
                        pending++;
                        if (pending >= DevNodeConstants.SYNC_BATCH_SIZE) {
                            writeRows += flush(write, pending, ctx);
                            pending = 0;
                        }
                    }
                    if (pending > 0) {
                        writeRows += flush(write, pending, ctx);
                    }
                }
            } catch (Exception e) {
                String message = "目标库[" + targetTarget.getConnectId() + "]写入失败：" + rootMessage(e);
                ctx.error("同步失败：" + message);
                return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, message);
            }
        } else {
            // 普通表到表搬运（包括上游 staging 表）
            DevTargetResolver.Target sourceTarget;
            try {
                sourceTarget = targetResolver.resolve(sourceConnect);
            } catch (RuntimeException e) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(e));
            }

            ctx.info("源库：" + sourceTarget.getConnectId() + (sourceTarget.isFallbackDefault() ? "（未指定，使用系统主库）" : "")
                    + "，源表：" + sourceTable);
            ctx.info("目标库：" + targetTarget.getConnectId() + (targetTarget.isFallbackDefault() ? "（未指定，使用系统主库）" : "")
                    + "，目标表：" + targetTable + "，写入方式：" + writeMode);
            if (condition != null && !condition.isEmpty()) {
                ctx.info("抽取条件：" + condition);
            }
            if (concurrency > 1) {
                ctx.info("规格里 concurrency=" + concurrency + "，本期读写按单线程批量执行（避免目标库连接被打满）");
            }

            String selectSql = "SELECT " + joinColumns(mappings, true) + " FROM " + sourceTable
                    + (condition == null || condition.isEmpty() ? "" : " WHERE " + condition);
            String insertSql = "INSERT INTO " + targetTable + " (" + joinColumns(mappings, false) + ") VALUES ("
                    + placeholders(mappings.size()) + ")";

            // 三期：跨库搬运的连接级预检（源表/字段、目标库可达、同表自搬运）
            if (sameConnect(sourceTarget.getConnectId(), targetTarget.getConnectId())
                    && sourceTable.equalsIgnoreCase(targetTable)) {
                return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                        "同步的源表与目标表相同（" + targetTable + "），会造成自我覆盖/重复追加；"
                                + "请检查 source / target 配置");
            }

            try (Connection sourceConnection = sourceTarget.getDataSource().getConnection();
                 Connection targetConnection = targetTarget.getDataSource().getConnection()) {
                preflightSource(sourceConnection, sourceTarget, sourceTable, mappings);
                targetCreated = ensureTargetTable(targetConnection, targetTable, sourceConnection, sourceTable,
                        mappings, ctx);
                if ("overwrite".equals(writeMode)) {
                    ctx.warn("writeMode=overwrite：先清空目标表 " + targetTable + " 再写入");
                    try (PreparedStatement clear = targetConnection.prepareStatement("DELETE FROM " + targetTable)) {
                        clear.executeUpdate();
                    }
                }
                try (PreparedStatement read = sourceConnection.prepareStatement(selectSql);
                     ResultSet resultSet = read.executeQuery();
                     PreparedStatement write = targetConnection.prepareStatement(insertSql)) {
                    int pending = 0;
                    while (resultSet.next()) {
                        readRows++;
                        for (int index = 1; index <= mappings.size(); index++) {
                            write.setObject(index, resultSet.getObject(index));
                        }
                        write.addBatch();
                        pending++;
                        if (pending >= DevNodeConstants.SYNC_BATCH_SIZE) {
                            writeRows += flush(write, pending, ctx);
                            pending = 0;
                        }
                    }
                    if (pending > 0) {
                        writeRows += flush(write, pending, ctx);
                    }
                }
            } catch (SyncFailure e) {
                ctx.error("同步预检未通过：" + e.getMessage());
                return DevNodeResult.fail(e.code, e.getMessage());
            } catch (Exception e) {
                String message = "目标库[" + targetTarget.getConnectId() + "]同步失败：" + rootMessage(e);
                ctx.error(message);
                return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, message);
            }
        }

        // 登记 external 输出句柄（同步节点的目标表默认作为外部业务表输出）
        String outputProvider = ctx.getTask().getOutputProvider();
        if (!DevNodeConstants.OUTPUT_PROVIDER_NONE.equalsIgnoreCase(outputProvider)) {
            DevNodeOutput out = new DevNodeOutput();
            out.setOutputName(DevNodeConstants.DEFAULT_OUTPUT_NAME);
            out.setOutputKind(DevNodeConstants.OUTPUT_KIND_TABLE);
            out.setProvider(DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL);
            out.setManaged(DevNodeConstants.OUTPUT_MANAGED_EXTERNAL);
            out.setStatus(DevNodeConstants.OUTPUT_STATUS_CREATING);
            out.setConnectId(targetTarget.getConnectId());
            out.setTableName(targetTable);
            out.setRowCount(writeRows);
            ctx.declareOutput(out);
            if (ctx.hasRunContext()) {
                outputStore.insert(out);
            }
            ctx.info("同步目标表已自动登记为 external 输出句柄：" + targetTable);
        }

        ctx.info("同步完成：读取 " + readRows + " 行，写入 " + writeRows + " 行");
        return DevNodeResult.ok(readRows, writeRows, DevNodeResult.metrics(
                "source_connect_id", sourceConnect,
                "source_table", sourceTable,
                "target_connect_id", targetTarget.getConnectId(),
                "target_table", targetTable,
                "write_mode", writeMode,
                "target_created", targetCreated,
                "columns", mappings.size(),
                "read_rows", readRows,
                "write_rows", writeRows), ctx.getDeclaredOutputs());
    }

    /** 源端预检：源表存在、映射字段都能读到（用 WHERE 1=0 让数据库自己校验，避免方言差异） */
    private void preflightSource(Connection sourceConnection, DevTargetResolver.Target sourceTarget,
                                 String sourceTable, List<ColumnMapping> mappings) {
        String sourceLabel = sourceTarget.getConnectId() + (sourceTarget.isFallbackDefault() ? "（系统主库）" : "");
        if (!SyncTableCreator.exists(sourceConnection, sourceTable)) {
            throw new SyncFailure(DevNodeConstants.ERR_INPUT_MISSING,
                    "源库[" + sourceLabel + "]中找不到源表 " + sourceTable
                            + "（上游输出表可能已被清理，请重跑上游节点）");
        }
        String sql = "SELECT " + joinColumns(mappings, true) + " FROM " + sourceTable + " WHERE 1 = 0";
        try (Statement stmt = sourceConnection.createStatement()) {
            stmt.executeQuery(sql).close();
        } catch (SQLException e) {
            throw new SyncFailure(DevNodeConstants.ERR_INPUT_MISSING,
                    "源库[" + sourceLabel + "]预检失败：源表 " + sourceTable + " 缺少映射字段或不可读（"
                            + rootMessage(e) + "）");
        }
    }

    private boolean sameConnect(String left, String right) {
        return normalizeConnect(left).equalsIgnoreCase(normalizeConnect(right));
    }

    private String normalizeConnect(String connectId) {
        String text = connectId == null ? "" : connectId.trim();
        return "default".equalsIgnoreCase(text) ? "" : text;
    }

    private boolean containsKeyIgnoreCase(JSONObject obj, String key) {
        if (obj == null || key == null) {
            return false;
        }
        for (String field : obj.keySet()) {
            if (field.equalsIgnoreCase(key)) {
                return true;
            }
        }
        return false;
    }

    /** 预检失败：带错误码，便于区分 INPUT_* 与 OUTPUT_* */
    private static final class SyncFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final String code;

        private SyncFailure(String code, String message) {
            super(message);
            this.code = code;
        }
    }

    private boolean ensureTargetTableForInline(Connection targetConnection, String targetTable,
                                              List<ColumnMapping> mappings, DevNodeContext ctx) throws SQLException {
        if (SyncTableCreator.exists(targetConnection, targetTable)) {
            return false;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(targetTable).append(" (");
        for (int i = 0; i < mappings.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(mappings.get(i).target).append(" VARCHAR(4000)");
        }
        sb.append(")");
        try (Statement stmt = targetConnection.createStatement()) {
            stmt.executeUpdate(sb.toString());
        }
        ctx.info("目标表 " + targetTable + " 不存在，已按内联字段自动建表");
        return true;
    }

    private Object getFieldIgnoreCase(JSONObject obj, String field) {
        if (obj == null || field == null) return null;
        for (String k : obj.keySet()) {
            if (k.equalsIgnoreCase(field)) {
                return obj.get(k);
            }
        }
        return null;
    }

    private boolean ensureTargetTable(Connection targetConnection, String targetTable,
                                      Connection sourceConnection, String sourceTable,
                                      List<ColumnMapping> mappings, DevNodeContext ctx) throws SQLException {
        if (SyncTableCreator.exists(targetConnection, targetTable)) {
            return false;
        }
        List<String> sourceColumns = new ArrayList<>();
        List<String> targetColumns = new ArrayList<>();
        for (ColumnMapping mapping : mappings) {
            sourceColumns.add(mapping.source);
            targetColumns.add(mapping.target);
        }
        String ddl;
        try {
            ddl = SyncTableCreator.create(targetConnection, targetTable, targetColumns,
                    sourceConnection, sourceTable, sourceColumns);
        } catch (SQLException e) {
            if (SyncTableCreator.exists(targetConnection, targetTable)) {
                ctx.warn("目标表 " + targetTable + " 在自动建表时已存在（并发建表），直接继续写入");
                return false;
            }
            throw new SQLException("目标表[" + targetTable + "]不存在，自动建表失败：" + rootMessage(e), e);
        }
        ctx.info("目标表 " + targetTable + " 不存在，已按源字段类型自动建表：" + ddl);
        return true;
    }

    private List<ColumnMapping> readMappings(JSONObject spec, JSONObject source, JSONObject target,
                                             DevNodeContext ctx, DevNodeOutput upOutput) {
        List<ColumnMapping> mappings = new ArrayList<>();
        JSONArray mapping = spec.getJSONArray("columnMapping");
        if (mapping != null && !mapping.isEmpty()) {
            for (Object element : mapping) {
                JSONObject item = element instanceof JSONObject ? (JSONObject) element : null;
                if (item == null) {
                    throw new RuntimeException("columnMapping 的每一项必须是对象：{source, target}");
                }
                addMapping(mappings, item.getStr("source"), item.getStr("target"));
            }
            if (mappings.isEmpty()) {
                throw new RuntimeException("columnMapping 里没有有效的字段映射");
            }
            return mappings;
        }

        List<String> sourceColumns = columnList(source);
        if (sourceColumns.isEmpty() && upOutput != null && upOutput.getColumnJson() != null) {
            try {
                JSONArray cols = JSONUtil.parseArray(upOutput.getColumnJson());
                for (int i = 0; i < cols.size(); i++) {
                    sourceColumns.add(cols.getJSONObject(i).getStr("name"));
                }
            } catch (Exception ignored) {
            }
        }

        List<String> targetColumns = columnList(target);
        if (sourceColumns.isEmpty()) {
            throw new RuntimeException("同步规格缺少 columnMapping，也没有 source.columns");
        }
        if (targetColumns.isEmpty()) {
            targetColumns = sourceColumns;
        }
        if (sourceColumns.size() != targetColumns.size()) {
            throw new RuntimeException("source.columns 与 target.columns 数量不一致（"
                    + sourceColumns.size() + " vs " + targetColumns.size() + "），无法按位置对齐");
        }
        for (int i = 0; i < sourceColumns.size(); i++) {
            addMapping(mappings, sourceColumns.get(i), targetColumns.get(i));
        }
        return mappings;
    }

    private void addMapping(List<ColumnMapping> mappings, String sourceCol, String targetCol) {
        String s = DevValues.str(sourceCol);
        String t = DevValues.str(targetCol);
        if (s.isEmpty() || t.isEmpty()) {
            throw new RuntimeException("字段映射的 source / target 不能为空");
        }
        if (!IDENTIFIER.matcher(s).matches() || !IDENTIFIER.matcher(t).matches()) {
            throw new RuntimeException("字段名称不合法：" + s + " -> " + t + "（只允许字母/数字/下划线）");
        }
        mappings.add(new ColumnMapping(s, t));
    }

    private List<String> columnList(JSONObject node) {
        List<String> columns = new ArrayList<>();
        if (node == null) {
            return columns;
        }
        JSONArray array = node.getJSONArray("columns");
        if (array == null || array.isEmpty()) {
            return columns;
        }
        for (Object item : array) {
            String col = DevValues.str(item);
            if (!col.isEmpty()) {
                columns.add(col);
            }
        }
        return columns;
    }

    private String buildCondition(JSONObject source, DevNodeContext ctx) {
        String where = DevValues.str(source.getStr("where"));
        if (where.isEmpty()) {
            where = DevValues.str(source.getStr("partition"));
        }
        if (where.isEmpty()) {
            return null;
        }
        return ctx.resolvePlaceholders(where);
    }

    private String joinColumns(List<ColumnMapping> mappings, boolean source) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mappings.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(source ? mappings.get(i).source : mappings.get(i).target);
        }
        return sb.toString();
    }

    private String placeholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(", ");
            sb.append("?");
        }
        return sb.toString();
    }

    private int flush(PreparedStatement write, int pending, DevNodeContext ctx) throws SQLException {
        write.executeBatch();
        ctx.info("已写入 " + pending + " 行");
        return pending;
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    private static final class ColumnMapping {
        private final String source;
        private final String target;

        private ColumnMapping(String source, String target) {
            this.source = source;
            this.target = target;
        }
    }
}
