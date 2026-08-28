package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据按需获取 - 保存构件
 * 按 rescatalog_id 覆盖式保存一条按需获取语句（关系型为 SQL，Neo4j 为 Cypher，Elasticsearch 为查询 DSL）。
 * 一个资料集仅保留一条，重复保存即覆盖。
 * 请求方式 POST /data/OnDemandSqlSave.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID（必填）",
 *     "query_content": "查询语句（SQL/Cypher/ES DSL）"
 *   }
 * 说明：目标库类型(db_type)根据 rescatalog_id 自动从资料集目标库配置获取；操作人(user_id)从当前登录会话自动获取。
 */
@Service("OnDemandSqlSaveComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class OnDemandSqlSaveComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "OnDemandSqlSaveComponent", memo = "保存资料集按需获取语句", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）"),
        @ParamItem(type = "java.lang.String", name = "query_content", comment = "查询语句（SQL/Cypher/ES DSL）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String queryContent = param.get("query_content") == null ? null : param.get("query_content").toString();
        if (queryContent == null || queryContent.trim().isEmpty()) {
            throw new RuntimeException("参数 query_content 必传（查询语句内容）");
        }

        // 目标库类型：根据 rescatalog_id 从资料集目标库配置自动获取
        String dbType = resolveDbType(rescatalogId);
        // 操作人：从当前登录会话自动获取
        String userId = getLoginUserId();

        // 先查是否已存在
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("rescatalog_id", rescatalogId);
        queryParam.put("dataId", "OnDemandSql.selectByRescatalog");
        List<Map<String, Object>> existing = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        Map<String, Object> data = new HashMap<>();
        data.put("rescatalog_id", rescatalogId);
        data.put("query_content", queryContent);
        data.put("db_type", dbType);
        Map<String, Object> record = new HashMap<>();
        record.put("data", data);

        if (existing != null && !existing.isEmpty()) {
            // 已存在 -> 更新
            data.put("last_updated_user_id", userId);
            record.put("dataId", "OnDemandSql.update");
        } else {
            // 不存在 -> 插入
            data.put("created_user_id", userId);
            record.put("dataId", "OnDemandSql.insert");
        }
        saveData.run(record);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("db_type", dbType);
        result.put("saved", true);
        return result;
    }

    /**
     * 根据 rescatalog_id 从资料集目标库配置自动获取目标库类型
     */
    private String resolveDbType(String rescatalogId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("rescatalog_id", rescatalogId);
        queryParam.put("dataId", "DataPush.selectTargetDbConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        if (list != null && !list.isEmpty() && list.get(0).get("database_type") != null) {
            String type = list.get(0).get("database_type").toString();
            return type.trim().isEmpty() ? null : type.trim();
        }
        return null;
    }

    /**
     * 从当前登录会话自动获取操作人ID
     */
    private String getLoginUserId() {
        try {
            return StpUtil.getLoginIdAsString();
        } catch (Exception e) {
            return null;
        }
    }
}
