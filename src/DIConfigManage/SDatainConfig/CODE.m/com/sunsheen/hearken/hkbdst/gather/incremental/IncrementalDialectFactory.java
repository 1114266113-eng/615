package com.sunsheen.hearken.hkbdst.gather.incremental;

/** 增量方言工厂：按连接库类型选方言；未识别返回通用兜底。匹配顺序安全：kingbase 先于 postgres，达梦只认 dm8/dameng */
public final class IncrementalDialectFactory {

    private static final IncrementalDialect MYSQL = new MySqlIncrementalDialect();
    private static final IncrementalDialect POSTGRESQL = new PostgreSqlIncrementalDialect();
    private static final IncrementalDialect ORACLE = new OracleIncrementalDialect();
    private static final IncrementalDialect DM = new DmIncrementalDialect();
    private static final IncrementalDialect KINGBASE = new KingbaseIncrementalDialect();
    private static final IncrementalDialect GENERIC = new GenericIncrementalDialect();

    private IncrementalDialectFactory() {
    }

    public static IncrementalDialect of(String databaseType) {
        String type = databaseType == null ? "" : databaseType.trim().toLowerCase();
        if (type.isEmpty()) {
            throw new RuntimeException("源库连接未配置数据库类型，无法启用增量采集");
        }
        if (type.contains("kingbase")) {
            return KINGBASE;
        }
        if (type.contains("postgres") || type.contains("pgsql")) {
            return POSTGRESQL;
        }
        if (type.contains("mysql") || type.contains("mariadb")) {
            return MYSQL;
        }
        if (type.contains("oracle")) {
            return ORACLE;
        }
        if (type.contains("dm8") || type.contains("dameng")) {
            return DM;
        }
        // 未识别：通用兜底（非增量行为不变；启用增量时由 Planner 报错）
        return GENERIC;
    }
}
