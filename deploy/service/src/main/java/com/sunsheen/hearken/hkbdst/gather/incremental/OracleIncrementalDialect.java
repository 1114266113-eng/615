package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.Map;

/**
 * Oracle 增量方言：双引号标识符；fetchSize 预取即可（无需关闭自动提交）。
 *
 * <p>字段元数据查询的 owner 是「登录用户名（大写）」，与 db_schema（服务名，供拼接 JDBC URL）语义不同。
 */
public class OracleIncrementalDialect extends AbstractIncrementalDialect {

    @Override
    public String quoteIdentifier(String identifier) {
        return "\"" + identifier + "\"";
    }

    @Override
    protected String columnsDataId() {
        return "selectTableColumns.oracle";
    }

    @Override
    protected void fillColumnParams(Map<String, Object> param, Map<String, Object> connectInfo,
                                    String table, String connectId) {
        String owner = str(connectInfo.get("db_username")).toUpperCase();
        if (owner.isEmpty()) {
            owner = str(connectInfo.get("db_schema"));
        }
        param.put("owner", owner);
    }
}
