package com.sunsheen.hearken.bdst.external.api;

import java.util.ArrayList;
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
 * 数据清理规则查询构件
 * 通过 rescatalog_id 查询该资料集的数据清理规则（含清理条件）。
 * 请求方式 POST /data/CleanRuleQuery.json
 * 请求体:
 *   { "rescatalog_id": "资料集ID" }
 */
@Service("CleanRuleQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class CleanRuleQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "CleanRuleQueryComponent", memo = "查询资料集数据清理规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "清理规则")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);

        Map<String, Object> ruleParam = new HashMap<>();
        ruleParam.put("rescatalog_id", rescatalogId);
        ruleParam.put("dataId", "DataPush.selectCleanRule");
        List<Map<String, Object>> rules = (List<Map<String, Object>>) queryDataForList.run(ruleParam);
        if (rules == null || rules.isEmpty()) {
            result.put("clean_rule_id", null);
            result.put("enabled", "0");
            result.put("clean_time", "02:00");
            result.put("last_clean_time", null);
            result.put("conditions", new ArrayList<>());
            return result;
        }
        Map<String, Object> rule = rules.get(0);
        result.put("clean_rule_id", rule.get("clean_rule_id"));
        result.put("enabled", rule.get("enabled") == null ? "0" : rule.get("enabled").toString());
        result.put("clean_time", rule.get("clean_time") == null ? "02:00" : rule.get("clean_time").toString());
        result.put("last_clean_time", rule.get("last_clean_time"));

        Map<String, Object> condParam = new HashMap<>();
        condParam.put("clean_rule_id", rule.get("clean_rule_id"));
        condParam.put("dataId", "DataPush.selectCleanConditions");
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) queryDataForList.run(condParam);
        List<Map<String, Object>> condList = new ArrayList<>();
        if (conditions != null) {
            for (Map<String, Object> c : conditions) {
                Map<String, Object> item = new HashMap<>();
                item.put("field_name", c.get("field_name"));
                item.put("field_code", c.get("field_name"));
                item.put("operator", c.get("operator"));
                item.put("value", c.get("condition_value"));
                condList.add(item);
            }
        }
        result.put("conditions", condList);
        return result;
    }
}
