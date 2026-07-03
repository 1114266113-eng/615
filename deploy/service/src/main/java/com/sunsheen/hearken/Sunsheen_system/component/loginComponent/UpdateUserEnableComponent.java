package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.stp.StpUtil;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import org.springframework.stereotype.Service;
import com.sunsheen.jfids.system.bizass.annotation.*;


@Service("UpdateUserEnableComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class UpdateUserEnableComponent extends ABaseComponent  {
    @Autowired
    private UserService userService;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "UpdateUserEnableComponent", memo = "启用禁用",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "dataId", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
      String userId = StpUtil.getLoginIdAsString();
        User user = userService.getById(userId);
        param.put("update_by", user.getId());
        Map<String, Object> data = new HashMap<>();
        data.put("dataId", "userManagement.updateEnable");
        data.put("data", param);
        saveData.run(data);
        return "操作成功";
    }

}
