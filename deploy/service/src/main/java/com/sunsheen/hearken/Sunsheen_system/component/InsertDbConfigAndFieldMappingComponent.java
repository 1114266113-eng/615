package com.sunsheen.hearken.Sunsheen_system.component;

import cn.hutool.core.util.IdUtil;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("InsertConfigAndFieldMappingComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertConfigAndFieldMappingComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "InsertConfigAndFieldMappingComponent", memo = "新增配置源数据字段",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        String in_db_config_id = IdUtil.getSnowflakeNextIdStr();
        param.put("in_db_config_id", in_db_config_id);
        param.put("data", param);
        param.put("dataId", "StructuredGather.insertDbConfig");
        saveData.run(param);

        param.remove("dataId");
        Map map = new HashMap();
        List<Map> data = (List<Map>) param.get("field_mappings");
        for (Map map1 : data) {
            map1.put("in_db_config_id", in_db_config_id);
        }
        map.put("dataId", "StructuredGather.insetFiledMapping");
        map.put("data", data);
        return saveData.run(map);
    }
}
