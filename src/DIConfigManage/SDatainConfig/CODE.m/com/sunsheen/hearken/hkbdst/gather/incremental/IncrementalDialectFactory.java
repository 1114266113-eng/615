package com.sunsheen.hearken.hkbdst.gather.incremental;

/**
 * 增量方言工厂：按 {@code db_config_connect.database_type} 选择方言策略。
 *
 * <p>未识别的库类型返回 {@link GenericIncrementalDialect} 兜底：既保证非增量任务的流式行为与旧实现一致，
 * 也保证启用增量时由 {@link IncrementalPlanner} 依据 {@code supportsIncremental()} 明确报错，不做静默降级。
 * 关键字匹配注意顺序安全：{@code kingbase} 先于 {@code postgres}；达梦只用 {@code dm8}/{@code dameng}，
 * 避免裸 {@code dm} 误命中其他字符串。
 */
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
        // 未识别：返回通用兜底（保证非增量任务的流式行为与旧实现一致）；
        // 启用增量时由 IncrementalPlanner 依据 supportsIncremental() 明确报错，不做静默降级
        return GENERIC;
    }
}
