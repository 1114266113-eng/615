package com.sunsheen.hearken.hkbdst.filein;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.common.db.ddl.DDLResult;
import com.sunsheen.hearken.hkbdst.common.db.ddl.JdialectsDDLGenerator;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化资料集发布构件
 * 根据rescatalog_record_id从bdst_rescatalog_record表获取资料集数据
 */
@Service("UnstructuredPublishComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class UnstructuredPublishComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
	InterfaceUtils inter;
    
    @Override
    @WebRemote
    @Component(name = "UnstructuredPublishComponent", memo = "非结构化资料集发布，根据rescatalog_record_id获取资料集数据", type = "data")   
    @Params({
        @ParamItem(type = "String", name = "rescatalog_record_id", comment = "资料集ID")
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
        //修改状态为已发布
        saveData.run(map);
       
        //插入资料集数据
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "UnRescatalogRecord.selectRec");
        queryParam.put("rescatalog_record_id", rescatalog_record_id);
        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        //rescatalog_type
        resultList.get(0).put("rescatalog_type", "02");
        //target_connect_id
        resultList.get(0).put("target_connect_id", resultList.get(0).get("storage_id"));
        map.put("data", resultList.get(0));
        map.put("dataId", "RescatalogRecord.insertrescatalog");
        saveData.run(map);

        //获取存储方式的文件夹信息
        Map<String, Object> storageInfo = new HashMap<>();
        storageInfo.put("dataId", "UnRescatalogRecord.select");
        storageInfo.put("rescatalog_record_id", rescatalog_record_id);
        List<Map<String, Object>> storageResultList = (List<Map<String, Object>>) queryDataForList.run(storageInfo);
        if (storageResultList == null || storageResultList.isEmpty()) {
            throw new RuntimeException("未找到资料集id为" + rescatalog_record_id + "的存储方式信息");
        }
        for(Map<String, Object> storageData : storageResultList){
            //在存储介质中创建目录，暂时没有创建目录
            createStorageDir(storageData);
        }

        return "发布成功";
    }

    private void createStorageDir(Map<String, Object> storageData) {
        // TODO Auto-generated method stub
        //获取目录信息
        Map<String, Object> map = new HashMap<>();
        map.put("dataId", "UnRescatalogRecord.selectDir");
        map.put("bdst_rescatalog_type_id", storageData.get("bdst_rescatalog_type_id"));
        List<Map<String, Object>> storageResultList = (List<Map<String, Object>>) queryDataForList.run(map);
        String storage_path = "";
        for(Map<String, Object> dirData : storageResultList){
            storage_path += (String) dirData.get("text") + "/";
        }
        if(storage_path.isEmpty()){
            throw new RuntimeException("资料集id为" + storageData.get("bdst_rescatalog_type_id") + "的目录信息为空");
        }
        String storage_type = storageData.get("storage_type").toString();
    }
}
