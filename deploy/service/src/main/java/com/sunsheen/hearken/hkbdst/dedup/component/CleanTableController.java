package com.sunsheen.hearken.hkbdst.dedup.component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.dedup.service.CleanFlowSupport;

/**
 * DW 数据仓库「数据清洗」分类：列出清洗生成的结果表，并支持按表名分页查看数据。
 *
 * <p>结果表来源：BDST_DEDUP_TRACE_RUN（数据去重 / 复杂规则 / 大模型清洗 / 格式转换 / 异常检测）。
 */
@RestController
@RequestMapping("/data")
public class CleanTableController {

    private static final Logger log = LoggerFactory.getLogger(CleanTableController.class);

    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    private static final String DEFAULT_CLEAN_DS = "hkbdstods";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    private CleanFlowSupport cleanFlowSupport;

    /** 清洗结果表列表（按表名去重，取最近一次执行信息；带发布状态） */
    @PostMapping("/CleanTableQuery")
    public Map<String, Object> query(@RequestBody(required = false) Map<String, Object> body) {
        try {
            JdbcTemplate jt = new JdbcTemplate(bizDataSource());
            String sql = "SELECT x.CLEAN_TABLE, x.FLOW_ID, x.FLOW_NAME, x.TRACE_TYPE, x.OUTPUT_ROWS, x.CREATED_TIME, "
                    + "x.SNAPSHOT_DS, x.SNAPSHOT_DB_TYPE, p.PUBLISH_STATE, p.PUBLISH_TIME FROM ("
                    + "SELECT t.CLEAN_TABLE, t.FLOW_ID, t.FLOW_NAME, t.TRACE_TYPE, t.OUTPUT_ROWS, t.CREATED_TIME, "
                    + "t.SNAPSHOT_DS, t.SNAPSHOT_DB_TYPE, "
                    + "ROW_NUMBER() OVER (PARTITION BY t.CLEAN_TABLE ORDER BY t.CREATED_TIME DESC) AS RN "
                    + "FROM BDST_DEDUP_TRACE_RUN t "
                    + "WHERE t.CLEAN_TABLE IS NOT NULL AND t.CLEAN_TABLE <> '') x "
                    + "LEFT JOIN BDST_CLEAN_TABLE_PUBLISH p ON p.CLEAN_TABLE = x.CLEAN_TABLE "
                    + "WHERE x.RN = 1 "
                    + "ORDER BY x.CREATED_TIME DESC";
            List<Map<String, Object>> rows = jt.query(sql, (rs, i) -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("table_name", rs.getString("CLEAN_TABLE"));
                row.put("flow_id", rs.getString("FLOW_ID"));
                row.put("flow_name", rs.getString("FLOW_NAME"));
                String traceType = rs.getString("TRACE_TYPE");
                row.put("clean_type", cleanTypeLabel(traceType));
                row.put("row_count", rs.getObject("OUTPUT_ROWS"));
                row.put("updated_at", rs.getObject("CREATED_TIME"));
                row.put("ds", rs.getString("SNAPSHOT_DS"));
                row.put("db_type", rs.getString("SNAPSHOT_DB_TYPE"));
                row.put("publish_state", rs.getString("PUBLISH_STATE"));
                row.put("publish_time", rs.getObject("PUBLISH_TIME"));
                return row;
            });
            return ok(rows);
        } catch (Exception e) {
            log.error("查询清洗结果表失败", e);
            return fail(e.getMessage());
        }
    }

    /** 发布清洗结果表 */
    @PostMapping("/CleanTablePublish")
    public Map<String, Object> publish(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String table = validTable(body);
            JdbcTemplate jt = new JdbcTemplate(bizDataSource());
            java.sql.Timestamp now = new java.sql.Timestamp(System.currentTimeMillis());
            int updated = jt.update("UPDATE BDST_CLEAN_TABLE_PUBLISH SET PUBLISH_STATE = '20', PUBLISH_TIME = ? "
                    + "WHERE CLEAN_TABLE = ?", now, table);
            if (updated == 0) {
                jt.update("INSERT INTO BDST_CLEAN_TABLE_PUBLISH (CLEAN_TABLE, FLOW_ID, FLOW_NAME, PUBLISH_STATE, PUBLISH_TIME) "
                                + "VALUES (?, ?, ?, '20', ?)",
                        table, str(body, "flow_id"), str(body, "flow_name"), now);
            }
            return ok(null);
        } catch (Exception e) {
            log.error("发布清洗结果表失败", e);
            return fail(e.getMessage());
        }
    }

    /** 撤回清洗结果表 */
    @PostMapping("/CleanTableUnpublish")
    public Map<String, Object> unpublish(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String table = validTable(body);
            JdbcTemplate jt = new JdbcTemplate(bizDataSource());
            jt.update("UPDATE BDST_CLEAN_TABLE_PUBLISH SET PUBLISH_STATE = '00', PUBLISH_TIME = ? WHERE CLEAN_TABLE = ?",
                    new java.sql.Timestamp(System.currentTimeMillis()), table);
            return ok(null);
        } catch (Exception e) {
            log.error("撤回清洗结果表失败", e);
            return fail(e.getMessage());
        }
    }

    /** 校验并返回规范化表名 */
    private String validTable(Map<String, Object> body) {
        String table = str(body, "table_name").toUpperCase();
        if (table.isEmpty() || !table.matches("[A-Za-z0-9_]{1,100}")) {
            throw new IllegalArgumentException("表名不合法：" + table);
        }
        return table;
    }

    /** 清洗结果表数据分页 */
    @PostMapping("/CleanTableData")
    public Map<String, Object> data(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String table = str(body, "table_name").toUpperCase();
            if (table.isEmpty() || !table.matches("[A-Za-z0-9_]{1,100}")) {
                throw new IllegalArgumentException("表名不合法：" + table);
            }
            int pageNum = Math.max(1, intVal(body, "pageNum", 1));
            int pageSize = Math.max(1, Math.min(200, intVal(body, "pageSize", 10)));
            int offset = (pageNum - 1) * pageSize;

            String dsName = resolveCleanDs(table);
            JdbcTemplate jt = new JdbcTemplate(requireDataSource(dsName));
            String quoted = "\"" + table + "\"";
            Long count = jt.queryForObject("SELECT COUNT(*) FROM " + quoted, Long.class);
            long total = count == null ? 0L : count;

            // 先读取物理字段名
            List<String> columnNames = new ArrayList<>();
            jt.query("SELECT * FROM " + quoted + " WHERE 1=0", rs -> {
                ResultSetMetaData md = rs.getMetaData();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    columnNames.add(md.getColumnName(i));
                }
                return null;
            });
            // 字段中文注释：优先取来源表（如 FLIGHT_CONTROL_DATA）的元数据名称
            Map<String, String> columnComments = loadColumnComments(table, columnNames);
            List<Map<String, Object>> columns = new ArrayList<>();
            for (String columnName : columnNames) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("columnName", columnName);
                col.put("comment", columnComments.getOrDefault(columnName.toLowerCase(), columnName));
                columns.add(col);
            }

            List<Map<String, Object>> rows = jt.query(
                    "SELECT * FROM " + quoted + " OFFSET " + offset + " ROWS FETCH NEXT " + pageSize + " ROWS ONLY",
                    rs -> {
                        List<Map<String, Object>> list = new ArrayList<>();
                        ResultSetMetaData md = rs.getMetaData();
                        int columnCount = md.getColumnCount();
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= columnCount; i++) {
                                row.put(md.getColumnName(i).toLowerCase(), safeValue(rs, i));
                            }
                            list.add(row);
                        }
                        return list;
                    });

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("data", rows);
            result.put("columns", columns);
            result.put("totalCount", total);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            return ok(result);
        } catch (Exception e) {
            log.error("查询清洗结果表数据失败", e);
            return fail(e.getMessage());
        }
    }

    /**
     * 删除查看数据弹窗中勾选的行。
     *
     * <p>入参二选一：
     * <ul>
     *   <li>table_name：清洗结果表（按表名解析数据源）；</li>
     *   <li>connect_id + table_code：资料集的目标库连接与物理表名。</li>
     * </ul>
     * 逐行按 ROWID 精确删除一条匹配记录，避免重复行被整批删掉。
     */
    @PostMapping("/RowDataDelete")
    @SuppressWarnings("unchecked")
    public Map<String, Object> deleteRows(@RequestBody(required = false) Map<String, Object> body) {
        try {
            List<Map<String, Object>> rows = body == null
                    ? null : (List<Map<String, Object>>) body.get("rows");
            if (rows == null || rows.isEmpty()) {
                throw new IllegalArgumentException("请先勾选要删除的数据");
            }

            DeleteTarget target = resolveDeleteTarget(body);
            String quoted = "\"" + target.table + "\"";
            int deleted = 0;
            try (Connection conn = target.ds.getConnection()) {
                for (Map<String, Object> row : rows) {
                    if (row == null) {
                        continue;
                    }
                    StringBuilder where = new StringBuilder();
                    List<Object> args = new ArrayList<>();
                    for (Map.Entry<String, Object> entry : row.entrySet()) {
                        String key = entry.getKey();
                        if (key == null || key.startsWith("__")) {
                            continue;
                        }
                        String actual = target.columnByUpper.get(key.toUpperCase());
                        if (actual == null) {
                            continue;
                        }
                        if (cleanFlowSupport.isLobColumn(target.typeByUpper.get(key.toUpperCase()))) {
                            continue;
                        }
                        if (where.length() > 0) {
                            where.append(" AND ");
                        }
                        Object value = entry.getValue();
                        if (value == null) {
                            where.append('"').append(actual).append("\" IS NULL");
                        } else {
                            where.append('"').append(actual).append("\" = ?");
                            args.add(value);
                        }
                    }
                    if (where.length() == 0) {
                        continue;
                    }
                    String sql = "DELETE FROM " + quoted + " WHERE ROWID IN (SELECT ROWID FROM "
                            + quoted + " WHERE " + where + " AND ROWNUM = 1)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        for (int i = 0; i < args.size(); i++) {
                            ps.setObject(i + 1, args.get(i));
                        }
                        deleted += ps.executeUpdate();
                    }
                }
            }
            log.info("删除查看数据行完成 table={}, 请求={}, 实际删除={}", target.table, rows.size(), deleted);
            return ok(deleteResult(true, target.table, deleted, null));
        } catch (Exception e) {
            log.error("删除查看数据行失败", e);
            return fail(e.getMessage());
        }
    }

    /** 清空数据集（物理表）中的全部数据 */
    @PostMapping("/RowDataClear")
    public Map<String, Object> clearRows(@RequestBody(required = false) Map<String, Object> body) {
        try {
            DeleteTarget target = resolveDeleteTarget(body);
            int deleted;
            try (Connection conn = target.ds.getConnection();
                 Statement st = conn.createStatement()) {
                deleted = st.executeUpdate("DELETE FROM \"" + target.table + "\"");
            }
            log.info("清空数据集数据完成 table={}, 删除={}", target.table, deleted);
            return ok(deleteResult(true, target.table, deleted, null));
        } catch (Exception e) {
            log.error("清空数据集数据失败", e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> deleteResult(boolean success, String table, int deleted, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("table", table);
        result.put("deleted", deleted);
        if (!success) {
            result.put("message", message);
        }
        return result;
    }

    /** 删除/清空的目标：数据源 + 物理表 + 列信息（支持资料集、清洗结果表、连接+表名三种方式） */
    private DeleteTarget resolveDeleteTarget(Map<String, Object> body) throws Exception {
        String datasetId = str(body, "dataset_id");
        String tableName = str(body, "table_name").toUpperCase();
        DeleteTarget target = new DeleteTarget();
        if (!datasetId.isEmpty()) {
            // 资料集查看：以资料集记录里的目标库连接与物理表名为准
            List<Map<String, Object>> records = new JdbcTemplate(bizDataSource()).queryForList(
                    "SELECT TABLE_CODE, TARGET_CONNECT_ID FROM BDST_RESCATALOG_RECORD"
                            + " WHERE RESCATALOG_RECORD_ID = ?", datasetId);
            String tableCode = "";
            String connectId = "";
            if (!records.isEmpty()) {
                tableCode = cleanFlowSupport.getStr(records.get(0), "table_code");
                connectId = cleanFlowSupport.getStr(records.get(0), "target_connect_id");
            }
            if (tableCode.isEmpty() || connectId.isEmpty()) {
                throw new IllegalArgumentException("数据集未发布或缺少目标库配置：" + datasetId);
            }
            fillByConnect(target, connectId, tableCode);
        } else if (!tableName.isEmpty()) {
            if (!tableName.matches("[A-Za-z0-9_]{1,100}")) {
                throw new IllegalArgumentException("表名不合法：" + tableName);
            }
            target.table = tableName;
            target.ds = requireDataSource(resolveCleanDs(tableName));
            readColumnMeta(target.ds, tableName, target.columnByUpper, target.typeByUpper);
        } else {
            String connectId = str(body, "connect_id");
            String tableCode = str(body, "table_code");
            if (connectId.isEmpty() || tableCode.isEmpty()) {
                throw new IllegalArgumentException("缺少目标库或表信息");
            }
            fillByConnect(target, connectId, tableCode);
        }
        return target;
    }

    private void fillByConnect(DeleteTarget target, String connectId, String tableCode) {
        Map<String, Object> connect = cleanFlowSupport.getConnect(connectId);
        String dbType = cleanFlowSupport.getStr(connect, "database_type").toLowerCase();
        String dbSchema = cleanFlowSupport.getStr(connect, "db_schema");
        target.ds = cleanFlowSupport.resolveDataSource(dbSchema, dbType);
        CleanFlowSupport.TableMeta meta = cleanFlowSupport.resolveTableMeta(target.ds, tableCode);
        if (meta == null) {
            throw new IllegalArgumentException("目标库中不存在表：" + tableCode);
        }
        target.table = meta.tableName;
        target.columnByUpper.putAll(meta.columnByUpper);
        target.typeByUpper.putAll(meta.typeByUpper);
    }

    private static class DeleteTarget {
        private DataSource ds;
        private String table;
        private final Map<String, String> columnByUpper = new HashMap<>();
        private final Map<String, String> typeByUpper = new HashMap<>();
    }

    /** 读取物理表列名与类型（清洗结果表删除时用于拼条件、跳过 LOB 字段） */
    private void readColumnMeta(DataSource ds, String table,
                                Map<String, String> columnByUpper, Map<String, String> typeByUpper) throws Exception {
        try (Connection conn = ds.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM \"" + table + "\" WHERE 1=0")) {
            ResultSetMetaData md = rs.getMetaData();
            for (int i = 1; i <= md.getColumnCount(); i++) {
                String column = md.getColumnName(i);
                columnByUpper.put(column.toUpperCase(), column);
                typeByUpper.put(column.toUpperCase(), md.getColumnTypeName(i));
            }
        }
    }

    /** 读取清洗结果表字段的中文注释：优先匹配来源表的元数据 */
    private Map<String, String> loadColumnComments(String table, List<String> columnNames) {
        Map<String, String> comments = new java.util.HashMap<>();
        Map<String, String> preferred = new java.util.HashMap<>();
        try {
            String sourceTable = resolveSourceTable(table);
            List<Map<String, Object>> rows = new JdbcTemplate(bizDataSource()).queryForList(
                    "SELECT METADATA_CODE, METADATA_NAME, SOURCE_TABLE FROM BDST_METADATA");
            // 按来源表分组，便于按字段覆盖率挑选最匹配的来源表
            Map<String, Map<String, String>> bySource = new java.util.HashMap<>();
            for (Map<String, Object> row : rows) {
                String code = str(row, "METADATA_CODE").toLowerCase();
                String name = str(row, "METADATA_NAME");
                String source = str(row, "SOURCE_TABLE");
                if (code.isEmpty() || name.isEmpty()) {
                    continue;
                }
                String current = comments.get(code);
                if (current == null || (!hasChinese(current) && hasChinese(name))) {
                    comments.put(code, name);
                }
                if (!source.isEmpty()) {
                    bySource.computeIfAbsent(source.toUpperCase(), k -> new java.util.HashMap<>())
                            .putIfAbsent(code, name);
                }
            }
            if (sourceTable.isEmpty()) {
                // 未记录来源表时，按字段覆盖率选择最匹配的来源表
                int bestMatch = 0;
                for (Map.Entry<String, Map<String, String>> entry : bySource.entrySet()) {
                    int match = 0;
                    for (String column : columnNames) {
                        if (entry.getValue().containsKey(column.toLowerCase())) {
                            match++;
                        }
                    }
                    if (match > bestMatch) {
                        bestMatch = match;
                        sourceTable = entry.getKey();
                    }
                }
            }
            if (!sourceTable.isEmpty()) {
                Map<String, String> sourceNames = bySource.get(sourceTable.toUpperCase());
                if (sourceNames != null) {
                    preferred.putAll(sourceNames);
                }
            }
            comments.putAll(preferred);
        } catch (Exception e) {
            log.warn("读取清洗表字段注释失败 table={}：{}", table, e.getMessage());
        }
        return comments;
    }

    /** 解析清洗结果表对应的来源表：优先取追踪记录，其次按表名前缀推断 */
    private String resolveSourceTable(String table) {
        try {
            List<Map<String, Object>> rows = new JdbcTemplate(bizDataSource()).queryForList(
                    "SELECT SOURCE_TABLE FROM BDST_DEDUP_TRACE_RUN WHERE CLEAN_TABLE = ? "
                            + "ORDER BY CREATED_TIME DESC",
                    table);
            if (!rows.isEmpty()) {
                String source = str(rows.get(0), "SOURCE_TABLE");
                if (!source.isEmpty()) {
                    return source;
                }
            }
        } catch (Exception e) {
            log.warn("读取清洗表来源失败 table={}：{}", table, e.getMessage());
        }
        String upper = table.toUpperCase();
        for (String marker : new String[]{"_DEDUP_", "_TRANS_RULE_", "_CLEAN_BIZPROCESS", "_CLEAN_"}) {
            int index = upper.indexOf(marker);
            if (index > 0) {
                return upper.substring(0, index);
            }
        }
        return "";
    }

    private boolean hasChinese(String text) {
        return text != null && text.codePoints().anyMatch(cp -> cp >= 0x4E00 && cp <= 0x9FA5);
    }

    /**
     * 将数据库字段值转换为可安全序列化为 JSON 的类型。
     * 达梦的 CLOB/BLOB 等驱动对象直接返回会导致 Jackson 无限递归。
     */
    private Object safeValue(java.sql.ResultSet rs, int index) throws java.sql.SQLException {
        Object value = rs.getObject(index);
        if (value == null) {
            return null;
        }
        if (value instanceof java.sql.Clob clob) {
            try {
                long length = clob.length();
                return clob.getSubString(1, (int) Math.min(length, 4000));
            } catch (Exception e) {
                return "";
            }
        }
        if (value instanceof java.sql.Blob) {
            return "[BLOB]";
        }
        if (value instanceof byte[] bytes) {
            return "[BINARY " + bytes.length + " bytes]";
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof String) {
            return value;
        }
        return String.valueOf(value);
    }

    /** 取最近一次执行所在的数据源，默认 hkbdstods */
    private String resolveCleanDs(String table) {
        try {
            List<Map<String, Object>> rows = new JdbcTemplate(bizDataSource()).queryForList(
                    "SELECT SNAPSHOT_DS FROM BDST_DEDUP_TRACE_RUN WHERE CLEAN_TABLE = ? "
                            + "ORDER BY CREATED_TIME DESC",
                    table);
            if (!rows.isEmpty()) {
                String ds = str(rows.get(0), "SNAPSHOT_DS");
                if (!ds.isEmpty()) {
                    return ds;
                }
            }
        } catch (Exception e) {
            log.warn("读取清洗表数据源失败 table={}：{}", table, e.getMessage());
        }
        return DEFAULT_CLEAN_DS;
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private DataSource requireDataSource(String name) {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, name);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_CLEAN_DS);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到清洗结果库数据源[name=" + name + "]");
        }
        return ds;
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null || name == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String cleanTypeLabel(String traceType) {
        String type = traceType == null ? "" : traceType.trim().toLowerCase();
        return switch (type) {
            case "dedup" -> "数据去重";
            case "rule" -> "复杂规则清洗";
            case "llm" -> "大模型清洗";
            case "transform" -> "格式转换";
            case "anomaly" -> "异常检测";
            default -> type.isEmpty() ? "数据清洗" : type;
        };
    }

    private String str(Map<String, Object> body, String key) {
        if (body == null) {
            return "";
        }
        Object value = body.get(key);
        if (value == null) {
            value = body.get(toCamel(key));
        }
        return value == null ? "" : value.toString().trim();
    }

    private int intVal(Map<String, Object> body, String key, int defaultValue) {
        try {
            String value = str(body, key);
            return value.isEmpty() ? defaultValue : Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String toCamel(String key) {
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : key.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "ok");
        result.put("msg", "ok");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        String message = msg == null || msg.isBlank() ? "操作失败" : msg;
        result.put("code", 500);
        result.put("message", message);
        result.put("msg", message);
        result.put("data", null);
        return result;
    }
}
