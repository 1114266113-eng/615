package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("SelectUnstructureConfigComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectUnstructureConfigComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GridDataComponent")
    IDataPort gridData;
    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "SelectUnstructureConfigComponent", memo = "查询非结构化采集任务",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
         String rescatalogTypeId =(String) param.get("rescatalog_type_id");
         if (StringUtils.isEmpty(rescatalogTypeId)) {
             throw new RuntimeException("缺少参数rescatalog_type_id");
         }
         Map data = new HashMap();
         data.put("dataId", "RescatalogType.selectNodeByBelongto");
         data.put("belongto", rescatalogTypeId);
         List<Map> run =(List<Map>) queryDataForList.run(data);
         for (Map map : run) {
         }
        return null;
    }
}
