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
 * 数据质量控制规则查询构件
 * 通过 rescatalog_id 查询该资料集已配置（启用）的质量控制规则，返回"规则组"结构，
 * 与前端"数据入库设置"的 RuleGroup 模型对齐，便于编辑回显。
 * 返回结构：
 *   [{
 *     "rule_id": "...",
 *     "required": true,
 *     "unique": false,
 *     "field_rules": [
 *       { "field_id": "元数据metadata_id", "field_code": "物理列名", "connector": "and", "regex": "..." }
 *     ]
 *   }]
 * 请求方式 POST /data/QcRuleQuery.json
 * 请求体:
 *   { "rescatalog_id": "资料集ID" }
 */
@Service("QcRuleQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QcRuleQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "QcRuleQueryComponent", memo = "查询资料集数据质量控制规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "rule_groups", comment = "规则组列表")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }

        // 1. 查询规则组
        List<Map<String, Object>> groups = queryQcRuleGroups(rescatalogId);
        // 2. 查询字段级规则
        List<Map<String, Object>> rules = queryQcRules(rescatalogId);

        // 3. 按规则组聚合
        Map<String, Map<String, Object>> groupMap = new HashMap<>();
        List<Map<String, Object>> result = new ArrayList<>();
        if (groups != null) {
            for (Map<String, Object> g : groups) {
                String groupId = str(g.get("rule_group_id"));
                if (groupId.isEmpty()) {
                    continue;
                }
                Map<String, Object> group = new HashMap<>();
                group.put("rule_id", groupId);
                group.put("required", "1".equals(str(g.get("required"))));
                group.put("unique", "1".equals(str(g.get("unique_flag"))));
                group.put("field_rules", new ArrayList<Map<String, Object>>());
                groupMap.put(groupId, group);
                result.add(group);
            }
        }

        // 无规则组的旧格式规则：归入单规则组（id 用规则 rule_id 之一）
        if (rules != null) {
            for (Map<String, Object> rule : rules) {
                String groupId = str(rule.get("rule_group_id"));
                Map<String, Object> group;
                if (groupId.isEmpty()) {
                    // 旧格式单规则，归入一个临时组
                    group = new HashMap<>();
                    group.put("rule_id", "legacy_group");
                    group.put("required", false);
                    group.put("unique", false);
                    group.put("field_rules", new ArrayList<Map<String, Object>>());
                    groupMap.put("legacy_group", group);
                    if (!result.contains(group)) {
                        result.add(group);
                    }
                } else {
                    group = groupMap.get(groupId);
                    if (group == null) {
                        continue;
                    }
                }
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> fieldRules = (List<Map<String, Object>>) group.get("field_rules");
                Map<String, Object> fr = new HashMap<>();
                fr.put("field_id", rule.get("field_name"));
                fr.put("field_code", rule.get("field_name"));
                fr.put("connector", rule.get("connector"));
                fr.put("regex", rule.get("rule_value"));
                fieldRules.add(fr);
            }
        }
        return result;
    }

    private List<Map<String, Object>> queryQcRuleGroups(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectQcRuleGroups");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    private List<Map<String, Object>> queryQcRules(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectQcRules");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
