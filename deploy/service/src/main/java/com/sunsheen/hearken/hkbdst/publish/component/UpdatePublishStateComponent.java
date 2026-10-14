package com.sunsheen.hearken.hkbdst.publish.component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集发布构件
 * 根据rescatalog_record_id从bdst_rescatalog_record表获取资料集数据
 */
@Service("UpdatePublishStateComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class UpdatePublishStateComponent extends ABaseComponent {

    
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "UpdatePublishStateComponent", memo = "更新资料集发布状态，根据rescatalog_record_id更新资料集状态", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_record_id", comment = "资料集记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    @Transactional
    public Object run(Map param) {
        String rescatalog_record_id = (String) param.get("rescatalog_record_id");
        Map data = new HashMap<>();
        data.put("rescatalog_record_id", rescatalog_record_id);
        Map map = new HashMap<>();
        map.put("data", data);
        map.put("dataId", "RescatalogRecord.pub");
        saveData.run(map);
       
        //插入资料集数据
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.queryById");
        queryParam.put("rescatalog_record_id", rescatalog_record_id);
        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        // 键名统一转小写：达梦驱动对 a.* 返回大写列名，直接入参会导致 :rescatalog_record_id 等绑定丢失
        Map<String, Object> rowData = lowerCaseKeys(resultList.get(0));
        rowData.put("rescatalog_record_id", rescatalog_record_id);
        rowData.put("rescatalog_type", "00");
        map.put("data", rowData);
        map.put("dataId", "RescatalogRecord.insertrescatalog");
        saveData.run(map);

        //插入资料集字段数据
        Map<String, Object> queryclomn = new HashMap<>();
        queryclomn.put("dataId", "RescatalogRecord.queryclomn");
        queryclomn.put("rescatalog_record_id", rescatalog_record_id);
        // 查询资料集字段数据
        List<Map<String, Object>> clomnList = (List<Map<String, Object>>) queryDataForList.run(queryclomn);
        // 快速采集创建时已写入 bdst_catalog_metadata_rel，发布前查已有 metadata_id，重复行跳过避免唯一约束冲突
        Map<String, Object> existParam = new HashMap<>();
        existParam.put("dataId", "Rescatalog.selectMetadataRelIds");
        existParam.put("rescatalog_record_id", rescatalog_record_id);
        List<Map<String, Object>> existList = (List<Map<String, Object>>) queryDataForList.run(existParam);
        java.util.Set<String> existMetadataIds = new java.util.HashSet<>();
        if (existList != null) {
            for (Map<String, Object> exist : existList) {
                Object mid = exist.get("metadata_id");
                if (mid == null) {
                    mid = exist.get("METADATA_ID");
                }
                if (mid != null) {
                    existMetadataIds.add(String.valueOf(mid));
                }
            }
        }
        List<Map<String, Object>> clomnDataList = new ArrayList<>();
        for (Map<String, Object> clomn : clomnList) {
            Map<String, Object> clomnData = lowerCaseKeys(clomn);
            Object metadataId = clomnData.get("metadata_id");
            if (metadataId != null && existMetadataIds.contains(String.valueOf(metadataId))) {
                continue;
            }
            clomnData.put("rescatalog_id", rescatalog_record_id);
            clomnDataList.add(clomnData);
        }
        if (!clomnDataList.isEmpty()) {
            map.put("data", clomnDataList);
            map.put("dataId", "RescatalogRecord.metadata_rel");
            saveData.run(map);
        }

        return true;
    }

    /** 行数据键名统一转小写，避免不同数据库驱动返回大写列名导致具名参数绑定丢失 */
    private Map<String, Object> lowerCaseKeys(Map<String, Object> row) {
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null) {
                result.put(entry.getKey().toLowerCase(), entry.getValue());
            }
        }
        return result;
    }
}
