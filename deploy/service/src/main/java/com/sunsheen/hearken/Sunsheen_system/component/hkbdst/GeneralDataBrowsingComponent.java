package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.ObjectUtil;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("GeneralDataBrowsingComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GeneralDataBrowsingComponent  extends ABaseComponent {


    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;
    @Autowired
    @Qualifier("GridDataComponent")
    IDataPort gridDataComponent;
    @Autowired
    InterfaceUtils inter;
    @Override
    @WebRemote
    @Component(name = "GeneralDataBrowsingComponent", memo = "数据浏览统一接口", type = "data")
    @Params({
            @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");
        if (rescatalog_id == null || rescatalog_id.trim().isEmpty()) {
            throw new RuntimeException("rescatalog_id不能为空");
        }

        Map map = new HashMap<>();
        map.put("rescatalog_id", rescatalog_id);
        map.put("dataId", "Rescatalog.selectRescataLogNew");
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(map);
        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到发布的资料集，rescatalog_id=" + rescatalog_id);
        }
        Map tableConfig = resultList.get(0);
         String targetConnectId = (String)tableConfig.get("target_connect_id");
        map.put("connectId", tableConfig.get("target_connect_id"));
        map.put("dataId", "StructuredGather.selectConfigById");
        List<Map<String, Object>> fieldList = (List<Map<String, Object>>) queryDataForList.run(map);
        if (fieldList == null || fieldList.isEmpty()) {
            //去bdst_rescatalog_file查询
            Map gridMap =new HashMap();
            gridMap.put("dataId","RescatalogFile.selectList");
            gridMap.put("start",param.get("start"));
            gridMap.put("limit",param.get("pageSize"));
            gridMap.put("rescatalog_id",rescatalog_id);
             Object run = gridDataComponent.run(gridMap);
             if(ObjectUtil.isEmpty(run)) {
                 throw new RuntimeException("未找到数据源配置信息，connectId=" + targetConnectId);
             }else {
                 return run;
             }
        }
         Map<String, Object> stringObjectMap = fieldList.get(0);
        String storage_type = (String) stringObjectMap.get("storage_type");
        String type=storage_type;
         if (storage_type.equals("neo4j")){
            storage_type="GetNeo4jData";
        }else if (storage_type.equals("elasticsearch")){
            storage_type="GetEsData";
        }else {
            storage_type="GetTableMessageByRescatalogId";
        }
        String componentName = String.format("%s%sComponent", storage_type.substring(0, 1).toUpperCase(), storage_type.substring(1));
        IDataPort port = inter.getIDataPortByComponentName(componentName);
         return port.run(param);
    }
}
