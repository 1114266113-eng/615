package com.sunsheen.hearken.bdst.external.api;

import java.util.ArrayList;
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
 * 资料集字段查询构件
 * 通过 rescatalog_id 获取资料集关联的目标库（数据库实例）信息，以及该资料集已绑定的元数据字段。
 * 请求方式 POST /data/RescatalogFieldQuery.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID"
 *   }
 * 返回资料集基本标识、目标库实例信息（database_type / connect_id / storage_id / table_code / table_name）、
 * 以及字段列表（英文字段名 / 中文字段名 / 字段类型）。
 * 关系型数据库、Neo4j、Elasticsearch 三种库型统一走元数据字段返回。
 */
@Service("RescatalogFieldQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class RescatalogFieldQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "RescatalogFieldQueryComponent", memo = "查询资料集字段及关联目标库", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集目标库实例信息及字段列表")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }

        // 1. 查询资料集配置（含关联目标库信息）
        Map<String, Object> config = getRescatalogConfig(rescatalogId);
        if (config == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 对应的资料集配置");
        }

        // 2. 组装返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rescatalog_name", config.get("rescatalog_name"));
        result.put("target_db", buildTargetDb(config));
        result.put("fields", buildFields(rescatalogId));
        return result;
    }

    /**
     * 查询资料集配置（复用 DataPush.selectRescatalogConfig，已 LEFT JOIN db_config_connect）
     */
    private Map<String, Object> getRescatalogConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 组装目标库（数据库实例）信息
     */
    private Map<String, Object> buildTargetDb(Map<String, Object> config) {
        Map<String, Object> targetDb = new HashMap<>();
        targetDb.put("database_type", config.get("database_type"));
        targetDb.put("connect_id", config.get("target_connect_id"));
        targetDb.put("storage_id", config.get("storage_id"));
        targetDb.put("table_code", config.get("table_code"));
        targetDb.put("table_name", config.get("table_name"));
        return targetDb;
    }

    /**
     * 组装字段列表：仅取已绑定且已发布的元数据字段（metadata_state='20'）
     */
    private List<Map<String, Object>> buildFields(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        List<Map<String, Object>> metadataList = (List<Map<String, Object>>) queryDataForList.run(param);

        List<Map<String, Object>> fields = new ArrayList<>();
        if (metadataList == null) {
            return fields;
        }
        for (Map<String, Object> meta : metadataList) {
            Map<String, Object> field = new HashMap<>();
            // 英文字段名优先取 metadata_code（与推送写入物理列名一致），name_item 作为回退
            field.put("field", resolveColumn(meta));
            field.put("name", meta.get("metadata_name"));
            field.put("type", meta.get("data_type"));
            fields.add(field);
        }
        return fields;
    }

    /**
     * 解析物理列名：优先取 metadata_code，name_item 作为回退
     */
    private String resolveColumn(Map<String, Object> meta) {
        Object code = meta.get("metadata_code");
        if (code != null && !code.toString().trim().isEmpty()) {
            return code.toString().trim();
        }
        Object nameItem = meta.get("name_item");
        return nameItem == null ? "" : nameItem.toString().trim();
    }
}
