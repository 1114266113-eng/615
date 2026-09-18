package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.Map;

/** Oracle 增量方言：双引号标识符、fetchSize 预取；字段元数据 owner 取登录用户名大写（db_schema 是服务名） */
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
