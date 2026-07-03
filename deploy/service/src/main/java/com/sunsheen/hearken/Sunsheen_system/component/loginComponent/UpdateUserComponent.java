package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;
import com.alibaba.druid.util.StringUtils;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;


@Service("UpdateUserComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class UpdateUserComponent extends ABaseComponent {
 @Autowired
  private UserService userService;

  @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
     @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "UpdateUserComponent", memo = "修改用户信息",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "dataId", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        String userId = StpUtil.getLoginIdAsString();
        User user = userService.getById(userId);
        param.put("update_by", user.getId());
        String password = (String) param.get("password");
        if (!StringUtils.isEmpty(password)) {
         param.put("password",BCrypt.hashpw(password));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("dataId", "userManagement.updateUser");
        data.put("data", param);
        saveData.run(data);
        return "修改成功";
    }

}
