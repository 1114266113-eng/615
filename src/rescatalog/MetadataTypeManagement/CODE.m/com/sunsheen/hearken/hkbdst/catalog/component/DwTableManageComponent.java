package com.sunsheen.hearken.hkbdst.catalog.component;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportTargetResolver;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

/**
 * DW 库表管理构件：DW 建表页的主列表、字段回填、删表、改表，兼数据浏览页的 DW 表取数。
 *
 * <p>按 action 分发：
 * <ul>
 *   <li>list：DW 库全部表（表名 / 表注释 / 行数 / 字段数）</li>
 *   <li>columns：单表字段（类型已归一化为前端下拉可选项，供「修改」弹窗回填）</li>
 *   <li>data：单表分页数据（数据浏览页 DW 分支用，返回结构与 ODS 数据浏览一致）</li>
 *   <li>drop：物理删表（表内已有数据时拒绝，直接连库统计行数为准）</li>
 *   <li>alter：改表（表注释 / 字段增删改类型长度可空性 / 字段注释；表内有数据时拒绝）</li>
 * </ul>
 *
 * <p>读操作走数据映射（dwTableManage.tableList / .columns / .rowCount / .tableData，与平台其他查询口径一致）；
 * 删表/改表是 DDL，只能直连 DW 数据源执行。
 */
