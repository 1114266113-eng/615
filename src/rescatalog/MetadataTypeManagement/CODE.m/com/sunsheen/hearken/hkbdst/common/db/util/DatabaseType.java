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
    SQLITE,
    /** 达梦 DM8（与 Oracle 高度兼容） */
    DM8,
    /** 人大金仓 KingbaseES（与 PostgreSQL 高度兼容） */
    KINGBASE;

    /**
     * 根据 database_type 自动识别数据库类型
     *
     * @param database_type 连接配置中的数据库类型（如 mysql / postgresql / dm8 / kingbase）
     * @return 数据库类型枚举
     */
    public static DatabaseType fromType(String database_type) {
        if (database_type == null) {
            return MYSQL;
        }
        String lowerUrl = database_type.toLowerCase();
        // 顺序安全：kingbase 先于 postgres 判定；达梦只用 dm8/dameng，禁止裸 dm（易误命中其它字符串）
        if (lowerUrl.contains("kingbase")) {
            return KINGBASE;
        }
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
        } else if (lowerUrl.contains("dm8") || lowerUrl.contains("dameng") || lowerUrl.contains("dm dbms")) {
            // "DM DBMS" 是达梦 JDBC 驱动 getDatabaseProductName() 的返回值（resolveDefault 按产品名识别时使用）
            return DM8;
        }
        return MYSQL;
    }
}
