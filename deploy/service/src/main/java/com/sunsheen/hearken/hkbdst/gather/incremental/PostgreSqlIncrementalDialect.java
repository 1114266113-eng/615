package com.sunsheen.hearken.hkbdst.gather.incremental;

/**
 * PostgreSQL 增量方言：双引号标识符；服务端游标需 autoCommit=false。
 */
public class PostgreSqlIncrementalDialect extends AbstractIncrementalDialect {

    @Override
    public String quoteIdentifier(String identifier) {
        return "\"" + identifier + "\"";
    }

    @Override
    protected boolean requireAutoCommitOff() {
        return true;
    }

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.postgresql";
    }
}
