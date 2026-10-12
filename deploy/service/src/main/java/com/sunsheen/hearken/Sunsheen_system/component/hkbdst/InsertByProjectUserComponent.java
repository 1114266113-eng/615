package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 人员项目权限保存接口（事务性：先删后插）
 * 前端调用：/json/InsertByProjectUser.json，入参 { data: [{ project_id, user_id }] }
 * 全选清空时可传 [{ user_id }]，仅执行删除
 */
@Service("InsertByProjectUserComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertByProjectUserComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "InsertByProjectUserComponent", memo = "保存人员项目权限", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        List<Map<String, Object>> data = (List<Map<String, Object>>) getCallParam(param, "data");
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("人员项目权限数据为空");
        }
        Object userId = data.get(0).get("user_id");
        if (userId == null || "".equals(userId)) {
            throw new IllegalArgumentException("user_id不能为空");
        }

        // 1. 先按 user_id 删除原有授权
        Map<String, Object> deleteData = new HashMap<>();
        deleteData.put("user_id", userId);
        Map<String, Object> deleteParams = new HashMap<>();
        deleteParams.put("dataId", "DevProject.deleteProjectUser");
        deleteParams.put("data", deleteData);
        saveData.run(deleteParams);

        // 2. 再批量插入新授权（跳过仅含 user_id 的占位行）
        List<Map<String, Object>> insertList = new ArrayList<>();
        for (Map<String, Object> row : data) {
            if (row.get("project_id") != null && !"".equals(row.get("project_id"))) {
                insertList.add(row);
            }
        }
        if (!insertList.isEmpty()) {
            Map<String, Object> insertParams = new HashMap<>();
            insertParams.put("dataId", "DevProject.insertProjectUser");
            insertParams.put("data", insertList);
            return saveData.run(insertParams);
        }
        return null;
    }
}
