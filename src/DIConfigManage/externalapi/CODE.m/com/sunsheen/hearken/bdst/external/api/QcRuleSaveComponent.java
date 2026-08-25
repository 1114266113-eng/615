package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据质量控制规则保存构件（覆盖式保存）
 * 支持前端"数据入库设置"保存的规则结构（rule_configs，基于资料集已选元数据 metadata_id）。
 * 前端规则模型为"规则组"：一个规则组含多个字段，required(组合必填)/unique(组合判重)作用于整个字段组合，
 * 组内字段通过 connector(and/or) 连接，每个字段可配置独立 regex。
 * 存储：规则组写入 bdst_qc_rule_group，字段级规则写入 bdst_qc_rule（通过 rule_group_id 关联）。
 * 兼容旧格式 rules（单条规则列表），不传 rule_configs 时按旧逻辑处理。
 * 请求方式 POST /data/QcRuleSave.json
 * 请求体（规则组格式，rule_id 由后端自动生成，前端无需传入）:
 *   {
 *     "rescatalog_id": "资料集ID",
 *     "rule_configs": [
 *       {
 *         "required": true,
 *         "unique": false,
 *         "field_rules": [
 *           { "field_id": "元数据metadata_id", "field_code": "物理列名", "connector": "and", "regex": "^1[3-9]\\d{9}$" }
 *         ]
 *       }
 *     ]
 *   }
 */
