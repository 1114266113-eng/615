package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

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

    /** 探测 schema：按 db_public → public → db_schema 取第一个能读到列的候选，全不合格退回第一个 */
    @Override
    public String resolveSourceSchema(IDataPort queryPort, Map<String, Object> connectInfo,
                                      String table, String connectId) {
        List<String> candidates = schemaCandidates(connectInfo);
        for (String candidate : candidates) {
            if (!loadColumns(queryPort, connectInfo, table, connectId, candidate).isEmpty()) {
                return candidate;
            }
        }
        return candidates.isEmpty() ? "" : candidates.get(0);
    }

    @Override
    public String sourceTableRef(String table, String schema) {
        String namespace = str(schema);
        if (namespace.isEmpty()) {
            return quoteIdentifier(table);
        }
        return quoteIdentifier(namespace) + "." + quoteIdentifier(table);
    }

    /** PG 系 db_schema 存的是库名，schema 按 db_public → public → db_schema 依次尝试 */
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
