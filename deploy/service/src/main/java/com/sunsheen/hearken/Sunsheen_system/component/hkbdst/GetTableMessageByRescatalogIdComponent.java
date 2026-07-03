package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.ObjectUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;

@Service("GetTableMessageByRescatalogIdComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GetTableMessageByRescatalogIdComponent extends ABaseComponent {

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "GetTableMessageByRescatalogIdComponent", memo = "根据RescatalogId获取表数据（支持条件查询）",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        // 获取分页参数，默认第1页，每页10条
        int pageNum = param.get("pageNum") != null ? Integer.parseInt(param.get("pageNum").toString()) : 1;
        int pageSize = param.get("pageSize") != null ? Integer.parseInt(param.get("pageSize").toString()) : 10;
        int offset = (pageNum - 1) * pageSize;

        // 获取rescatalog_id
        String rescatalogId = param.get("rescatalog_id") != null ? param.get("rescatalog_id").toString() : null;
        if (rescatalogId == null || rescatalogId.isEmpty()) {
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("success", false);
            errorResult.put("message", "rescatalog_id参数不能为空");
            return errorResult;
        }

        // 提取查询条件（排除分页参数和rescatalog_id）
        Map<String, Object> queryConditions = new HashMap<>();
        for (Object key : param.keySet()) {
            String keyStr = key.toString();
            // 排除分页参数和rescatalog_id
            if (!"pageNum".equals(keyStr) && !"pageSize".equals(keyStr) && !"rescatalog_id".equals(keyStr)) {
                Object value = param.get(keyStr);
                if (value != null && !value.toString().isEmpty()) {
                    queryConditions.put(keyStr, value);
                }
            }
        }

        param.put("dataId","Rescatalog.selectRescatalog");
        List<Map> run = (List<Map>) queryData.run(param);

        if (run.size() > 0) {
            String tableName = (String) run.get(0).get("table_code");
            Map sourceConnInfo = (Map) connectionById.run(run.get(0).get("target_connect_id"));
            Connection sourceConn = (Connection) sourceConnInfo.get("connection");

            try {
                // 获取表信息（包括字段信息和数据），支持条件查询
                Map<String, Object> result = getTableInfoWithConditions(sourceConn, tableName, queryConditions, offset, pageSize);
                Map amplifyResult = new HashMap();
                    result.put("result",amplifyResult);
                    result.put("type","database");
                    return result;
            } catch (SQLException e) {
                e.printStackTrace();
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("success", false);
                errorResult.put("message", "获取表信息失败: " + e.getMessage());
                return errorResult;
            }
        }

        Map<String, Object> errorResult = new HashMap<>();
        errorResult.put("success", false);
        errorResult.put("message", "未找到表信息");
        return errorResult;
    }

    /**
     * 获取表的字段信息和数据（支持条件查询和分页）
     */
    private Map<String, Object> getTableInfoWithConditions(Connection connection, String tableName,
                                                           Map<String, Object> conditions,
                                                           int offset, int pageSize) throws SQLException {
        Map<String, Object> result = new HashMap<>();

        // 1. 获取表字段信息
        List<Map<String, Object>> columns = getTableColumns(connection, tableName);
        result.put("columns", columns);

        // 2. 构建查询条件
        String whereClause = buildWhereClause(conditions, columns);

        // 3. 获取表总记录数（带条件）
        int totalCount = getTableTotalCountWithCondition(connection, tableName, whereClause);
        result.put("totalCount", totalCount);

        // 4. 获取分页数据（带条件）
        List<Map<String, Object>> data = getTableDataWithCondition(connection, tableName, whereClause, offset, pageSize);
        result.put("data", data);
        result.put("pageNum", offset / pageSize + 1);
        result.put("pageSize", pageSize);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);
        result.put("conditions", conditions); // 返回使用的查询条件

        return result;
    }

    /**
     * 构建WHERE子句
     */
    private String buildWhereClause(Map<String, Object> conditions, List<Map<String, Object>> columns) {
        if (conditions == null || conditions.isEmpty()) {
            return "";
        }

        StringBuilder whereClause = new StringBuilder();
        List<String> validConditions = new ArrayList<>();

        // 获取字段名列表（用于验证条件字段是否存在）
        Set<String> columnNames = new HashSet<>();
        for (Map<String, Object> col : columns) {
            columnNames.add(col.get("columnName").toString().toLowerCase());
        }

        for (Map.Entry<String, Object> entry : conditions.entrySet()) {
            String fieldName = entry.getKey();
            Object value = entry.getValue();

            // 验证字段是否存在（忽略大小写）
            if (columnNames.contains(fieldName.toLowerCase())) {
                // 处理不同类型的值
                String condition = buildCondition(fieldName, value);
                if (condition != null) {
                    validConditions.add(condition);
                }
            }
        }

        if (!validConditions.isEmpty()) {
            whereClause.append(" WHERE ");
            whereClause.append(String.join(" AND ", validConditions));
        }

        return whereClause.toString();
    }

    /**
     * 构建单个条件
     */
    private String buildCondition(String fieldName, Object value) {
        if (value == null) {
            return null;
        }

        String valueStr = value.toString().trim();
        if (valueStr.isEmpty()) {
            return null;
        }

        // 判断是否为数字
        boolean isNumeric = isNumeric(valueStr);

        // 判断是否为日期时间
        boolean isDateTime = isDateTime(valueStr);

        if (isNumeric) {
            // 数字类型精确匹配
            return fieldName + " = " + valueStr;
        } else if (isDateTime) {
            // 日期时间类型精确匹配
            return fieldName + " = '" + valueStr + "'";
        } else {
            // 字符串类型使用LIKE模糊查询（包含匹配）
            return fieldName + " LIKE '%" + escapeSql(valueStr) + "%'";
        }
    }

    /**
     * 判断是否为数字
     */
    private boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 判断是否为日期时间
     */
    private boolean isDateTime(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        // 简单判断是否包含日期时间格式
        return str.matches("^\\d{4}-\\d{2}-\\d{2}(\\s+\\d{2}:\\d{2}:\\d{2})?$") ||
                str.matches("^\\d{4}/\\d{2}/\\d{2}(\\s+\\d{2}:\\d{2}:\\d{2})?$");
    }

    /**
     * SQL转义，防止SQL注入
     */
    private String escapeSql(String str) {
        if (str == null) {
            return null;
        }
        return str.replace("'", "''")
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * 获取表的总记录数（带条件）
     */
    private int getTableTotalCountWithCondition(Connection connection, String tableName, String whereClause) throws SQLException {
        String countSql = "SELECT COUNT(*) FROM " + tableName + whereClause;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    /**
     * 获取表的分页数据（带条件）
     */
    private List<Map<String, Object>> getTableDataWithCondition(Connection connection, String tableName,
                                                                String whereClause, int offset, int pageSize) throws SQLException {
        List<Map<String, Object>> data = new ArrayList<>();

        // 构建分页SQL（带条件）
        String sql = buildPaginationSqlWithCondition(connection, tableName, whereClause, offset, pageSize);

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData rsMetaData = rs.getMetaData();
            int columnCount = rsMetaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String colName = rsMetaData.getColumnName(i);
                    Object value = rs.getObject(i);
                    row.put(colName, value);
                }
                data.add(row);
            }
        }

        return data;
    }

    /**
     * 根据数据库类型构建分页SQL（带条件）
     */
    private String buildPaginationSqlWithCondition(Connection connection, String tableName,
                                                   String whereClause, int offset, int pageSize) throws SQLException {
        String dbType = getDatabaseType(connection);
        String baseSql = "SELECT * FROM " + tableName + whereClause;

        if ("mysql".equalsIgnoreCase(dbType) || "mariadb".equalsIgnoreCase(dbType)) {
            return baseSql + " LIMIT " + offset + ", " + pageSize;
        } else if ("oracle".equalsIgnoreCase(dbType)) {
            int endRow = offset + pageSize;
            return "SELECT * FROM (SELECT a.*, ROWNUM rnum FROM (" + baseSql + ") a WHERE ROWNUM <= " + endRow + ") WHERE rnum > " + offset;
        } else if ("postgresql".equalsIgnoreCase(dbType)) {
            return baseSql + " LIMIT " + pageSize + " OFFSET " + offset;
        } else if ("sqlserver".equalsIgnoreCase(dbType)) {
            return baseSql + " ORDER BY (SELECT NULL) OFFSET " + offset + " ROWS FETCH NEXT " + pageSize + " ROWS ONLY";
        } else {
            // 默认使用LIMIT
            return baseSql + " LIMIT " + offset + ", " + pageSize;
        }
    }

    /**
     * 获取表的字段信息
     */
    private List<Map<String, Object>> getTableColumns(Connection connection, String tableName) throws SQLException {
        List<Map<String, Object>> columns = new ArrayList<>();
        DatabaseMetaData metaData = connection.getMetaData();

        // 获取主键信息
        Set<String> primaryKeys = new HashSet<>();
        ResultSet pkRs = metaData.getPrimaryKeys(null, null, tableName);
        while (pkRs.next()) {
            primaryKeys.add(pkRs.getString("COLUMN_NAME"));
        }
        pkRs.close();

        // 获取所有列信息
        ResultSet columnsRs = metaData.getColumns(null, null, tableName, "%");
        while (columnsRs.next()) {
            Map<String, Object> columnInfo = new HashMap<>();
            String columnName = columnsRs.getString("COLUMN_NAME");
            columnInfo.put("columnName", columnName);
            columnInfo.put("dataType", columnsRs.getString("TYPE_NAME"));
            columnInfo.put("columnSize", columnsRs.getInt("COLUMN_SIZE"));
            columnInfo.put("decimalDigits", columnsRs.getInt("DECIMAL_DIGITS"));
            columnInfo.put("isPrimaryKey", primaryKeys.contains(columnName));

            // 正确处理 IS_NULLABLE 字段
            try {
                String nullableStr = columnsRs.getString("IS_NULLABLE");
                columnInfo.put("isNullable", "YES".equalsIgnoreCase(nullableStr));
            } catch (SQLException e) {
                try {
                    int nullable = columnsRs.getInt("IS_NULLABLE");
                    columnInfo.put("isNullable", nullable == DatabaseMetaData.columnNullable);
                } catch (SQLException ex) {
                    columnInfo.put("isNullable", true);
                }
            }

            // 正确处理 IS_AUTOINCREMENT 字段
            try {
                String isAutoIncrement = columnsRs.getString("IS_AUTOINCREMENT");
                columnInfo.put("isAutoIncrement", "YES".equalsIgnoreCase(isAutoIncrement));
            } catch (SQLException e) {
                columnInfo.put("isAutoIncrement", false);
            }

            // 列注释
            try {
                String remarks = columnsRs.getString("REMARKS");
                columnInfo.put("remarks", remarks != null ? remarks : "");
            } catch (SQLException e) {
                columnInfo.put("remarks", "");
            }

            columns.add(columnInfo);
        }
        columnsRs.close();

        return columns;
    }

    /**
     * 获取数据库类型
     */
    private String getDatabaseType(Connection connection) throws SQLException {
        String dbUrl = connection.getMetaData().getURL();
        if (dbUrl.contains("mysql") || dbUrl.contains("mariadb")) {
            return "mysql";
        } else if (dbUrl.contains("oracle")) {
            return "oracle";
        } else if (dbUrl.contains("postgresql")) {
            return "postgresql";
        } else if (dbUrl.contains("sqlserver") || dbUrl.contains("jdbc:sqlserver")) {
            return "sqlserver";
        }
        return "unknown";
    }
}