package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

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

@Service("UpdateDbConfigAndFiledMappingComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class UpdateDbConfigAndFiledMappingComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;
    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "UpdateDbConfigAndFiledMappingComponent", memo = "修改数据库配置和源字段",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        if (param.get("in_db_config_id") == null){
            throw new RuntimeException("缺少数据库配置ID");
        }
        Map data = new HashMap();
        data.put("data", param);
        data.put("dataId", "StructuredGather.updateDbConfig");
        saveData.run(data);
        data.put("data", param);
        data.put("dataId", "StructuredGather.deleteFiledMapping");
        saveData.run(data);
        // 保存字段映射
        Map<String, Object> fieldMappingParam = new HashMap<>();
        List<Map> fieldMappings = (List<Map>) param.get("field_mappings");
        if (fieldMappings != null) {
            for (Map map1 : fieldMappings) {
                map1.put("in_db_config_id", param.get("in_db_config_id"));
            }
        }
        fieldMappingParam.put("dataId", "StructuredGather.insetFiledMapping");
        fieldMappingParam.put("data", fieldMappings);
        return saveData.run(fieldMappingParam);
    }
}
