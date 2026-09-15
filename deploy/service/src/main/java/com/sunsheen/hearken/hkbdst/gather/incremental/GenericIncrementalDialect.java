package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 通用兜底方言：用于「未识别或未在增量支持范围内的库类型」（如 SQL Server / DB2 / SQLite）。
 *
 * <p>目的有两个：
 * <ol>
 *   <li>非增量任务在该类库上保持旧行为（fetchSize=100、不加引号、不改自动提交），不因引入增量模块而回归；</li>
 *   <li>增量开关打开时由 {@link IncrementalPlanner} 依据 {@link #supportsIncremental()} 明确报错。</li>
 * </ol>
 */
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
        // 与旧实现保持一致，避免影响未纳入增量支持范围的库
        return 100;
    }

    @Override
    protected String columnsDataId() {
        return "";
    }

    @Override
    public Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                         String table, String connectId) {
        throw new UnsupportedOperationException("当前库类型不支持增量采集，无法读取源表字段进行校验");
    }
}
