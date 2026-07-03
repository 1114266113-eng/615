package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
@Service("DeleteMenuComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteMenuComponent extends ABaseComponent {
     @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;


    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteMenuComponent", memo = "删除菜单以及关系接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", param.get("id"));
        Map<String, Object> data1 = new HashMap<>();
        data1.put("dataId", "menuManagement.deleteMenu");
        data1.put("data", data);
        saveData.run(data1);
         Map<String, Object> data2 = new HashMap<>();
        data2.put("dataId", "menuManagement.deleteMenuAndRole");
        data2.put("data", data);
        saveData.run(data2);
          Map<String, Object> data3 = new HashMap<>();
        data3.put("dataId", "menuManagement.deleteMenuAndUser");
        data3.put("data", data);
         saveData.run(data3);
         return "删除成功";
    }

}
