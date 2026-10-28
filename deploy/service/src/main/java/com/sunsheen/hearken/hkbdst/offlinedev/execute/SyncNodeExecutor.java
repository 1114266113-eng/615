package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 数据同步节点执行器：{@code sync / unstructured} 两类节点按 JSON 规格做「源表 → 目标表」搬运（设计 §5.4）。
 *
 * <p>脚本本身就是规格（脚本编辑器的 sync 模板已给出形态）：
 * <pre>
 * {
 *   "source": { "type": "hive", "connect_id": "ods", "table": "ods.ao_order", "partition": "dt = '${bizdate}'" },
 *   "target": { "type": "hive", "connect_id": "dwd", "table": "dwd.ao_task_di", "writeMode": "overwrite" },
 *   "columnMapping": [ { "source": "order_id", "target": "order_id" },
 *                      { "source": "amount",   "target": "total_amount" } ],
 *   "concurrency": 4
 * }
 * </pre>
 *
 * <p>连接口径：{@code source.connect_id} / {@code target.connect_id} 优先，未指定时用节点的
 * {@code target_connect_id}，仍为空则回落系统主库（与 SQL 节点、Excel 导入同一套解析）。
 * 条件取 {@code source.where}（没有则用 {@code source.partition}，支持 {@code ${bizdate}} 占位符）。
 *
 * <p>目标表不存在时先按字段映射自动建表（列类型取对应源字段的类型，见 {@link SyncTableCreator}），
 * 再执行导入；页面在目标表名手输成不存在的表时会把源字段锁定，保证建出来的表与源表结构一致。
 *
 * <p>{@code writeMode=overwrite} 会先清空目标表（整表 DELETE，随后插入），{@code append} 直接追加；
 * 写入按 {@value DevNodeConstants#SYNC_BATCH_SIZE} 行一批。
 *
 * <p>本期实现说明：{@code concurrency} 只作为规格读取并记日志，读写链路线性执行
 * （并发写同一目标表容易把目标库连接打满，收益也有限）；需要真正并发搬运时再在此类内扩展。
 */
@Service("DevSyncNodeExecutor")
public class SyncNodeExecutor implements DevNodeExecutor {

    /** 表名 / 字段名安全校验：只允许字母数字下划线、点（schema.table），杜绝 SQL 注入 */
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_$.]*$");

    @Autowired
    private DevTargetResolver targetResolver;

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

        String sourceTable = DevValues.str(source.getStr("table"));
        String targetTable = DevValues.str(target.getStr("table"));
        if (sourceTable.isEmpty() || targetTable.isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                    "同步规格的 source.table / target.table 必填");
        }
        if (!IDENTIFIER.matcher(sourceTable).matches() || !IDENTIFIER.matcher(targetTable).matches()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED,
                    "源表 / 目标表名称不合法：" + sourceTable + " / " + targetTable + "（只允许字母/数字/下划线/点）");
        }

        List<ColumnMapping> mappings;
        try {
            mappings = readMappings(spec, source, target, ctx);
        } catch (RuntimeException e) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, e.getMessage());
        }
        String condition = buildCondition(source, ctx);
        String writeMode = DevValues.str(target.getStr("writeMode")).isEmpty()
                ? "append" : DevValues.str(target.getStr("writeMode")).toLowerCase();
        int concurrency = DevValues.intValue(spec.get("concurrency"), 1);

        String sourceConnect = DevValues.firstNonEmpty(DevValues.str(source.getStr("connect_id")),
                ctx.getTask().getTargetConnectId());
        String targetConnect = DevValues.firstNonEmpty(DevValues.str(target.getStr("connect_id")),
                ctx.getTask().getTargetConnectId());

        DevTargetResolver.Target sourceTarget;
        DevTargetResolver.Target targetTarget;
        try {
            sourceTarget = targetResolver.resolve(sourceConnect);
            targetTarget = targetResolver.resolve(targetConnect);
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

        long readRows = 0;
        long writeRows = 0;
        boolean targetCreated = false;
        try (Connection sourceConnection = sourceTarget.getDataSource().getConnection();
             Connection targetConnection = targetTarget.getDataSource().getConnection()) {
            // 目标表不存在时先按字段映射建表，再导入：建表类型沿用对应源字段的类型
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
        } catch (Exception e) {
            String message = rootMessage(e);
            ctx.error("同步失败：" + message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        ctx.info("同步完成：读取 " + readRows + " 行，写入 " + writeRows + " 行");
        return DevNodeResult.ok(readRows, writeRows, DevNodeResult.metrics(
                "source_connect_id", sourceTarget.getConnectId(),
                "source_table", sourceTable,
                "target_connect_id", targetTarget.getConnectId(),
                "target_table", targetTable,
                "write_mode", writeMode,
                "target_created", targetCreated,
                "columns", mappings.size(),
                "read_rows", readRows,
                "write_rows", writeRows));
    }

    /**
     * 目标表不存在时按字段映射自动建表。
     *
     * <p>列类型取字段映射中对应源字段的类型（见 {@link SyncTableCreator}）。
     * 建表失败时再确认一次表是否已存在：并发执行同一流程时另一方可能刚建好表，
     * 这时直接继续导入，不把节点判失败。
     *
     * @return 本次是否真的新建了目标表
     */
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

    /** 字段映射：优先 columnMapping；没有时用 source.columns / target.columns 位置对齐 */
    private List<ColumnMapping> readMappings(JSONObject spec, JSONObject source, JSONObject target, DevNodeContext ctx) {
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
        List<String> targetColumns = columnList(target);
        if (sourceColumns.isEmpty()) {
            throw new RuntimeException("同步规格缺少 columnMapping，也没有 source.columns");
        }
        if (targetColumns.isEmpty()) {
            targetColumns = sourceColumns;
        }
        if (sourceColumns.size() != targetColumns.size()) {
            throw new RuntimeException("source.columns 与 target.columns 数量不一致（"
                    + sourceColumns.size() + " / " + targetColumns.size() + "）");
        }
        for (int i = 0; i < sourceColumns.size(); i++) {
            addMapping(mappings, sourceColumns.get(i), targetColumns.get(i));
        }
        ctx.info("未配置 columnMapping，按 source.columns / target.columns 位置对齐 " + mappings.size() + " 个字段");
        return mappings;
    }

    private void addMapping(List<ColumnMapping> mappings, String sourceColumn, String targetColumn) {
        String from = DevValues.str(sourceColumn);
        String to = DevValues.str(targetColumn);
        if (from.isEmpty()) {
            throw new RuntimeException("columnMapping 里存在未填写源字段的行");
        }
        if (to.isEmpty()) {
            to = from;
        }
        if (!IDENTIFIER.matcher(from).matches() || !IDENTIFIER.matcher(to).matches()) {
            throw new RuntimeException("字段名称不合法：" + from + " / " + to + "（只允许字母/数字/下划线/点）");
        }
        mappings.add(new ColumnMapping(from, to));
    }

    private List<String> columnList(JSONObject owner) {
        List<String> columns = new ArrayList<>();
        JSONArray array = owner.getJSONArray("columns");
        if (array == null) {
            return columns;
        }
        for (Object element : array) {
            String column = DevValues.str(element);
            if (!column.isEmpty()) {
                columns.add(column);
            }
        }
        return columns;
    }

    /** 抽取条件：source.where 优先，其次 source.partition（替换 ${bizdate} 等占位符） */
    private String buildCondition(JSONObject source, DevNodeContext ctx) {
        String condition = DevValues.str(source.getStr("where"));
        if (condition.isEmpty()) {
            condition = DevValues.str(source.getStr("partition"));
        }
        return condition.isEmpty() ? "" : ctx.resolvePlaceholders(condition);
    }

    private String joinColumns(List<ColumnMapping> mappings, boolean sourceSide) {
        List<String> columns = new ArrayList<>();
        for (ColumnMapping mapping : mappings) {
            columns.add(sourceSide ? mapping.source : mapping.target);
        }
        return String.join(", ", columns);
    }

    private String placeholders(int size) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < size; i++) {
            builder.append(i == 0 ? "?" : ", ?");
        }
        return builder.toString();
    }

    private long flush(PreparedStatement write, int pending, DevNodeContext ctx) throws Exception {
        int[] results = write.executeBatch();
        write.clearBatch();
        return results.length == 0 ? pending : results.length;
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    /** 源字段 → 目标字段 */
    private static final class ColumnMapping {
        private final String source;
        private final String target;

        private ColumnMapping(String source, String target) {
            this.source = source;
            this.target = target;
        }
    }
}
