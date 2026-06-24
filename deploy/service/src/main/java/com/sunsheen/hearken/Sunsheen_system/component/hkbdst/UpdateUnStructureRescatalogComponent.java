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


@Service("UpdateUnStructureRescatalogComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class UpdateUnStructureRescatalogComponent extends ABaseComponent {
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "UpdateUnStructureRescatalogComponent", memo = "修改资源目录",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        //删除资料集分类表数据
        Map<Object, Object> map1 = new HashMap<>();
        map1.put("dataId", "Rescatalog.deleteRescatalogAndType");
        map1.put("data", param);
        saveData.run(map1);
        //资料集分类表
        List<Map> typeId = (List<Map>) param.get("typeId");
        typeId.forEach(item -> {
            item.put("rescatalog_record_id", param.get("rescatalog_record_id"));
        });
        Map<Object, Object> map = new HashMap<>();
        map.put("dataId", "Rescatalog.insertRescatalogAndType");
        map.put("data", typeId);
        saveData.run(map);
          //资料集表
        Map<Object, Object> map5 = new HashMap<>();
        map5.put("dataId", "UnstructuredDataSet.updateUnstructuredData");
        map5.put("data", param);
       return  saveData.run(map5);
    }
}