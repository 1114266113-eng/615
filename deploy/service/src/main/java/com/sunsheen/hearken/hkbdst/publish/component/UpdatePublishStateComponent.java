package com.sunsheen.hearken.hkbdst.publish.component;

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
        System.out.println("++++++++"+queryParam);
        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        System.out.println("+++++1+++"+resultList);
        map.put("data", resultList.get(0));
        map.put("dataId", "RescatalogRecord.insertrescatalog");
        saveData.run(map);

        //插入资料集字段数据
        Map<String, Object> queryclomn = new HashMap<>();
        queryclomn.put("dataId", "RescatalogRecord.queryclomn");
        queryclomn.put("rescatalog_record_id", rescatalog_record_id);
        // 查询资料集字段数据
        List<Map<String, Object>> clomnList = (List<Map<String, Object>>) queryDataForList.run(queryclomn);
        map.put("data", clomnList);
        map.put("dataId", "RescatalogRecord.metadata_rel");
        saveData.run(map);

        return true;
    }
}
