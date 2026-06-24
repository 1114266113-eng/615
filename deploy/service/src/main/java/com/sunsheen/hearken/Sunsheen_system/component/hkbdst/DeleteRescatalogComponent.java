package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.util.HashMap;
import java.util.Map;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;


@Service("DeleteRescatalogComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteRescatalogComponent extends ABaseComponent {
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteRescatalogComponent", memo = "删除资料集接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
          //删除资料集分类表数据
        Map<Object, Object> map1 = new HashMap<>();
        map1.put("dataId", "Rescatalog.deleteRescatalogAndType");
        map1.put("data", param);
        saveData.run(map1);
         //删除资料集元数据表数据
        Map<Object, Object> map2 = new HashMap<>();
        map2.put("dataId", "Rescatalog.deleteRescatalogAndMetaData");
        map2.put("data", param);
        saveData.run(map2);
        //删除资料集
        Map<Object, Object> map3 = new HashMap<>();
        map3.put("dataId", "Rescatalog.deleteRescatalog");
        map3.put("data", param);
        return saveData.run(map3);
    
    }

}
