package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据清理开关控制构件
 * 针对每个资料集手动开启或关闭数据清理功能。
 * 若该资料集尚未配置清理规则，则自动创建一条默认规则（默认每天 02:00 执行）。
 * 请求方式 POST /data/CleanRuleSwitch.json
 * 请求体:
 *   { "rescatalog_id": "资料集ID", "enabled": "1" }
 */
@Service("CleanRuleSwitchComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class CleanRuleSwitchComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "CleanRuleSwitchComponent", memo = "开关资料集数据清理功能", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.lang.String", name = "enabled", comment = "开关 1开 0关")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "开关结果")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String enabled = param.get("enabled") == null ? "0" : param.get("enabled").toString();
        if (!"1".equals(enabled) && !"0".equals(enabled)) {
            throw new RuntimeException("enabled 仅支持 1/0");
        }

        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("rescatalog_id", rescatalogId);
        queryParam.put("dataId", "DataPush.selectCleanRule");
        List<Map<String, Object>> rules = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (rules == null || rules.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("clean_rule_id", java.util.UUID.randomUUID().toString().replace("-", ""));
            data.put("rescatalog_id", rescatalogId);
            data.put("enabled", enabled);
            data.put("clean_time", "02:00");
            data.put("created_user_id", null);
            data.put("creation_date", now());
            data.put("last_updated_user_id", null);
            data.put("last_updated_date", now());
            Map<String, Object> record = new HashMap<>();
            record.put("dataId", "DataPush.insertCleanRule");
            record.put("data", data);
            saveData.run(record);
        } else {
            Map<String, Object> data = new HashMap<>();
            data.put("rescatalog_id", rescatalogId);
            data.put("enabled", enabled);
            data.put("last_updated_user_id", null);
            data.put("last_updated_date", now());
            Map<String, Object> record = new HashMap<>();
            record.put("dataId", "DataPush.updateCleanRuleEnabled");
            record.put("data", data);
            saveData.run(record);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("enabled", enabled);
        result.put("msg", "数据清理开关已更新");
        return result;
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }
}
