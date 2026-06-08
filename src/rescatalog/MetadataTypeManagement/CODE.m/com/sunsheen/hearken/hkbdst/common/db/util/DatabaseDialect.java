package com.sunsheen.hearken.hkbdst.common.db.util;

/**
 * 数据库方言工具类
 * 统一管理各数据库的语法差异
 */
public class DatabaseDialect {

    /**
     * 获取标识符引号
     */
    public static String quoteIdentifier(String identifier, DatabaseType dbType) {
        if (identifier == null) {
            return "";
        }
        switch (dbType) {
            case MYSQL:
                return "`" + identifier + "`";
            case ORACLE:
            case POSTGRESQL:
                return "\"" + identifier + "\"";
            case SQLSERVER:
                return "[" + identifier + "]";
            default:
                return identifier;
        }
    }

    /**
     * 转换数据类型
     */
    public static String convertDataType(String dataType, String dataLength, DatabaseType dbType) {
        if (dataType == null) {
            return getDefaultVarchar(dbType);
        }

        String type = dataType.toLowerCase();

        switch (dbType) {
            case ORACLE:
                return convertOracleType(type, dataLength);
            case POSTGRESQL:
                return convertPostgreSQLType(type, dataLength);
            case SQLSERVER:
                return convertSQLServerType(type, dataLength);
            case MYSQL:
            default:
                return convertMySQLType(type, dataLength);
        }
    }

    private static String convertMySQLType(String type, String dataLength) {
        switch (type) {
            case "varchar":
            case "nvarchar":
            case "char":
                return "VARCHAR(" + getLength(dataLength, "255") + ")";
            case "int":
            case "integer":
                return "INT";
            case "bigint":
                return "BIGINT";
            case "decimal":
            case "numeric":
                return "DECIMAL(" + getLength(dataLength, "10,2") + ")";
            case "date":
                return "DATE";
            case "datetime":
            case "timestamp":
                return "DATETIME";
            case "text":
            case "clob":
                return "TEXT";
            case "blob":
                return "BLOB";
            default:
                return "VARCHAR(255)";
        }
    }

    private static String convertOracleType(String type, String dataLength) {
        switch (type) {
            case "varchar":
            case "nvarchar":
            case "char":
                return "VARCHAR2(" + getLength(dataLength, "255") + ")";
            case "int":
            case "integer":
                return "NUMBER(10)";
            case "bigint":
                return "NUMBER(19)";
            case "decimal":
            case "numeric":
                return "NUMBER(" + getLength(dataLength, "10,2") + ")";
            case "date":
                return "DATE";
            case "datetime":
            case "timestamp":
                return "TIMESTAMP";
            case "text":
            case "clob":
                return "CLOB";
            case "blob":
                return "BLOB";
            default:
                return "VARCHAR2(255)";
        }
    }

    private static String convertPostgreSQLType(String type, String dataLength) {
        switch (type) {
            case "varchar":
            case "nvarchar":
            case "char":
                return "VARCHAR(" + getLength(dataLength, "255") + ")";
            case "int":
            case "integer":
                return "INTEGER";
            case "bigint":
                return "BIGINT";
            case "decimal":
            case "numeric":
                return "DECIMAL(" + getLength(dataLength, "10,2") + ")";
            case "date":
                return "DATE";
            case "datetime":
            case "timestamp":
                return "TIMESTAMP";
            case "text":
            case "clob":
                return "TEXT";
            case "blob":
                return "BYTEA";
            default:
                return "VARCHAR(255)";
        }
    }

    private static String convertSQLServerType(String type, String dataLength) {
        switch (type) {
            case "varchar":
                return "VARCHAR(" + getLength(dataLength, "255") + ")";
            case "nvarchar":
                return "NVARCHAR(" + getLength(dataLength, "255") + ")";
            case "char":
                return "CHAR(" + getLength(dataLength, "255") + ")";
            case "int":
            case "integer":
                return "INT";
            case "bigint":
                return "BIGINT";
            case "decimal":
            case "numeric":
                return "DECIMAL(" + getLength(dataLength, "10,2") + ")";
            case "date":
                return "DATE";
            case "datetime":
            case "timestamp":
                return "DATETIME";
            case "text":
            case "clob":
                return "NVARCHAR(MAX)";
            case "blob":
                return "VARBINARY(MAX)";
            default:
                return "NVARCHAR(255)";
        }
    }

    private static String getLength(String dataLength, String defaultLength) {
        return (dataLength != null && !dataLength.isEmpty()) ? dataLength : defaultLength;
    }

    private static String getDefaultVarchar(DatabaseType dbType) {
        switch (dbType) {
            case ORACLE:
                return "VARCHAR2(255)";
            case SQLSERVER:
                return "NVARCHAR(255)";
            case MYSQL:
            case POSTGRESQL:
            default:
                return "VARCHAR(255)";
        }
    }

    /**
     * 获取Schema（用于元数据查询）
     */
    public static String getSchema(DatabaseType dbType, String username) {
        if (dbType == DatabaseType.ORACLE || dbType == DatabaseType.DB2) {
            return username != null ? username.toUpperCase() : null;
        }
        return null;
    }

    /**
     * 是否支持内联COMMENT语法
     */
    public static boolean supportsInlineComment(DatabaseType dbType) {
        return dbType == DatabaseType.MYSQL;
    }

    /**
     * 生成表注释SQL
     */
    public static String generateTableCommentSql(String tableName, String tableComment, DatabaseType dbType) {
        if (tableComment == null || tableComment.isEmpty()) {
            return null;
        }
        String escapedComment = tableComment.replace("'", "''");
        String quotedTableName = quoteIdentifier(tableName, dbType);

        switch (dbType) {
            case ORACLE:
                return "COMMENT ON TABLE " + quotedTableName + " IS '" + escapedComment + "'";
            case POSTGRESQL:
                return "COMMENT ON TABLE " + quotedTableName + " IS '" + escapedComment + "'";
            case SQLSERVER:
                return "EXEC sp_addextendedproperty 'MS_Description', '" + escapedComment
                        + "', 'SCHEMA', 'dbo', 'TABLE', " + quotedTableName;
            case MYSQL:
            default:
                return null; // MySQL使用内联COMMENT
        }
    }

    /**
     * 生成字段注释SQL
     */
    public static String generateColumnCommentSql(String tableName, String columnName, 
                                                   String columnComment, DatabaseType dbType) {
        if (columnComment == null || columnComment.isEmpty()) {
            return null;
        }
        String escapedComment = columnComment.replace("'", "''");
        String quotedTableName = quoteIdentifier(tableName, dbType);
        String quotedColumnName = quoteIdentifier(columnName, dbType);

        switch (dbType) {
            case ORACLE:
                return "COMMENT ON COLUMN " + quotedTableName + "." + quotedColumnName 
                        + " IS '" + escapedComment + "'";
            case POSTGRESQL:
                return "COMMENT ON COLUMN " + quotedTableName + "." + quotedColumnName 
                        + " IS '" + escapedComment + "'";
            case SQLSERVER:
                return "EXEC sp_addextendedproperty 'MS_Description', '" + escapedComment
                        + "', 'SCHEMA', 'dbo', 'TABLE', " + quotedTableName 
                        + ", 'COLUMN', " + quotedColumnName;
            case MYSQL:
            default:
                return null; // MySQL使用内联COMMENT
        }
    }
}
