package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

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

@Service("InsertDbConfigAndFieldMappingComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertDbConfigAndFieldMappingComponent extends ABaseComponent {

    // 使用 ThreadLocal 防止递归调用
    private static final ThreadLocal<Boolean> PROCESSING = ThreadLocal.withInitial(() -> false);

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "InsertDbConfigAndFieldMappingComponent", memo = "新增配置源数据字段", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        // 防止递归调用
        if (PROCESSING.get()) {
            System.err.println("检测到递归调用，跳过执行，返回空结果");
            return new HashMap<>();
        }

        try {
            PROCESSING.set(true);

            String in_db_config_id = IdUtil.getSnowflakeNextIdStr();
            param.put("in_db_config_id", in_db_config_id);
            
            // 创建保存配置的数据，避免循环引用
            Map<String, Object> configData = new HashMap<>();
            configData.put("in_db_config_id", in_db_config_id);
            // 添加其他必要的配置参数
            for (Object key : param.keySet()) {
                if (!"data".equals(key) && !"dataId".equals(key)) {
                    configData.put(key.toString(), param.get(key));
                }
            }
            
            Map<String, Object> configSaveParam = new HashMap<>();
            configSaveParam.put("data", configData);
            configSaveParam.put("dataId", "StructuredGather.insertDbConfig");

            // 保存配置
            saveData.run(configSaveParam);

            // 保存字段映射
            Map<String, Object> fieldMappingParam = new HashMap<>();
            List<Map> fieldMappings = (List<Map>) param.get("field_mappings");
            if (fieldMappings != null) {
                for (Map map1 : fieldMappings) {
                    map1.put("in_db_config_id", in_db_config_id);
                }
            }
            fieldMappingParam.put("dataId", "StructuredGather.insetFiledMapping");
            fieldMappingParam.put("data", fieldMappings);
            return saveData.run(fieldMappingParam);

        } finally {
            PROCESSING.remove();
        }
    }
}