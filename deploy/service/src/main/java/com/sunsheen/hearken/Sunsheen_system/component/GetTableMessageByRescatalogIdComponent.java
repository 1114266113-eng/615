package com.sunsheen.hearken.Sunsheen_system.component;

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
    @Component(name = "GetTableMessageByRescatalogIdComponent", memo = "根据RescatalogId获取表数据",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        // 获取分页参数，默认第1页，每页100条
        int pageNum = param.get("pageNum") != null ? Integer.parseInt(param.get("pageNum").toString()) : 1;
        int pageSize = param.get("pageSize") != null ? Integer.parseInt(param.get("pageSize").toString()) : 100;
        int offset = (pageNum - 1) * pageSize;

        param.put("dataId","Rescatalog.selectRescatalog");
        List<Map> run = (List<Map>) queryData.run(param);

        if (run.size() > 0) {
            String tableName = (String) run.get(0).get("table_code");
            Map sourceConnInfo = (Map) connectionById.run(run.get(0).get("target_connect_id"));
            Connection sourceConn = (Connection) sourceConnInfo.get("connection");

            try {
                // 获取表信息（包括字段信息和数据）
                Map<String, Object> result = getTableInfo(sourceConn, tableName, offset, pageSize);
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
     * 获取表的字段信息和数据（支持分页）
     */
    private Map<String, Object> getTableInfo(Connection connection, String tableName, int offset, int pageSize) throws SQLException {
        Map<String, Object> result = new HashMap<>();

        // 1. 获取表字段信息
        List<Map<String, Object>> columns = getTableColumns(connection, tableName);
        result.put("columns", columns);

        // 2. 获取表总记录数
        int totalCount = getTableTotalCount(connection, tableName);
        result.put("totalCount", totalCount);

        // 3. 获取分页数据
        List<Map<String, Object>> data = getTableData(connection, tableName, offset, pageSize);
        result.put("data", data);
        result.put("pageNum", offset / pageSize + 1);
        result.put("pageSize", pageSize);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);

        return result;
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

            // 【修复】正确处理 IS_NULLABLE 字段
            try {
                // 尝试获取字符串值
                String nullableStr = columnsRs.getString("IS_NULLABLE");
                columnInfo.put("isNullable", "YES".equalsIgnoreCase(nullableStr));
            } catch (SQLException e) {
                // 如果获取字符串失败，尝试获取整数
                try {
                    int nullable = columnsRs.getInt("IS_NULLABLE");
                    columnInfo.put("isNullable", nullable == DatabaseMetaData.columnNullable);
                } catch (SQLException ex) {
                    // 如果都失败，默认设置为true
                    columnInfo.put("isNullable", true);
                }
            }

            // 【修复】正确处理 IS_AUTOINCREMENT 字段
            try {
                String isAutoIncrement = columnsRs.getString("IS_AUTOINCREMENT");
                columnInfo.put("isAutoIncrement", "YES".equalsIgnoreCase(isAutoIncrement));
            } catch (SQLException e) {
                // 如果获取失败，默认设置为false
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
     * 获取表的总记录数
     */
    private int getTableTotalCount(Connection connection, String tableName) throws SQLException {
        String countSql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    /**
     * 获取表的分页数据
     */
    private List<Map<String, Object>> getTableData(Connection connection, String tableName, int offset, int pageSize) throws SQLException {
        List<Map<String, Object>> data = new ArrayList<>();

        // 构建分页SQL（兼容不同数据库）
        String sql = buildPaginationSql(connection, tableName, offset, pageSize);

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData rsMetaData = rs.getMetaData();
            int columnCount = rsMetaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>(); // 使用LinkedHashMap保持列顺序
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
     * 根据数据库类型构建分页SQL
     */
    private String buildPaginationSql(Connection connection, String tableName, int offset, int pageSize) throws SQLException {
        String dbType = getDatabaseType(connection);

        if ("mysql".equalsIgnoreCase(dbType) || "mariadb".equalsIgnoreCase(dbType)) {
            return "SELECT * FROM " + tableName + " LIMIT " + offset + ", " + pageSize;
        } else if ("oracle".equalsIgnoreCase(dbType)) {
            int endRow = offset + pageSize;
            return "SELECT * FROM (SELECT a.*, ROWNUM rnum FROM (SELECT * FROM " + tableName + ") a WHERE ROWNUM <= " + endRow + ") WHERE rnum > " + offset;
        } else if ("postgresql".equalsIgnoreCase(dbType)) {
            return "SELECT * FROM " + tableName + " LIMIT " + pageSize + " OFFSET " + offset;
        } else if ("sqlserver".equalsIgnoreCase(dbType)) {
            return "SELECT * FROM " + tableName + " ORDER BY (SELECT NULL) OFFSET " + offset + " ROWS FETCH NEXT " + pageSize + " ROWS ONLY";
        } else {
            // 默认使用LIMIT
            return "SELECT * FROM " + tableName + " LIMIT " + offset + ", " + pageSize;
        }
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