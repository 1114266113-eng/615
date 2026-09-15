package com.sunsheen.hearken.hkbdst.gather.incremental;

/**
 * 达梦 DM8 增量方言：与 Oracle 高度兼容（双引号标识符、ALL_TAB_COLUMNS、NUMBER/VARCHAR2），
 * 故复用 {@link OracleIncrementalDialect} 的语义，仅覆盖「服务端游标」与「字段元数据 dataId」；
 * 独立成类以便后续达梦与 Oracle 出现差异时单独分化。
 */
public class DmIncrementalDialect extends OracleIncrementalDialect {

    @Override
    protected boolean requireAutoCommitOff() {
        // 达梦同样需要服务端游标（关闭自动提交），否则大表读取会把结果集全量装入内存
        return true;
    }

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.dm8";
    }
}
