package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import cn.hutool.core.util.IdUtil;
import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.dev.util.StringUtil;
import com.sunsheen.jfids.hearken.component.login.entity.User;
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


@Service("InsertUserComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertUserComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
    @Autowired
    private UserService userService;
    @Autowired
    private SystemAdapterHandler systemAdapterHandler;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "InsertUserComponent", memo = "添加用户", type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "data", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        SysUser user = systemAdapterHandler.getCurrentUser();
        //校验用户名
        User user1 = userService.getByAccount(param.get("account").toString());
        if (!StringUtil.isEmpty(user1.getAccount())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        param.put("create_by", user.getId());
        param.put("user_id", IdUtil.getSnowflakeNextIdStr());
        param.put("password", "$2a$10$zY8G6SqrrRXu7k4BtlWn6OOX1ymGUJ7KwWvCyh01nkc3vI2JQ/UeK");
        Map<String, Object> data = new HashMap<>();
        data.put("dataId", "userManagement.insertUser");
        data.put("data", param);
        saveData.run(data);
        Map<String, Object> data2 = new HashMap<>();
        data2.put("dataId", "userManagement.insertDepartmentAndUser");
        data2.put("data", param);
        saveData.run(data2);
        return "添加成功";
    }

}
