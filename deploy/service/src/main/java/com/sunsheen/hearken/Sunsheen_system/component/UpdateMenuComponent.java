package com.sunsheen.hearken.Sunsheen_system.component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.dev.util.StringUtil;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
@Service("UpdateMenuComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class UpdateMenuComponent extends ABaseComponent {
      @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
@Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
      @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "UpdateMenuComponent", memo = "更新菜单接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
        Map data = (Map) param.get("data");
        String resource_code = (String) data.get("resource_code");
        String id = (String) data.get("id");
        if (!StringUtil.isEmpty(resource_code)) {
            Map menu = new HashMap<>();
            menu.put("resource_code", resource_code);
            menu.put("dataId","menuManagement.selectRoot");
            List<Map> root = (List<Map>) queryData.run(menu);
            if (root.size() >0) {
                String id1 = (String) root.get(0).get("id");
                if (!id1.equals(id)) {
                    throw new UnsupportedOperationException("路由重复");
                }
            }
        }
        Map answers = new HashMap<>();
        String pre_grade = data.get("pre_grade")==null?"":(String) data.get("pre_grade");
        if(!StringUtil.isEmpty(pre_grade)){
            data.put("grade", Integer.parseInt(pre_grade)+1);
        }
        answers.put("data", data);
        answers.put("dataId", "menuManagement.updateMenu");
        return  saveData.run(answers);
    }

}
