package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.hearken.component.login.entity.User;
import com.sunsheen.jfids.hearken.component.login.handler.SystemAdapterHandler;
import com.sunsheen.jfids.hearken.component.login.service.UserService;
import com.sunsheen.jfids.hearken.component.login.utils.InsertLogUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("InsertByRoleCodeComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertByRoleCodeComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
    @Autowired
    private InsertLogUtil insertLogUtil;
    @Autowired
    private UserService userService;
    @Autowired
    private SystemAdapterHandler systemAdapterHandler;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "InsertByRoleCodeComponent", memo = "新增角色权限接口", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        List<Map<String, Object>> data = (List<Map<String, Object>>) getCallParam(param, "data");
        if (data.size() == 0) {
            throw new IllegalArgumentException("菜单权限数据为空");
        }
        Map<String, Object> deleteData = new HashMap<>();
        deleteData.put("role_code", data.get(0).get("role_code"));
        Map<String, Object> data1 = new HashMap<>();
        data1.put("dataId", "selectPermission.deleteByRoleCode");
        data1.put("data", deleteData);
        saveData.run(data1);
        Map<String, Object> data2 = new HashMap<>();
        data2.put("dataId", "selectPermission.insertRoleAndPermission");
        data2.put("data", data);
        SysUser user = systemAdapterHandler.getCurrentUser();
        Map<String, Object> logParams = insertLogUtil.buildLoginLogParams(user.getAccount(), 1);
        insertLogUtil.saveLoginLog(logParams, "修改角色权限成功");
        return saveData.run(data2);
    }
}
