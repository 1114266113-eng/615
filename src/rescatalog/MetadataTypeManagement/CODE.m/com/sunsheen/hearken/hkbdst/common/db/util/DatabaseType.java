package com.sunsheen.hearken.hkbdst.common.db.util;

/**
 * 数据库类型枚举
 * 统一的数据库类型定义，用于整个hkbdst模块
 */
public enum DatabaseType {
    MYSQL,
    ORACLE,
    POSTGRESQL,
    SQLSERVER,
    DB2,
    SQLITE;

    /**
     * 根据JDBC URL自动识别数据库类型
     *
     * @param url JDBC连接URL
     * @return 数据库类型枚举
     */
    public static DatabaseType fromType(String database_type) {
        
        String lowerUrl = database_type.toLowerCase();
        if (lowerUrl.contains("mysql")) {
            return MYSQL;
        } else if (lowerUrl.contains("oracle")) {
            return ORACLE;
        } else if (lowerUrl.contains("postgresql") || lowerUrl.contains("postgres")) {
            return POSTGRESQL;
        } else if (lowerUrl.contains("sqlserver") || lowerUrl.contains("microsoft")) {
            return SQLSERVER;
        } else if (lowerUrl.contains("db2")) {
            return DB2;
        } else if (lowerUrl.contains("sqlite")) {
            return SQLITE;
        }
        return MYSQL;
    }
}
