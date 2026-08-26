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
 * 数据清理规则保存构件（覆盖式保存）
 * 每个资料集配置一条数据清理规则：按字段条件（等于/大于/小于等）每天定时清理目标库数据。
 * 规则主记录存 bdst_rescatalog_clean_rule，清理条件存 bdst_rescatalog_clean_condition。
 * 字段基于资料集已选元数据 metadata_id（field_id），后端映射为物理列名。
 * 请求方式 POST /data/CleanRuleSave.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID",
 *     "enabled": "1",
 *     "clean_time": "02:00",
 *     "conditions": [
 *       { "field_id": "元数据metadata_id", "field_code": "物理列名", "operator": "eq|gt|lt|gte|lte", "value": "条件值" }
 *     ]
 *   }
 */
@Service("CleanRuleSaveComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class CleanRuleSaveComponent extends ABaseComponent {

    private static final java.util.Set<String> SUPPORTED_OPS =
            new java.util.HashSet<>(java.util.Arrays.asList("eq", "gt", "lt", "gte", "lte"));

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "CleanRuleSaveComponent", memo = "保存资料集数据清理规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.lang.String", name = "enabled", comment = "清理开关 1开 0关"),
        @ParamItem(type = "java.lang.String", name = "clean_time", comment = "每天执行时刻 HH:mm"),
        @ParamItem(type = "java.util.List", name = "conditions", comment = "清理条件集合")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String enabled = param.get("enabled") == null ? "0" : param.get("enabled").toString();
        String cleanTime = param.get("clean_time") == null ? "02:00" : param.get("clean_time").toString();
        if (!cleanTime.matches("^\\d{2}:\\d{2}$")) {
            throw new RuntimeException("clean_time 格式应为 HH:mm");
        }
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) param.get("conditions");
        if (conditions == null) {
            conditions = new java.util.ArrayList<>();
        }

        // 1. 查询资料集已选元数据，建立 metadata_id -> 物理列名 映射
        Map<String, String> colByMetaId = buildColumnMap(rescatalogId);

        // 2. 删除该资料集旧清理规则（主记录+条件）
        deleteOld(rescatalogId);

        // 3. 插入规则主记录
        String cleanRuleId = UUID.randomUUID().toString().replace("-", "");
        insertRule(rescatalogId, cleanRuleId, enabled, cleanTime);

        // 4. 插入清理条件
        int seq = 0;
        for (Map<String, Object> cond : conditions) {
            String metadataId = cond.get("field_id") == null ? "" : cond.get("field_id").toString();
            String physicalCol = cond.get("field_code") == null ? "" : cond.get("field_code").toString();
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
            String operator = cond.get("operator") == null ? "eq" : cond.get("operator").toString();
            if (!SUPPORTED_OPS.contains(operator)) {
                throw new RuntimeException("operator 不合法：" + operator + "，仅支持 eq/gt/lt/gte/lte");
            }
            insertCondition(cleanRuleId, rescatalogId, mappedCol, operator,
                    cond.get("value") == null ? null : cond.get("value").toString(), seq);
            seq++;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("clean_rule_id", cleanRuleId);
        result.put("enabled", enabled);
        result.put("clean_time", cleanTime);
        result.put("condition_count", seq);
        result.put("msg", "数据清理规则保存成功");
        return result;
    }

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

    private String resolveColumn(Map<String, Object> meta) {
        Object code = meta.get("metadata_code");
        if (code != null && !code.toString().trim().isEmpty()) {
            return code.toString().trim();
        }
        Object nameItem = meta.get("name_item");
        return nameItem == null ? "" : nameItem.toString().trim();
    }

    private void deleteOld(String rescatalogId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("rescatalog_id", rescatalogId);
        queryParam.put("dataId", "DataPush.selectCleanRule");
        List<Map<String, Object>> oldRules = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        if (oldRules != null && !oldRules.isEmpty()) {
            String oldRuleId = oldRules.get(0).get("clean_rule_id") == null
                    ? "" : oldRules.get(0).get("clean_rule_id").toString();
            Map<String, Object> delCond = new HashMap<>();
            Map<String, Object> condData = new HashMap<>();
            condData.put("clean_rule_id", oldRuleId);
            delCond.put("data", condData);
            delCond.put("dataId", "DataPush.deleteCleanConditionsByRule");
            saveData.run(delCond);
        }
        Map<String, Object> delRule = new HashMap<>();
        Map<String, Object> ruleData = new HashMap<>();
        ruleData.put("rescatalog_id", rescatalogId);
        delRule.put("data", ruleData);
        delRule.put("dataId", "DataPush.deleteCleanRuleByRescatalog");
        saveData.run(delRule);
    }

    private void insertRule(String rescatalogId, String cleanRuleId, String enabled, String cleanTime) {
        Map<String, Object> data = new HashMap<>();
        data.put("clean_rule_id", cleanRuleId);
        data.put("rescatalog_id", rescatalogId);
        data.put("enabled", enabled);
        data.put("clean_time", cleanTime);
        data.put("created_user_id", null);
        data.put("creation_date", now());
        data.put("last_updated_user_id", null);
        data.put("last_updated_date", now());
        Map<String, Object> record = new HashMap<>();
        record.put("dataId", "DataPush.insertCleanRule");
        record.put("data", data);
        saveData.run(record);
    }

    private void insertCondition(String cleanRuleId, String rescatalogId, String fieldName,
                                 String operator, String value, int seq) {
        Map<String, Object> data = new HashMap<>();
        data.put("condition_id", UUID.randomUUID().toString().replace("-", ""));
        data.put("clean_rule_id", cleanRuleId);
        data.put("rescatalog_id", rescatalogId);
        data.put("field_name", fieldName);
        data.put("operator", operator);
        data.put("condition_value", value);
        data.put("condition_seq", seq);
        Map<String, Object> record = new HashMap<>();
        record.put("dataId", "DataPush.insertCleanCondition");
        record.put("data", data);
        saveData.run(record);
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }
}
