package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/** 通用兜底方言：未识别/未支持增量的库（SQL Server、DB2 等）保持旧行为，启用增量时明确报错 */
public class GenericIncrementalDialect extends AbstractIncrementalDialect {

    @Override
    public boolean supportsIncremental() {
        return false;
    }

    @Override
    public String quoteIdentifier(String identifier) {
        return identifier;
    }

    @Override
    protected int fetchSize() {
        // 与旧实现一致，避免回归
        return 100;
    }

    @Override
    protected String columnsDataId() {
        return "";
    }

    @Override
    public Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                         String table, String connectId, String schema) {
        throw new UnsupportedOperationException("当前库类型不支持增量采集，无法读取源表字段进行校验");
    }
}
