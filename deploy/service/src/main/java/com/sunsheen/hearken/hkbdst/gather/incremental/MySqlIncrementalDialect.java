package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * MySQL / MariaDB 增量方言：反引号标识符；只有 {@code Integer.MIN_VALUE} 才是真正的流式游标。
 */
public class MySqlIncrementalDialect extends AbstractIncrementalDialect {

    @Override
    public String quoteIdentifier(String identifier) {
        return "`" + identifier + "`";
    }

    @Override
    public void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException {
        // MySQL Connector/J：非 MIN_VALUE 的 fetchSize 会被忽略，结果集全量入内存（大表 OOM 风险）
        ps.setFetchSize(Integer.MIN_VALUE);
    }

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.mysql";
    }
}
