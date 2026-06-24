package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

@Service("SelectMetaDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectMetaDataComponent extends ABaseComponent {
  @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
    
   @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "SelectMetaDataComponent", memo = "资料集新增修改待选元数据查询",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "rescatalogId", comment = "资料集id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
          String rescatalog_record_id = (String) param.get("rescatalog_record_id");
          if (rescatalog_record_id == null || rescatalog_record_id.isEmpty()) {
          param.put("dataId", "MetaData.selectMetaDataAll");
          return queryData.run(param);
          }
          param.put("dataId", "Rescatalog.selectNoMetaDataByRescatalogId");
          return queryData.run(param);
    }
}
