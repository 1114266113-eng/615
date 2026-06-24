package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service("InsertMetaDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertMetaDataComponent extends ABaseComponent {
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "InsertMetaDataComponent", memo = "新增元数据",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
         Map data = (Map)param.get("data");
         data.put("dataId", "MetaData.selectByIdAndCodeAndType");
         List<Map> run =(List<Map>) queryData.run(data);
         if (run.size()>0){
             throw  new IllegalArgumentException("元数据字段已存在");
         }
         data.remove("dataId");
        return saveData.run(param);
    }
}
