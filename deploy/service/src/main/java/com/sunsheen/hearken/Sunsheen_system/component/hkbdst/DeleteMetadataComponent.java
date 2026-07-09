package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("DeleteMetadataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteMetadataComponent extends ABaseComponent {


    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;


    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteMetadataComponent", memo = "删除元数据管理接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
         Map data =(Map) param.get("data");
         String metadataId =(String) data.get("metadata_id");
         Map map = new HashMap<>();
         map.put("dataId", "MetaData.selectMetaDataAndConfig");
         map.put("metadata_id", metadataId);
         List<Map> run = (List<Map>)queryDataForList.run(map);
         if(run.size()>0){
             throw  new RuntimeException("元数据字段已采集，不能删除");
         }
        return saveData.run(param);
    }
}
