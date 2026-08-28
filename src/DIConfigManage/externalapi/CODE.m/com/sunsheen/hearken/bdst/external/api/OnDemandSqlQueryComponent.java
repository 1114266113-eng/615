package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据按需获取 - 读取构件
 * 按 rescatalog_id 取回已保存的按需获取语句及库类型。
 * 请求方式 POST /data/OnDemandSqlQuery.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID（必填）"
 *   }
 * 返回:
 *   {
 *     "rescatalog_id": "资料集ID",
 *     "query_content": "查询语句（SQL/Cypher/ES DSL）",
 *     "db_type": "mysql|...|neo4j|elasticsearch",
 *     "exists": true/false
 *   }
 */
@Service("OnDemandSqlQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class OnDemandSqlQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "OnDemandSqlQueryComponent", memo = "按资料集取回已保存的按需获取语句", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集ID、查询语句、库类型")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }

        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("rescatalog_id", rescatalogId);
        queryParam.put("dataId", "OnDemandSql.selectByRescatalog");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        if (list != null && !list.isEmpty()) {
            Map<String, Object> row = list.get(0);
            result.put("query_content", row.get("query_content"));
            result.put("db_type", row.get("db_type"));
            result.put("exists", true);
        } else {
            result.put("query_content", null);
            result.put("db_type", null);
            result.put("exists", false);
        }
        return result;
    }
}
