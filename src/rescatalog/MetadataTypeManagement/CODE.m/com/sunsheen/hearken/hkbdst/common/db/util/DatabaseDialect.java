package com.sunsheen.hearken.hkbdst.common.db.util;

import com.github.drinkjava2.jdialects.Dialect;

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
            case DM8:
            case KINGBASE:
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
            case DM8:
                // 达梦与 Oracle 类型体系一致（VARCHAR2/NUMBER/TIMESTAMP/CLOB）
                return convertOracleType(type, dataLength);
            case POSTGRESQL:
            case KINGBASE:
                // 人大金仓与 PostgreSQL 类型体系一致（VARCHAR/INTEGER/BYTEA）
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
            case "time":
                return "TIME";
            case "text":
            case "clob":
                return "TEXT";
            case "blob":
                return "BLOB";
            case "float":
            case "double":
                return "DOUBLE";
            case "boolean":
            case "bit":
                return "TINYINT(1)";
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
            case "time":
                // Oracle 没有独立的 TIME 类型，用 TIMESTAMP 承载
                return "TIMESTAMP";
            case "text":
            case "clob":
                return "CLOB";
            case "blob":
                return "BLOB";
            case "float":
            case "double":
                return "FLOAT";
            case "boolean":
            case "bit":
                return "NUMBER(1)";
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
            case "time":
                return "TIME";
            case "text":
            case "clob":
                return "TEXT";
            case "blob":
                return "BYTEA";
            case "float":
                return "REAL";
            case "double":
                return "DOUBLE PRECISION";
            case "boolean":
            case "bit":
                return "BOOLEAN";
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
            case "time":
                return "TIME";
            case "text":
            case "clob":
                return "NVARCHAR(MAX)";
            case "blob":
                return "VARBINARY(MAX)";
            case "float":
            case "double":
                return "FLOAT";
            case "boolean":
            case "bit":
                return "BIT";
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
            case DM8:
                return "VARCHAR2(255)";
            case SQLSERVER:
                return "NVARCHAR(255)";
            case MYSQL:
            case POSTGRESQL:
            case KINGBASE:
            default:
                return "VARCHAR(255)";
        }
    }

    /**
     * 获取Schema（用于元数据查询）
     */
    public static String getSchema(DatabaseType dbType, String username) {
        if (dbType == DatabaseType.ORACLE || dbType == DatabaseType.DB2 || dbType == DatabaseType.DM8) {
            // 达梦与 Oracle 一致：schema 即登录用户名（大写）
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
            case POSTGRESQL:
            case DM8:
            case KINGBASE:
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
            case POSTGRESQL:
            case DM8:
            case KINGBASE:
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

    /**
     * 将 DatabaseType 转换为 jdialects Dialect
     */
    public static Dialect convertToJdialects(DatabaseType dbType) {
        if (dbType == null) {
            return Dialect.MySQLDialect; // 默认使用 MySQL
        }
        switch (dbType) {
            case MYSQL:
                return Dialect.MySQLDialect;
            case ORACLE:
            case DM8:
                // 达梦与 Oracle 一致；无达梦专用 jdialects 方言时用 Oracle 方言最接近
                return Dialect.OracleDialect;
            case POSTGRESQL:
            case KINGBASE:
                return Dialect.PostgreSQLDialect;
            case SQLSERVER:
                return Dialect.SQLServerDialect;
            case DB2:
                return Dialect.DB2Dialect;
            case SQLITE:
                return Dialect.SQLiteDialect;
            default:
                return Dialect.MySQLDialect;
        }
    }

    /**
     * 生成 INSERT 语句
     * 根据数据库类型自动添加相应的引号（MySQL用反引号，Oracle/PostgreSQL用双引号，SQLServer用方括号）
     *
     * @param tableName    表名
     * @param columnNames  字段名列表
     * @param dbType       数据库类型
     * @return 生成的 INSERT SQL 语句
     */
    public static String generateInsertSql(String tableName, java.util.List<String> columnNames, DatabaseType dbType) {
        if (tableName == null || tableName.isEmpty() || columnNames == null || columnNames.isEmpty()) {
            throw new IllegalArgumentException("表名和字段列表不能为空");
        }

        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(quoteIdentifier(tableName, dbType)).append(" (");
        // 添加字段名（带引号）
        for (int i = 0; i < columnNames.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(quoteIdentifier(columnNames.get(i), dbType));
        }

        sql.append(") VALUES (");

        // 添加占位符
        for (int i = 0; i < columnNames.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append("?");
        }

        sql.append(")");
        return sql.toString();
    }

    /**
     * 生成 SELECT 语句（查询所有字段）
     * 根据数据库类型自动添加相应的引号
     *
     * @param tableName   表名
     * @param columnNames 字段名列表（为null或空时查询所有字段 *）
     * @param dbType      数据库类型
     * @return 生成的 SELECT SQL 语句
     */
    public static String generateSelectSql(String tableName, java.util.List<String> columnNames, DatabaseType dbType) {
        return generateSelectSql(tableName, columnNames, null, dbType);
    }

    /**
     * 生成 SELECT 语句（带WHERE条件）
     * 根据数据库类型自动添加相应的引号
     *
     * @param tableName   表名
     * @param columnNames 字段名列表（为null或空时查询所有字段 *）
     * @param whereClause WHERE条件（可为null，不包含"WHERE"关键字）
     * @param dbType      数据库类型
     * @return 生成的 SELECT SQL 语句
     */
    public static String generateSelectSql(String tableName, java.util.List<String> columnNames, 
                                            String whereClause, DatabaseType dbType) {
        if (tableName == null || tableName.isEmpty()) {
            throw new IllegalArgumentException("表名不能为空");
        }

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ");

        // 添加字段名（带引号）或 *
        if (columnNames == null || columnNames.isEmpty()) {
            sql.append("*");
        } else {
            for (int i = 0; i < columnNames.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                sql.append(quoteIdentifier(columnNames.get(i), dbType));
            }
        }

        sql.append(" FROM ").append(quoteIdentifier(tableName, dbType));

        // 添加WHERE条件
        if (whereClause != null && !whereClause.trim().isEmpty()) {
            sql.append(" WHERE ").append(whereClause);
        }

        return sql.toString();
    }
}
