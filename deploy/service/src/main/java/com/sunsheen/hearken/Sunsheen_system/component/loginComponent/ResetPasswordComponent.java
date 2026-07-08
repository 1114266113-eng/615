package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.jfids.hearken.component.login.handler.SystemAdapterHandler;
import com.sunsheen.jfids.hearken.component.login.service.UserService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service("ResetPasswordComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class ResetPasswordComponent extends ABaseComponent {
    @Autowired
    private UserService userService;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
    @Autowired
    private SystemAdapterHandler systemAdapterHandler;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "ResetPasswordComponent", memo = "重置密码", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        SysUser user = systemAdapterHandler.getCurrentUser();
        param.put("update_by", user.getId());
        param.put("password", "$2a$10$zY8G6SqrrRXu7k4BtlWn6OOX1ymGUJ7KwWvCyh01nkc3vI2JQ/UeK");
        Map<String, Object> data = new HashMap<>();
        data.put("dataId", "userManagement.updateUserPassWord");
        data.put("data", param);
        saveData.run(data);
        return "重置密码成功";
    }

}
