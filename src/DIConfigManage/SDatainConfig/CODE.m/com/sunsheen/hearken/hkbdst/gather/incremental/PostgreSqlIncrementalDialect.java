package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    /**
     * PG 系里 {@code db_schema} 存的是「库名」（URL 用它拼 jdbc:...://ip:port/库名），
     * 而字段元数据查询要的是 schema(命名空间)，故按 {@code db_public} → {@code public} → {@code db_schema} 依次尝试。
     */
    @Override
    protected List<String> schemaCandidates(Map<String, Object> connectInfo) {
        List<String> candidates = new ArrayList<>();
        addCandidate(candidates, str(connectInfo.get("db_public")));
        addCandidate(candidates, "public");
        addCandidate(candidates, str(connectInfo.get("db_schema")));
        return candidates;
    }

    private static void addCandidate(List<String> candidates, String value) {
        if (!value.isEmpty() && !candidates.contains(value)) {
            candidates.add(value);
        }
    }
}
