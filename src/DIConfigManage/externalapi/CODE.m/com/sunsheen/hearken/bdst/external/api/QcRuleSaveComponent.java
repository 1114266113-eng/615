package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据质量控制规则保存构件（覆盖式保存）
 * 规则模型为「字段级」：每条字段规则自带 required(必填)/unique(单字段判重)/regex(正则)，
 * 字段的所有规则同时满足（AND）才通过，无 connector 连接关系。
 * 存储：全部写入 bdst_qc_rule（规则组表 bdst_qc_rule_group 已废弃，不再写入）。
 * 请求方式 POST /data/QcRuleSave.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID",
 *     "rule_configs": [
 *       {
 *         "field_rules": [
 *           { "field_id": "元数据metadata_id", "field_code": "物理列名", "required": true, "unique": true, "regex": "^[\\u4e00-\\u9fa5]{2,20}$" },
 *           { "field_id": "元数据metadata_id", "field_code": "物理列名", "required": false, "unique": false, "regex": "" }
 *         ]
 *       }
 *     ]
 *   }
 * 兼容旧格式 rules（单条规则列表），不传 rule_configs 时按旧逻辑处理（同样不写规则组）。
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
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "QcRuleSaveComponent", memo = "保存资料集数据质量控制规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.util.List", name = "rule_configs", comment = "规则集合（每项含 field_rules 字段级规则）")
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
     * 保存字段级规则（前端数据入库设置格式）
     */
    private Map<String, Object> saveRuleConfigs(String rescatalogId, List<Map<String, Object>> ruleConfigs) {
        // 1. 查询资料集已选元数据，建立 metadata_id -> 物理列名 映射
        Map<String, String> colByMetaId = buildColumnMap(rescatalogId);

        // 2. 删除该资料集旧规则（覆盖式保存）
        deleteOld(rescatalogId);

        // 3. 逐字段规则插入
        int ruleCount = 0;
        int seq = 0;
        for (Map<String, Object> config : ruleConfigs) {
            if (config == null) {
                continue;
            }
            List<Map<String, Object>> fieldRules = (List<Map<String, Object>>) config.get("field_rules");
            if (fieldRules == null || fieldRules.isEmpty()) {
                continue;
            }
            for (Map<String, Object> fr : fieldRules) {
                if (fr == null) {
                    continue;
                }
                String metadataId = str(fr.get("field_id"));
                String physicalCol = str(fr.get("field_code"));
                // 优先以资料集元数据映射的物理列名为准；若无则用前端传的 field_code
                if (metadataId.isEmpty() && physicalCol.isEmpty()) {
                    continue;
                }
                String mappedCol = colByMetaId.get(metadataId);
                if (mappedCol == null || mappedCol.isEmpty()) {
                    mappedCol = physicalCol;
                }
                if (mappedCol.isEmpty()) {
                    continue;
                }
                boolean required = bool(fr.get("required"));
                boolean unique = bool(fr.get("unique"));
                String regex = fr.get("regex") == null ? null : fr.get("regex").toString();
                insertFieldRule(rescatalogId, metadataId, mappedCol, required, unique, regex, seq);
                seq++;
                ruleCount++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rule_count", ruleCount);
        result.put("msg", "质量控制规则保存成功");
        return result;
    }

    /**
     * 兼容旧格式：单条规则列表（field_name + rule_type + rule_value）
     */
    private Map<String, Object> saveLegacyRules(String rescatalogId, List<Map<String, Object>> rules) {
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
            // 旧格式无字段级 required/unique 语义，统一置为 false，仅保留 regex；无 metadata_id 传 null
            insertFieldRule(rescatalogId, null, fieldName, false, false,
                    rule.get("rule_value") == null ? null : rule.get("rule_value").toString(), index);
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

    /**
     * 删除该资料集旧字段规则（规则组表已废弃，不再删除）
     */
    private void deleteOld(String rescatalogId) {
        Map<String, Object> ruleData = new HashMap<>();
        ruleData.put("rescatalog_id", rescatalogId);
        Map<String, Object> deleteRule = new HashMap<>();
        deleteRule.put("data", ruleData);
        deleteRule.put("dataId", "DataPush.deleteQcRulesByRescatalog");
        saveData.run(deleteRule);
    }

    /**
     * 插入单条字段级规则
     */
    private void insertFieldRule(String rescatalogId, String metadataId, String fieldName,
                                 boolean required, boolean unique, String regex, int seq) {
        Map<String, Object> data = new HashMap<>();
        data.put("rule_id", UUID.randomUUID().toString().replace("-", ""));
        data.put("rescatalog_id", rescatalogId);
        data.put("metadata_id", metadataId);
        data.put("field_name", fieldName);
        data.put("rule_type", "regex");
        data.put("required", required ? "1" : "0");
        data.put("unique_flag", unique ? "1" : "0");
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
