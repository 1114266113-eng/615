package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.dev.util.StringUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("InsertMenuComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertMenuComponent extends ABaseComponent {
    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "InsertMenuComponent", memo = "新增菜单接口", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        Map data = (Map) param.get("data");
        String resource_code = (String) data.get("resource_code");
        Map menu = new HashMap<>();
        if (!StringUtil.isEmpty(resource_code)) {
            menu.put("resource_code", resource_code);
            menu.put("dataId", "menuManagement.selectRoot");
            List root = (List) queryData.run(menu);
            if (root.size() > 0) {
                throw new UnsupportedOperationException("路由重复");
            }
        }
        Map answers = new HashMap<>();
        answers.put("data", data);
        answers.put("dataId", "menuManagement.insertMenu");
        return saveData.run(answers);
    }

}
