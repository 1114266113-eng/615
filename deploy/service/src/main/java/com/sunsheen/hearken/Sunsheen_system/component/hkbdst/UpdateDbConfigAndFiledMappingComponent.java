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

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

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
        // 采集方式或增量字段变化时重置水位（口径同快速采集）；未传 cron_expr 时沿用库中原值
        prepareIncrementalAndCron(param);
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

    /**
     * 采集方式（gather_mode）或增量字段变化时重置水位与上次增量时间；
     * 旁路调用未传 cron_expr 时沿用库中原值，避免清空已配的定时。
     */
    private void prepareIncrementalAndCron(Map param) {
        String inDbConfigId = str(param.get("in_db_config_id"));
        Map<String, Object> query = new HashMap<>();
        query.put("dataId", "QuickGather.selectTaskById");
        query.put("in_db_config_id", inDbConfigId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<String, Object> old = list.get(0);
        // 旁路调用未传 cron_expr：沿用原值，避免清空已配的定时
        if (param.get("cron_expr") == null) {
            param.put("cron_expr", old.get("cron_expr"));
        }
        String gatherMode = str(param.get("gather_mode"));
        String field = str(param.get("incremental_field"));
        if (gatherMode.equals(str(old.get("gather_mode")))
                && field.equalsIgnoreCase(str(old.get("incremental_field")))) {
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        Map<String, Object> saveParam = new HashMap<>();
        saveParam.put("dataId", "Bdst_base.reset_incremental_value");
        saveParam.put("data", data);
        saveData.run(saveParam);
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
