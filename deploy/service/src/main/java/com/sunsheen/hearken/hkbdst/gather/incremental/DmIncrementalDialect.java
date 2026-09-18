package com.sunsheen.hearken.hkbdst.gather.incremental;

/** 达梦 DM8 方言：语义同 Oracle，仅游标与字段元数据 dataId 不同；独立成类便于后续分化 */
public class DmIncrementalDialect extends OracleIncrementalDialect {

    @Override
    protected boolean requireAutoCommitOff() {
        // 达梦同样需要服务端游标，否则大表结果集全量入内存
        return true;
    }

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.dm8";
    }
}