@Slf4j
@Service("DwTableManageComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DwTableManageComponent extends ABaseComponent {

    /**
     * 前端类型下拉中存在的类型（这些类型按达梦口径转换）。
     * 其余类型（如 RAW）视为原始类型字符串原样使用，避免落到 convertDataType 的兜底分支上。
     */
    private static final Set<String> KNOWN_TYPES = new LinkedHashSet<>(Arrays.asList(
            "varchar", "nvarchar", "char", "int", "integer", "bigint", "decimal", "numeric",
            "date", "datetime", "timestamp", "text", "clob", "blob"));

    /** DW 库对应的持久化单元名（application*.yml 中 hearken.database 下的数据源名） */
    @Value("${hearken.gather.dw.persistence-unit:hkbdstdw}")
    private String dwPersistenceUnit;

    /** DW 库 owner / schema，达梦取登录用户名大写 */
    @Value("${hearken.gather.dw.schema:HKBDST_DW}")
    private String dwSchema;

    @Autowired
    private DataImportTargetResolver targetResolver;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "DwTableManageComponent", memo = "DW 库表管理：列表/字段/数据/删表/改表", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "action", comment = "操作：list 表清单 / columns 表字段 / data 表数据 / drop 删表 / alter 改表"),
            @ParamItem(type = "java.lang.String", name = "table_code", comment = "表英文名（columns / data / drop / alter 必填）"),
            @ParamItem(type = "java.lang.String", name = "table_name", comment = "表注释（alter 用）"),
            @ParamItem(type = "java.lang.String", name = "pageNum", comment = "页码（data 用，从 1 开始）"),
            @ParamItem(type = "java.lang.String", name = "pageSize", comment = "每页条数（data 用）"),
            @ParamItem(type = "java.util.List", name = "fields", comment = "目标字段清单（alter 用）：field_name/field_comment/data_type/data_length/nullable")
    })
    @Returns({@ReturnItem(type = "java.lang.Object", name = "result", comment = "表清单、字段清单、表数据或执行结果")})
    public Object run(Map param) {
        String action = str(param.get("action"));
        if (action.isEmpty() || "list".equalsIgnoreCase(action)) {
            return listTables();
        }
        if ("columns".equalsIgnoreCase(action)) {
            return listColumns(str(param.get("table_code")));
        }
        if ("data".equalsIgnoreCase(action)) {
            return tableData(param);
        }
        if ("drop".equalsIgnoreCase(action)) {
            return dropTable(str(param.get("table_code")));
        }
        if ("alter".equalsIgnoreCase(action)) {
            return alterTable(param);
        }
        throw new RuntimeException("不支持的操作[" + action + "]");
    }

    /* ==================== list：DW 库表清单 ==================== */

    /** DW 库全部表：表名 + 表注释 + 字段数 + 行数（行数用于前端提示与后端删除/修改校验） */
    private List<Map<String, Object>> listTables() {
        Map<String, Object> query = new HashMap<>();
        query.put("persistenceUnit", dwPersistenceUnit);
        query.put("dbSchema", dwSchema);
        query.put("dataId", "dwTableManage.tableList");

        List<Map> rows = (List<Map>) queryDataForList.run(query);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map row : rows) {
            String tableCode = str(getIgnoreCase(row, "table_name"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("table_code", tableCode);
            item.put("table_name", str(getIgnoreCase(row, "table_comment")));
            item.put("field_count", toLong(getIgnoreCase(row, "column_count")));
            item.put("row_count", countRows(tableCode));
            result.add(item);
        }
        return result;
    }

    /**
     * 单表行数（走 dwTableManage.rowCount）。
     *
     * <p>这里只服务列表展示与前端前置提示：个别表统计失败按 0 记并打日志，
     * 不影响清单其余部分；删表/改表前的权威校验在 {@link #countRowsByConnection} 里直接连库统计。
     */
    private long countRows(String tableCode) {
        if (tableCode.isEmpty()) {
            return 0L;
        }
        try {
            Map<String, Object> query = new HashMap<>();
            query.put("persistenceUnit", dwPersistenceUnit);
            query.put("tableName", tableCode);
            query.put("dataId", "dwTableManage.rowCount");
            List<Map> rows = (List<Map>) queryDataForList.run(query);
            if (rows.isEmpty()) {
                return 0L;
            }
            for (Object value : rows.get(0).values()) {
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
                if (value != null) {
                    try {
                        return Long.parseLong(value.toString().trim());
                    } catch (NumberFormatException ignore) {
                        // 非数字值（如表名回显），继续看下一个
                    }
                }
            }
        } catch (Exception e) {
            log.warn("统计 DW 表[{}]行数失败，按 0 处理", tableCode, e);
        }
        return 0L;
    }

    /* ==================== columns：单表字段（供修改弹窗回填） ==================== */

    /** DW 单表字段：类型/长度已归一化为前端下拉可选项 */
    private List<Map<String, Object>> listColumns(String tableCode) {
        if (tableCode.isEmpty()) {
            throw new RuntimeException("表英文名不能为空");
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> column : queryColumns(tableCode)) {
            String[] typeAndLength = normalizeDbType(
                    str(column.get("type")), column.get("length"), column.get("scale"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("field_name", column.get("name"));
            item.put("field_comment", str(column.get("comment")));
            item.put("data_type", typeAndLength[0]);
            item.put("data_length", typeAndLength[1]);
            item.put("nullable", column.get("nullable"));
            result.add(item);
        }
        return result;
    }

    /** 查 DW 表字段原始元数据（表名精确匹配，避免引号标识符大小写敏感导致查不到） */
    private List<Map<String, Object>> queryColumns(String tableCode) {
        Map<String, Object> query = new HashMap<>();
        query.put("persistenceUnit", dwPersistenceUnit);
        query.put("dbSchema", dwSchema);
        query.put("tableName", tableCode);
        query.put("dataId", "dwTableManage.columns");

        List<Map> rows = (List<Map>) queryDataForList.run(query);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map row : rows) {
            Map<String, Object> column = new LinkedHashMap<>();
            column.put("name", str(getIgnoreCase(row, "column_name")));
            column.put("type", str(getIgnoreCase(row, "data_type")));
            column.put("length", getIgnoreCase(row, "data_length"));
            column.put("scale", getIgnoreCase(row, "data_scale"));
            column.put("nullable", "N".equalsIgnoreCase(str(getIgnoreCase(row, "nullable"))) ? "N" : "Y");
            column.put("comment", str(getIgnoreCase(row, "column_comment")));
            result.add(column);
        }
        return result;
    }

    /* ==================== data：单表数据（数据浏览页 DW 分支） ==================== */

    /**
     * DW 单表分页数据：返回结构与 ODS 数据浏览（GeneralDataBrowsingComponent → GetTableMessageByRescatalogIdComponent）
     * 保持一致，前端同一套表格渲染即可复用。
     *
     * <p>列清单取自 DW 库元数据（表名精确匹配），数据行键名统一转小写，保证前端列的 prop 能对上；
     * 分页用的辅助列 "__dm_rn" 只服务分页，不上送。
     */
    private Map<String, Object> tableData(Map param) {
        String tableCode = str(param.get("table_code"));
        if (tableCode.isEmpty()) {
            throw new RuntimeException("表英文名不能为空");
        }
        int pageNum = (int) toLong(param.get("pageNum"));
        int pageSize = (int) toLong(param.get("pageSize"));
        if (pageNum < 1) {
            pageNum = 1;
        }
        if (pageSize < 1) {
            pageSize = 10;
        }

        List<Map<String, Object>> columns = new ArrayList<>();
        for (Map<String, Object> column : queryColumns(tableCode)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("columnName", str(column.get("name")).toLowerCase());
            item.put("dataType", str(column.get("type")));
            item.put("comment", str(column.get("comment")));
            columns.add(item);
        }

        long totalCount = countRows(tableCode);

        Map<String, Object> query = new HashMap<>();
        query.put("persistenceUnit", dwPersistenceUnit);
        query.put("tableName", tableCode);
        query.put("dataId", "dwTableManage.tableData");
        query.put("offset", String.valueOf((long) (pageNum - 1) * pageSize));
        query.put("endRow", String.valueOf((long) pageNum * pageSize));
        List<Map> rows = (List<Map>) queryDataForList.run(query);

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            for (Object key : row.keySet()) {
                String name = str(key);
                if ("__dm_rn".equalsIgnoreCase(name)) {
                    continue;
                }
                item.put(name.toLowerCase(), row.get(key));
            }
            data.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", columns);
        result.put("data", data);
        result.put("totalCount", totalCount);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("success", true);
        result.put("type", "database");
        // 前端取值时会用 result.xxx 兜底，这里补一个空的 result 键，保持与 ODS 返回结构一致
        result.put("result", new LinkedHashMap<>());
        return result;
    }

    /**
     * 把库里的类型归一化成前端下拉可选项，返回 [类型, 长度]。
     *
     * <p>映射与 {@link DatabaseDialect#convertDataType} 互为逆运算：结果再经 convertDataType
     * 转换回来应等于原类型（VARCHAR2(64) → VARCHAR/64 → VARCHAR2(64)、NUMBER(10,2) → DECIMAL/10,2 → NUMBER(10,2)）。
     * 这样改表时「用户没动过」的字段比对结果必然相等，不会生成多余的 MODIFY。
     */
    private String[] normalizeDbType(String dbType, Object length, Object scale) {
        String type = dbType.toLowerCase();
        String len = length == null ? "" : String.valueOf(length).trim();
        // 驱动可能把整型长度回成 Double/BigDecimal 文本（如 "64.0"），去掉尾随 .0 再用于 DDL
        if (len.endsWith(".0")) {
            len = len.substring(0, len.length() - 2);
        }
        long scaleValue = toLong(scale);
        switch (type) {
            case "varchar2":
            case "varchar":
                return new String[]{"VARCHAR", len};
            case "nvarchar2":
            case "nvarchar":
                return new String[]{"NVARCHAR", len};
            case "char":
            case "nchar":
                return new String[]{"CHAR", len};
            case "number":
            case "numeric":
            case "decimal":
                // NUMBER 统一回 DECIMAL（精度/小数位精确带出），保证来回转换无损
                return new String[]{"DECIMAL", scaleValue > 0 ? len + "," + scaleValue : len};
            case "date":
                return new String[]{"DATE", ""};
            case "timestamp":
            case "datetime":
                return new String[]{"TIMESTAMP", ""};
            case "clob":
            case "text":
                return new String[]{"CLOB", ""};
            case "blob":
                return new String[]{"BLOB", ""};
            default:
                // 无法识别的类型原样带出（大写），用户不改动时不会触发 MODIFY
                return new String[]{dbType.toUpperCase(), len};
        }
    }

    /** 目标字段（前端传入）在达梦口径下的类型串；非下拉类型按原始类型串处理 */
    private String targetTypeSql(String dataType, String dataLength, DatabaseType dbType) {
        String type = dataType == null ? "" : dataType.trim();
        if (KNOWN_TYPES.contains(type.toLowerCase())) {
            return DatabaseDialect.convertDataType(type, dataLength == null ? "" : dataLength.trim(), dbType);
        }
        return type.toUpperCase();
    }

    /** 库里已有字段的类型串（先归一化成下拉项再转回达梦口径），用于与目标字段比对 */
    private String dbTypeSql(String dbType, Object length, Object scale, DatabaseType databaseType) {
        String[] normalized = normalizeDbType(dbType, length, scale);
        if (KNOWN_TYPES.contains(normalized[0].toLowerCase())) {
            return DatabaseDialect.convertDataType(normalized[0], normalized[1], databaseType);
        }
        return dbType.toUpperCase();
    }

    /* ==================== drop：物理删表 ==================== */

    private Map<String, Object> dropTable(String tableCode) {
        if (tableCode.isEmpty()) {
            throw new RuntimeException("表英文名不能为空");
        }
        DataImportTargetResolver.Target target = targetResolver.resolveDwRequired();
        DatabaseType dbType = target.getDatabaseType();

        try (Connection connection = target.getDataSource().getConnection()) {
            if (!tableExists(connection, dbType, target.getUsername(), tableCode)) {
                throw new RuntimeException("DW 库中不存在表[" + tableCode + "]");
            }
            long rowCount = countRowsByConnection(connection, dbType, tableCode);
            if (rowCount > 0) {
                throw new RuntimeException("表[" + tableCode + "]内已有 " + rowCount + " 条数据，不支持删除");
            }
            DatabaseUtil.dropTable(connection, tableCode, dbType);
            log.info("DW 删表成功：table={}", tableCode);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("删表失败：" + e.getMessage(), e);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("table_code", tableCode);
        result.put("msg", "已删除表：" + tableCode);
        return result;
    }

    /* ==================== alter：改表 ==================== */

    /**
     * 改表：表注释 + 字段增/删/改（类型、长度、可空性、注释）。
     *
     * <p>字段英文名不支持重命名（未在需求内，重命名风险高）：库里已有的字段按名字匹配，
     * 名字不在库里的视为新增，库里存在但目标清单里没有的视为删除。
     * 表内已有数据时整体拒绝，避免改结构时丢数据。
     */
    private Map<String, Object> alterTable(Map param) {
        String tableCode = str(param.get("table_code"));
        String tableName = str(param.get("table_name"));
        List<Map<String, Object>> fields = param.get("fields") instanceof List
                ? (List<Map<String, Object>>) param.get("fields") : null;

        if (tableCode.isEmpty()) {
            throw new RuntimeException("表英文名不能为空");
        }
        if (fields == null || fields.isEmpty()) {
            throw new RuntimeException("字段列表不能为空，表至少需要保留一个字段");
        }

        DataImportTargetResolver.Target target = targetResolver.resolveDwRequired();
        DatabaseType dbType = target.getDatabaseType();

        Map<String, Map<String, Object>> existingColumns = new LinkedHashMap<>();
        for (Map<String, Object> column : queryColumns(tableCode)) {
            existingColumns.put(str(column.get("name")), column);
        }

        List<String> addDefs = new ArrayList<>();
        List<String> modifyDefs = new ArrayList<>();
        List<String> commentSqls = new ArrayList<>();
        Set<String> targetNames = new LinkedHashSet<>();
        String quotedTable = DatabaseUtil.quoteIdentifier(tableCode, dbType);

        for (int i = 0; i < fields.size(); i++) {
            Map<String, Object> field = fields.get(i);
            String columnName = str(field.get("field_name"));
            if (columnName.isEmpty()) {
                throw new RuntimeException("第 " + (i + 1) + " 个字段的字段名不能为空");
            }
            if (!targetNames.add(columnName)) {
                throw new RuntimeException("存在重复字段名：" + columnName);
            }
            String dataType = str(field.get("data_type"));
            if (dataType.isEmpty()) {
                throw new RuntimeException("第 " + (i + 1) + " 个字段[" + columnName + "]的类型不能为空");
            }
            String comment = str(field.get("field_comment"));
            boolean notNull = "N".equalsIgnoreCase(str(field.get("nullable")));
            String quotedColumn = DatabaseUtil.quoteIdentifier(columnName, dbType);
            String typeSql = targetTypeSql(dataType, str(field.get("data_length")), dbType);
            String columnDef = quotedColumn + " " + typeSql + (notNull ? " NOT NULL" : "");

            Map<String, Object> column = existingColumns.get(columnName);
            if (column == null) {
                // 新增字段
                addDefs.add(columnDef);
                if (!comment.isEmpty()) {
                    commentSqls.add(buildColumnCommentSql(quotedTable, quotedColumn, comment));
                }
            } else {
                // 已有字段：类型/长度或可空性有变化才 MODIFY
                boolean typeChanged = !dbTypeSql(str(column.get("type")), column.get("length"),
                        column.get("scale"), dbType).equals(typeSql);
                boolean dbNotNull = "N".equals(str(column.get("nullable")));
                boolean nullableChanged = notNull != dbNotNull;
                if (typeChanged || nullableChanged) {
                    modifyDefs.add(columnDef);
                }
                if (!comment.equals(str(column.get("comment")))) {
                    commentSqls.add(buildColumnCommentSql(quotedTable, quotedColumn, comment));
                }
            }
        }

        List<String> dropColumns = new ArrayList<>();
        for (String name : existingColumns.keySet()) {
            if (!targetNames.contains(name)) {
                dropColumns.add(name);
            }
        }

        List<String> sqls = new ArrayList<>();
        if (!addDefs.isEmpty()) {
            sqls.add("ALTER TABLE " + quotedTable + " ADD (" + String.join(", ", addDefs) + ")");
        }
        for (String def : modifyDefs) {
            sqls.add("ALTER TABLE " + quotedTable + " MODIFY (" + def + ")");
        }
        for (String name : dropColumns) {
            sqls.add("ALTER TABLE " + quotedTable + " DROP COLUMN " + DatabaseUtil.quoteIdentifier(name, dbType));
        }
        sqls.addAll(commentSqls);
        // 表注释：仅在目标注释非空时下发（达梦口径由 DatabaseDialect 生成，MySQL 等返回 null，这里不落空语句）
        String tableCommentSql = tableName.isEmpty()
                ? null : DatabaseDialect.generateTableCommentSql(tableCode, tableName, dbType);
        if (tableCommentSql != null) {
            sqls.add(tableCommentSql);
        }

        if (sqls.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("table_code", tableCode);
            result.put("msg", "未检测到变更");
            return result;
        }

        try (Connection connection = target.getDataSource().getConnection()) {
            if (!tableExists(connection, dbType, target.getUsername(), tableCode)) {
                throw new RuntimeException("DW 库中不存在表[" + tableCode + "]");
            }
            long rowCount = countRowsByConnection(connection, dbType, tableCode);
            if (rowCount > 0) {
                throw new RuntimeException("表[" + tableCode + "]内已有 " + rowCount + " 条数据，不支持修改");
            }
            DatabaseUtil.executeBatch(connection, sqls);
            log.info("DW 改表成功：table={}，新增字段={}，修改字段={}，删除字段={}",
                    tableCode, addDefs.size(), modifyDefs.size(), dropColumns.size());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("修改表失败：" + e.getMessage(), e);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("table_code", tableCode);
        result.put("add_count", addDefs.size());
        result.put("modify_count", modifyDefs.size());
        result.put("drop_count", dropColumns.size());
        result.put("msg", "修改成功");
        return result;
    }

    /* ==================== 公共辅助 ==================== */

    private String buildColumnCommentSql(String quotedTable, String quotedColumn, String comment) {
        return "COMMENT ON COLUMN " + quotedTable + "." + quotedColumn + " IS '" + comment.replace("'", "''") + "'";
    }

    /** 表是否存在于 DW 库（通过元数据判断，避免直接 DROP/ALTER 抛错） */
    private boolean tableExists(Connection connection, DatabaseType dbType, String username, String tableCode)
            throws Exception {
        Map<String, Object> detail = DatabaseUtil.getTableDetail(connection, dbType, username, tableCode);
        return detail != null && !detail.isEmpty();
    }

    /**
     * 直接连库统计行数：删表/改表前的权威校验。
     * 列表里的行数只用于前端前置提示，这里必须真实统计后再决定是否放行。
     */
    private long countRowsByConnection(Connection connection, DatabaseType dbType, String tableCode) throws Exception {
        String sql = "SELECT COUNT(*) FROM " + DatabaseUtil.quoteIdentifier(tableCode, dbType);
        try (java.sql.Statement statement = connection.createStatement();
             java.sql.ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    /** 大小写不敏感取 Map 值（数据映射返回的键名大小写与库/驱动有关） */
    private Object getIgnoreCase(Map row, String key) {
        if (row == null) {
            return null;
        }
        Object value = row.get(key);
        if (value != null) {
            return value;
        }
        for (Object entryObj : row.entrySet()) {
            Map.Entry entry = (Map.Entry) entryObj;
            if (entry.getKey() != null && key.equalsIgnoreCase(entry.getKey().toString())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return 0L;
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            // 驱动可能回成 "2.0" 这类小数文本，退一步按 double 解析
            try {
                return (long) Double.parseDouble(text);
            } catch (NumberFormatException ignore) {
                return 0L;
            }
        }
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
