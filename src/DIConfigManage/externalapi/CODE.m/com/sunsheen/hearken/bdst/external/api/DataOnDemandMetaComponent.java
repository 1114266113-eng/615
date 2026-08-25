package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据按需获取前置查询构件
 * 按 rescatalog_id 查询资料集的目标库类型（关系型数据库/Neo4j/ES），并返回对应的查询语句示例。
 * 请求方式 POST /json/DataOnDemandMeta.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID（必填）"
 *   }
 */
@Service("DataOnDemandMetaComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class DataOnDemandMetaComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DataOnDemandMetaComponent", memo = "数据按需获取前置查询（资料集类型与查询示例）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集类型、目标库类型与查询语句示例")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传（资料集ID）");
        }

        // 查询资料集目标库配置
        Map<String, Object> targetDb = getTargetDbConfig(rescatalogId);
        if (targetDb == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 的资料集配置");
        }

        String targetType = targetDb.get("database_type") == null ? "" : targetDb.get("database_type").toString();
        if (targetType.isEmpty()) {
            throw new RuntimeException("资料集目标库类型为空");
        }
        String lowerType = targetType.toLowerCase();
        String tableCode = targetDb.get("table_code") == null ? "" : targetDb.get("table_code").toString();

        // 组装返回：类型、中文名、目标对象、查询示例
        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rescatalog_name", targetDb.get("table_name"));
        result.put("rescatalog_type", targetDb.get("rescatalog_type"));
        result.put("target_type", lowerType);
        result.put("target_type_name", getTypeName(lowerType));
        result.put("table_code", tableCode);
        result.put("query_example", buildQueryExample(lowerType, tableCode));
        return result;
    }

    /**
     * 目标库类型中文名
     */
    private String getTypeName(String lowerType) {
        if (isRelationalDb(lowerType)) {
            return "关系型数据库";
        } else if ("neo4j".equals(lowerType)) {
            return "Neo4j图数据库";
        } else if ("elasticsearch".equals(lowerType)) {
            return "Elasticsearch";
        }
        return lowerType;
    }

    /**
     * 生成对应类型的查询语句示例
     */
    private Map<String, Object> buildQueryExample(String lowerType, String tableCode) {
        Map<String, Object> example = new HashMap<>();
        if (isRelationalDb(lowerType)) {
            example.put("type", "sql");
            example.put("example", "SELECT * FROM " + tableCode + " LIMIT 10");
        } else if ("neo4j".equals(lowerType)) {
            example.put("type", "cypher");
            example.put("example", "MATCH (n:" + tableCode + ") RETURN n LIMIT 10");
        } else if ("elasticsearch".equals(lowerType)) {
            example.put("type", "es_dsl");
            example.put("example", "{\"query\":{\"match_all\":{}},\"size\":10}");
        } else {
            example.put("type", "unknown");
            example.put("example", "");
        }
        return example;
    }

    /**
     * 判断是否为关系型数据库
     */
    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    /**
     * 查询资料集的目标库配置
     */
    private Map<String, Object> getTargetDbConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectTargetDbConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }
}
