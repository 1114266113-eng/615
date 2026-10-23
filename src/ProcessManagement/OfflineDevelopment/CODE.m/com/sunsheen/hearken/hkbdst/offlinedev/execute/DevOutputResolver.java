package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.ParsedReference;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 下游节点引用上游数据解析器（设计 §4.4、§5）：
 * 在执行期按引用解析上游输出为物理表名、标量值文本或元数据。
 */
@Service("DevOutputResolver")
public class DevOutputResolver {

    private static final Logger logger = LoggerFactory.getLogger(DevOutputResolver.class);

    @Autowired
    private DevNodeOutputStore outputStore;

    @Autowired
    private DevTargetResolver targetResolver;

    /**
     * 解析一个 ${up...} 引用为真实文本
     *
     * @param ref 引用表达式
     * @param ctx 当前执行节点上下文
     * @param upstreamCatalogMap 别名/ID 到节点 catalogId 的映射
     */
    public String resolve(ParsedReference ref, DevNodeContext ctx, Map<String, String> upstreamCatalogMap) {
        if (!ctx.hasRunContext()) {
            throw new RuntimeException("该脚本依赖上游数据[" + ref.getRaw() + "]，请在流程内运行（" + DevNodeConstants.ERR_TRIAL_NEEDS_FLOW + "）");
        }

        String aliasOrId = ref.getAliasOrId();
        String upstreamNodeId = upstreamCatalogMap != null ? upstreamCatalogMap.get(aliasOrId) : null;
        if (upstreamNodeId == null || upstreamNodeId.isEmpty()) {
            upstreamNodeId = aliasOrId;
        }

        DevNodeOutput output = outputStore.findActive(ctx.getFlowRunId(), upstreamNodeId, ref.getOutputName());
        if (output == null) {
            String msg = "读取上游[" + aliasOrId + "]输出失败：未找到可用的输出记录 " + ref.getOutputName();
            logger.error("{}（run_id={}）", msg, ctx.getFlowRunId());
            throw new RuntimeException(msg + "（" + DevNodeConstants.ERR_INPUT_MISSING + "）");
        }

        // 检查是否已过期
        if (output.getExpireDate() != null && output.getExpireDate().isBefore(LocalDateTime.now())) {
            String msg = "上游[" + aliasOrId + "]的输出已过期，请先重跑上游节点";
            logger.error("{}（run_id={}，output_id={}）", msg, ctx.getFlowRunId(), output.getOutputId());
            throw new RuntimeException(msg + "（" + DevNodeConstants.ERR_INPUT_EXPIRED + "）");
        }

        // 1. .table 表句柄引用
        if (ref.isTableSelector()) {
            boolean isScriptNode = ctx.getTask() != null &&
                    (DevNodeConstants.PYSPARK.equalsIgnoreCase(ctx.getTask().getNodeType())
                            || DevNodeConstants.PYTHON.equalsIgnoreCase(ctx.getTask().getNodeType())
                            || DevNodeConstants.SHELL.equalsIgnoreCase(ctx.getTask().getNodeType()));
            String currentConnect = ctx.getTask() == null ? "" : ctx.getTask().getTargetConnectId();
            if (!isScriptNode && !isSameConnection(output.getConnectId(), currentConnect)) {
                String msg = "本节点与上游[" + aliasOrId + "]不在同一执行库（上游="
                        + DevValues.firstNonEmpty(output.getConnectId(), "系统主库")
                        + "，当前=" + DevValues.firstNonEmpty(currentConnect, "系统主库")
                        + "），请改为数据同步节点的 upstream 源";
                logger.error(msg);
                throw new RuntimeException(msg + "（" + DevNodeConstants.ERR_CROSS_CONNECT + "）");
            }
            if (output.getTableName() == null || output.getTableName().isEmpty()) {
                if (output.isInline() && output.getInlineJson() != null) {
                    materializeInlineStaging(output);
                } else {
                    throw new RuntimeException("上游[" + aliasOrId + "]输出为内联数据，未生成物化表，无法使用 .table 引用（请将上游 output_mode 改为 table 或调低内联上限）");
                }
            }
            DevReferenceParser.validateIdentifier(output.getTableName());
            return output.getTableName();
        }

        // 2. .rows 行数引用
        if (ref.isRowsSelector()) {
            if (output.getRowCount() < 0) {
                throw new RuntimeException("读取上游[" + aliasOrId + "]输出失败：行数未统计（" + DevNodeConstants.ERR_INPUT_MISSING + "）");
            }
            return String.valueOf(output.getRowCount());
        }

        // 3. .columns 列清单引用
        if (ref.isColumnsSelector()) {
            List<String> colNames = extractColumnNames(output.getColumnJson());
            return String.join(", ", colNames);
        }

        // 4. 具体列引用（标量值或指定行标量）
        String colName = ref.getSelector();
        if (output.isInline()) {
            return resolveInlineColumnValue(output, aliasOrId, colName, ref.getRowIndex());
        } else {
            if (ref.getRowIndex() != null) {
                throw new RuntimeException("下标语法[i]仅支持内联输出，上游[" + aliasOrId + "]为物化表，无法使用下标访问（"
                        + DevNodeConstants.ERR_INPUT_MISSING + "）");
            }
            return resolveTableColumnValue(output, aliasOrId, colName);
        }
    }

