package com.sunsheen.hearken.hkbdst.gather.incremental;

/** 人大金仓方言：语义同 PostgreSQL，仅字段元数据 dataId 不同；独立成类便于后续分化 */
public class KingbaseIncrementalDialect extends PostgreSqlIncrementalDialect {

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.kingbase";
    }
}