@Service("QcRuleSaveComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QcRuleSaveComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "QcRuleSaveComponent", memo = "保存资料集数据质量控制规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.util.List", name = "rule_configs", comment = "规则组集合（前端数据入库设置）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        List<Map<String, Object>> ruleConfigs = (List<Map<String, Object>>) param.get("rule_configs");
        if (ruleConfigs != null) {
            return saveRuleConfigs(rescatalogId, ruleConfigs);
        }
        // 兼容旧格式 rules（单条规则列表）
        List<Map<String, Object>> rules = (List<Map<String, Object>>) param.get("rules");
        if (rules != null) {
            return saveLegacyRules(rescatalogId, rules);
        }
        throw new RuntimeException("参数 rule_configs（或 rules）不能为空");
    }

    /**
     * 保存规则组（前端数据入库设置格式，基于元数据 metadata_id）
     */
    private Map<String, Object> saveRuleConfigs(String rescatalogId, List<Map<String, Object>> ruleConfigs) {
        // 1. 查询资料集已选元数据，建立 metadata_id -> 物理列名 映射
        Map<String, String> colByMetaId = buildColumnMap(rescatalogId);

        // 2. 删除该资料集旧规则组 + 旧规则
        deleteOld(rescatalogId);

        // 3. 逐规则组插入
        int groupCount = 0;
        int ruleCount = 0;
        for (Map<String, Object> group : ruleConfigs) {
            // rule_id 由后端自动生成（忽略前端传入，避免前端ID超长/不可控）
            String groupId = UUID.randomUUID().toString().replace("-", "");
            boolean required = bool(group.get("required"));
            boolean unique = bool(group.get("unique"));
            insertGroup(rescatalogId, groupId, required, unique, groupCount);

            List<Map<String, Object>> fieldRules = (List<Map<String, Object>>) group.get("field_rules");
            if (fieldRules != null) {
                int fieldSeq = 0;
                for (Map<String, Object> fr : fieldRules) {
                    String metadataId = str(fr.get("field_id"));
                    String physicalCol = str(fr.get("field_code"));
                    // 优先以资料集元数据映射的物理列名为准；若无则用前端传的 field_code
                    if (metadataId.isEmpty() && physicalCol.isEmpty()) {
                        continue;
                    }
                    String mappedCol = colByMetaId.get(metadataId);
                    if (mappedCol == null) {
                        mappedCol = physicalCol;
                    }
                    if (mappedCol.isEmpty()) {
                        continue;
                    }
                    String regex = fr.get("regex") == null ? null : fr.get("regex").toString();
                    String connector = fr.get("connector") == null ? null : fr.get("connector").toString();
                    insertFieldRule(rescatalogId, groupId, mappedCol, regex, connector, fieldSeq);
                    fieldSeq++;
                    ruleCount++;
                }
            }
            groupCount++;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rule_group_count", groupCount);
        result.put("rule_count", ruleCount);
        result.put("msg", "质量控制规则保存成功");
        return result;
    }

    /**
     * 兼容旧格式：单条规则列表（field_name + rule_type + rule_value）
     */
    private Map<String, Object> saveLegacyRules(String rescatalogId, List<Map<String, Object>> rules) {
        // 删除旧规则组与规则
        deleteOld(rescatalogId);
        int index = 0;
        for (Map<String, Object> rule : rules) {
            String fieldName = str(rule.get("field_name"));
            if (fieldName.isEmpty()) {
                throw new RuntimeException("规则[" + index + "]缺少 field_name（物理字段名）");
            }
            String ruleType = str(rule.get("rule_type"));
            if (ruleType.isEmpty()) {
                throw new RuntimeException("规则[" + index + "]缺少 rule_type");
            }
            insertFieldRule(rescatalogId, null, fieldName,
                    rule.get("rule_value") == null ? null : rule.get("rule_value").toString(),
                    rule.get("connector") == null ? null : rule.get("connector").toString(), index);
            index++;
        }
        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rule_count", index);
        result.put("msg", "质量控制规则保存成功");
        return result;
    }

    /**
     * 查询资料集已选元数据，建立 metadata_id -> 物理列名 映射
     */
    private Map<String, String> buildColumnMap(String rescatalogId) {
        Map<String, String> map = new HashMap<>();
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null) {
            return map;
        }
        for (Map<String, Object> meta : list) {
            String metaId = meta.get("metadata_id") == null ? "" : meta.get("metadata_id").toString();
            String col = resolveColumn(meta);
            if (!metaId.isEmpty() && !col.isEmpty()) {
                map.put(metaId, col);
            }
        }
        return map;
    }

    /**
     * 解析物理列名：优先取 metadata_code，其次 name_item
     */
    private String resolveColumn(Map<String, Object> meta) {
        Object code = meta.get("metadata_code");
        if (code != null && !code.toString().trim().isEmpty()) {
            return code.toString().trim();
        }
        Object nameItem = meta.get("name_item");
        return nameItem == null ? "" : nameItem.toString().trim();
    }

    private void deleteOld(String rescatalogId) {
        // 删除规则组（rescatalog_id 需放入 data 中作为 DM 参数）
        Map<String, Object> groupData = new HashMap<>();
        groupData.put("rescatalog_id", rescatalogId);
        Map<String, Object> deleteGroup = new HashMap<>();
        deleteGroup.put("data", groupData);
        deleteGroup.put("dataId", "DataPush.deleteQcRuleGroupsByRescatalog");
        saveData.run(deleteGroup);
        // 删除字段规则
        Map<String, Object> ruleData = new HashMap<>();
        ruleData.put("rescatalog_id", rescatalogId);
        Map<String, Object> deleteRule = new HashMap<>();
        deleteRule.put("data", ruleData);
        deleteRule.put("dataId", "DataPush.deleteQcRulesByRescatalog");
        saveData.run(deleteRule);
    }

    private void insertGroup(String rescatalogId, String groupId, boolean required,
                             boolean unique, int groupSeq) {
        Map<String, Object> data = new HashMap<>();
        data.put("rule_group_id", groupId);
        data.put("rescatalog_id", rescatalogId);
        data.put("required", required ? "1" : "0");
        data.put("unique_flag", unique ? "1" : "0");
        data.put("group_seq", groupSeq);
        data.put("created_user_id", null);
        data.put("creation_date", now());
        Map<String, Object> record = new HashMap<>();
        record.put("dataId", "DataPush.insertQcRuleGroup");
        record.put("data", data);
        saveData.run(record);
    }

    private void insertFieldRule(String rescatalogId, String groupId, String fieldName,
                                 String regex, String connector, int seq) {
        Map<String, Object> data = new HashMap<>();
        data.put("rule_id", UUID.randomUUID().toString().replace("-", ""));
        data.put("rescatalog_id", rescatalogId);
        data.put("rule_group_id", groupId);
        data.put("field_name", fieldName);
        data.put("rule_type", "regex");
        data.put("connector", connector);
        data.put("rule_value", regex);
        data.put("rule_memo", null);
        data.put("enabled", "1");
        data.put("rule_seq", seq);
        data.put("created_user_id", null);
        data.put("creation_date", now());
        data.put("last_updated_user_id", null);
        data.put("last_updated_date", now());
        Map<String, Object> record = new HashMap<>();
        record.put("dataId", "DataPush.insertQcRule");
        record.put("data", data);
        saveData.run(record);
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private boolean bool(Object o) {
        if (o == null) {
            return false;
        }
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        String s = o.toString();
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }
}
