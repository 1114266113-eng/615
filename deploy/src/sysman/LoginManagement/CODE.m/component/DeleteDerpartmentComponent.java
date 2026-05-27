package com.sunsheen.hearken.Sunsheen_system.component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;




@Service("DeleteDerpartmentComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteDerpartmentComponent extends ABaseComponent {

     @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;


   @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteDerpartmentComponent", memo = "删除组织接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
        //type  0校验 1确认删除
         Integer type = (Integer)(param.get("type"));
         Integer departmentId = (Integer) param.get("department_id");
         Map<String, Object> data = new HashMap<>();
            data.put("department_id", departmentId);
         if(type==0){
            //校验角色下面是否有用户
            Map<String, Object> data1 = new HashMap<>();
            data1.put("dataId", "organizationManagement.selectUserByDepartment");
            data1.put("department_id", departmentId);
            List<Map<String, Object>> result =(List<Map<String, Object>>) queryData.run(data1);
            if(result.size()>0){
                return result;
            }
         }
            //确认删除组织以及组织下面的人员
            Map<String, Object> data2 = new HashMap<>();
            data2.put("dataId", "organizationManagement.deleteDepartment");
            data2.put("data", data);
            saveData.run(data2);
            Map<String, Object> data3 = new HashMap<>();
            data3.put("dataId", "organizationManagement.deleteDepartmentAndUser");
            data3.put("data", data);
            saveData.run(data3);
       return "删除成功";
    }


}
