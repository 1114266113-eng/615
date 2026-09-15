package com.sunsheen.hearken.hkbdst.gather.incremental;

/**
 * 人大金仓（KingbaseES）增量方言：与 PostgreSQL 高度兼容（双引号标识符、pg_catalog、服务端游标），
 * 故复用 {@link PostgreSqlIncrementalDialect} 的语义，仅覆盖字段元数据 dataId；
 * 独立成类以便后续金仓与 PostgreSQL 出现差异时单独分化。
 */
public class KingbaseIncrementalDialect extends PostgreSqlIncrementalDialect {

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.kingbase";
    }
}
