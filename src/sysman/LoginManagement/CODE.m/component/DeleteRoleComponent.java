package com.sunsheen.hearken.Sunsheen_system.component;


import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("DeleteRoleComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteRoleComponent extends ABaseComponent {
 @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

       @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

   @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteRoleComponent", memo = "删除角色接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
        //type  0校验 1确认删除
         Integer type = (Integer)param.get("type");
         Integer roleId = (Integer) param.get("role_id");
         Map<String, Object> data = new HashMap<>();
            data.put("role_id", roleId);
         if(type==0){
            //校验角色下面是否有用户
            Map<String, Object> data1 = new HashMap<>();
            data1.put("dataId", "selectUser.seleteUserByRoleId");
            data1.put("role_id", roleId);
            List<Map<String, Object>> result =(List<Map<String, Object>>) queryData.run(data1);
            if(result.size()>0){
                return result;
            }
         }
            //确认删除角色以及角色下面的人员
            Map<String, Object> data2 = new HashMap<>();
            data2.put("dataId", "selectRole.deleteRole");
            data2.put("data", data);
            saveData.run(data2);
            Map<String, Object> data3 = new HashMap<>();
            data3.put("dataId", "selectRole.deleteUserByRoleId");
            data3.put("data", data);
            saveData.run(data3);
       return "删除成功";
         }
}