    /**
     * 从内联 JSON 提取指定行与列的值
     */
    private String resolveInlineColumnValue(DevNodeOutput output, String alias, String colName, Integer rowIndex) {
        String json = output.getInlineJson();
        if (json == null || json.trim().isEmpty() || output.getRowCount() == 0) {
            throw new RuntimeException("上游[" + alias + "]结果为空，无法取值 " + colName + "（" + DevNodeConstants.ERR_INPUT_EMPTY + "）");
        }
        JSONArray array;
        try {
            array = JSONUtil.parseArray(json);
        } catch (Exception e) {
            throw new RuntimeException("解析上游[" + alias + "]内联数据失败: " + e.getMessage());
        }
        if (array.isEmpty()) {
            throw new RuntimeException("上游[" + alias + "]结果为空，无法取值 " + colName + "（" + DevNodeConstants.ERR_INPUT_EMPTY + "）");
        }
        int index = rowIndex == null ? 0 : rowIndex;
        if (index < 0 || index >= array.size()) {
            throw new RuntimeException("读取上游[" + alias + "]输出失败：第 " + index + " 行不存在（共 "
                    + array.size() + " 行）（" + DevNodeConstants.ERR_INPUT_MISSING + "）");
        }
        JSONObject row = array.getJSONObject(index);
        Object value = findValueIgnoreCase(row, colName);
        if (value == null && !containsKeyIgnoreCase(row, colName)) {
            throw new RuntimeException("读取上游[" + alias + "]输出失败：没有列 " + colName + "（" + DevNodeConstants.ERR_INPUT_MISSING + "）");
        }
        return DevReferenceParser.formatSqlValue(value);
    }

    /**
     * 从物化 staging 表查询第一行的列值
     */
    private String resolveTableColumnValue(DevNodeOutput output, String alias, String colName) {
        if (output.getRowCount() == 0) {
            throw new RuntimeException("上游[" + alias + "]结果为空，无法取值 " + colName + "（" + DevNodeConstants.ERR_INPUT_EMPTY + "）");
        }
        DevReferenceParser.validateIdentifier(colName);
        String sql = "SELECT " + colName + " FROM " + output.getTableName();
        try {
            DevTargetResolver.Target target = targetResolver.resolve(output.getConnectId());
            try (Connection conn = target.getDataSource().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setMaxRows(1);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Object val = rs.getObject(1);
                        return DevReferenceParser.formatSqlValue(val);
                    } else {
                        throw new RuntimeException("上游[" + alias + "]结果为空，无法取值 " + colName + "（" + DevNodeConstants.ERR_INPUT_EMPTY + "）");
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("从上游 staging 表查询列值失败: sql={}, error={}", sql, e.getMessage());
            throw new RuntimeException("读取上游[" + alias + "]输出失败：没有列 " + colName + " 或查询异常：" + e.getMessage()
                    + "（" + DevNodeConstants.ERR_INPUT_MISSING + "）");
        }
    }

    private boolean isSameConnection(String conn1, String conn2) {
        String c1 = normalizeConnectId(conn1);
        String c2 = normalizeConnectId(conn2);
        return c1.equalsIgnoreCase(c2);
    }

    private String normalizeConnectId(String connectId) {
        if (connectId == null || connectId.trim().isEmpty() || "default".equalsIgnoreCase(connectId.trim())) {
            return "";
        }
        return connectId.trim();
    }

    private List<String> extractColumnNames(String columnJson) {
        if (columnJson == null || columnJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JSONArray array = JSONUtil.parseArray(columnJson);
            List<String> names = new ArrayList<>();
            for (int i = 0; i < array.size(); i++) {
                JSONObject obj = array.getJSONObject(i);
                names.add(obj.getStr("name"));
            }
            return names;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Object findValueIgnoreCase(JSONObject obj, String key) {
        if (obj == null || key == null) return null;
        for (String k : obj.keySet()) {
            if (k.equalsIgnoreCase(key)) {
                return obj.get(k);
            }
        }
        return null;
    }

    private boolean containsKeyIgnoreCase(JSONObject obj, String key) {
        if (obj == null || key == null) return false;
        for (String k : obj.keySet()) {
            if (k.equalsIgnoreCase(key)) {
                return true;
            }
        }
        return false;
    }

    private synchronized void materializeInlineStaging(DevNodeOutput output) {
        if (output.getTableName() != null && !output.getTableName().isEmpty()) {
            return;
        }
        try {
            DevTargetResolver.Target target = targetResolver.resolve(output.getConnectId());
            List<DevStagingTables.ColumnMeta> columns = JSONUtil.toList(output.getColumnJson(), DevStagingTables.ColumnMeta.class);
            if (columns.isEmpty()) {
                throw new RuntimeException("内联输出缺少列元数据，无法物化 staging 表");
            }
            String tableName = DevStagingTables.stagingTableName(output.getRunId(), output.getNodeId(), output.getOutputName(), output.getAttemptNo());
            try (Connection conn = target.getDataSource().getConnection()) {
                DevStagingTables.createStagingTable(conn, tableName, columns);
                JSONArray array = JSONUtil.parseArray(output.getInlineJson());
                List<Map<String, Object>> rows = new ArrayList<>();
                for (int i = 0; i < array.size(); i++) {
                    rows.add(array.getJSONObject(i));
                }
                DevStagingTables.writeStagingTable(conn, tableName, columns, rows, null);
            }
            output.setTableName(tableName);
            output.setOutputKind(DevNodeConstants.OUTPUT_KIND_TABLE);
            logger.info("已按需将上游内联输出物化为 staging 表：{} ({} 行)", tableName, output.getRowCount());
        } catch (Exception e) {
            logger.error("按需物化上游 staging 表失败: {}", e.getMessage(), e);
            throw new RuntimeException("物化上游 staging 表失败：" + e.getMessage(), e);
        }
    }
}
