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
 * 数据录入接口说明构件（接口2）
 * 通过 rescatalog_id 获取接口1（数据录入）的访问 URL、请求体模板以及字段规则说明。
 * 请求方式 POST /data/DataPushDocument.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID"
 *   }
 * 返回结构化/非结构化录入接口的 URL、Content-Type、请求体模板、字段规则（元数据字段表格）。
 * 结构化字段规则会结合数据质量控制规则（必填/判重/正则）展示真实规则。
 */
@Service("DataPushDocumentComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class DataPushDocumentComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DataPushDocumentComponent", memo = "获取数据录入接口说明", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "接口说明，包含URL、请求体模板、字段规则")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }

        // 1. 查询资料集类型
        Map<String, Object> config = getRescatalogConfig(rescatalogId);
        if (config == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 对应的资料集配置");
        }
        String rescatalogType = config.get("rescatalog_type") == null ? "" : config.get("rescatalog_type").toString();

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rescatalog_type", rescatalogType);

        // 2. 按类型返回对应接口的 URL、请求体模板、字段规则
        if ("02".equals(rescatalogType)) {
            result.put("push_url", buildUnstructuredPush());
            result.put("field_rules", buildUnstructuredFieldRules());
        } else {
            result.put("push_url", buildStructuredPush(rescatalogId));
            result.put("field_rules", buildStructuredFieldRules(rescatalogId));
        }
        return result;
    }

    /**
     * 查询资料集配置（复用结构化录入的 DM）
     */
    private Map<String, Object> getRescatalogConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 结构化录入接口说明
     */
    private Map<String, Object> buildStructuredPush(String rescatalogId) {
        Map<String, Object> push = new HashMap<>();
        push.put("method", "POST");
        push.put("url", "/sunsheen_system/service/json/StructuredDataPush.json");
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        push.put("headers", headers);

        Map<String, Object> body = new HashMap<>();
        body.put("rescatalog_id", rescatalogId);
        List<Map<String, Object>> dataTemplate = new ArrayList<>();
        dataTemplate.add(new HashMap<>());
        body.put("data", dataTemplate);
        push.put("body_template", body);
        return push;
    }

    /**
     * 非结构化录入接口说明
     */
    private Map<String, Object> buildUnstructuredPush() {
        Map<String, Object> push = new HashMap<>();
        push.put("method", "POST");
        push.put("url", "/sunsheen_system/service/file/UnStructuredDataPush.json");
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "multipart/form-data");
        push.put("headers", headers);

        Map<String, Object> body = new HashMap<>();
        body.put("files", new ArrayList<>());
        body.put("rescatalog_id", "");
        push.put("body_template", body);
        return push;
    }

    /**
     * 结构化字段规则：读取资料集元数据字段表格，并结合数据质量控制规则（必填/判重/正则）
     */
    private List<Map<String, Object>> buildStructuredFieldRules(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        List<Map<String, Object>> metadataList = (List<Map<String, Object>>) queryDataForList.run(param);

        // 读取该资料集已配置的质量控制规则，按字段名聚合
        List<Map<String, Object>> qcRules = queryQcRules(rescatalogId);
        Map<String, List<Map<String, Object>>> ruleIndex = buildRuleIndex(qcRules);

        List<Map<String, Object>> rules = new ArrayList<>();
        if (metadataList == null) {
            return rules;
        }
        for (Map<String, Object> meta : metadataList) {
            Map<String, Object> rule = new HashMap<>();
            // 物理字段名优先取 metadata_code（与发布建表 MySQL 列名一致），name_item 作为回退
            String field = resolveColumn(meta);
            rule.put("field", field);
            rule.put("name", meta.get("metadata_name"));
            rule.put("type", meta.get("data_type"));
            rule.put("length", meta.get("data_length"));
            rule.put("format", meta.get("dataitemfmt"));
            rule.put("memo", meta.get("data_item_memo") != null ? meta.get("data_item_memo") : meta.get("metadata_memo"));
            // 从质量控制规则读取必填/判重/正则
            List<Map<String, Object>> fieldRules = ruleIndex.get(field);
            rule.put("required", hasRule(fieldRules, "required"));
            rule.put("unique", hasRule(fieldRules, "unique"));
            rule.put("regex", getRuleValue(fieldRules, "regex"));
            rule.put("rule_memo", getRuleMemo(fieldRules));
            rules.add(rule);
        }
        return rules;
    }

    /**
     * 查询该资料集已启用的质量控制规则
     */
    private List<Map<String, Object>> queryQcRules(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectQcRules");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    /**
     * 按字段名建立规则索引
     */
    private Map<String, List<Map<String, Object>>> buildRuleIndex(List<Map<String, Object>> qcRules) {
        Map<String, List<Map<String, Object>>> index = new HashMap<>();
        if (qcRules == null) {
            return index;
        }
        for (Map<String, Object> rule : qcRules) {
            String field = rule.get("field_name") == null ? "" : rule.get("field_name").toString();
            if (field.isEmpty()) {
                continue;
            }
            index.computeIfAbsent(field, k -> new ArrayList<>()).add(rule);
        }
        return index;
    }

    private boolean hasRule(List<Map<String, Object>> fieldRules, String type) {
        if (fieldRules == null) {
            return false;
        }
        for (Map<String, Object> r : fieldRules) {
            if (type.equals(r.get("rule_type") == null ? "" : r.get("rule_type").toString())) {
                return true;
            }
        }
        return false;
    }

    private String getRuleValue(List<Map<String, Object>> fieldRules, String type) {
        if (fieldRules == null) {
            return null;
        }
        for (Map<String, Object> r : fieldRules) {
            if (type.equals(r.get("rule_type") == null ? "" : r.get("rule_type").toString())) {
                return r.get("rule_value") == null ? null : r.get("rule_value").toString();
            }
        }
        return null;
    }

    private String getRuleMemo(List<Map<String, Object>> fieldRules) {
        if (fieldRules == null) {
            return null;
        }
        for (Map<String, Object> r : fieldRules) {
            if ("regex".equals(r.get("rule_type") == null ? "" : r.get("rule_type").toString())) {
                return r.get("rule_memo") == null ? null : r.get("rule_memo").toString();
            }
        }
        return null;
    }

    /**
     * 非结构化字段规则说明
     */
    private List<Map<String, Object>> buildUnstructuredFieldRules() {
        List<Map<String, Object>> rules = new ArrayList<>();

        Map<String, Object> filesRule = new HashMap<>();
        filesRule.put("field", "files");
        filesRule.put("name", "文件集合");
        filesRule.put("type", "file");
        filesRule.put("required", true);
        filesRule.put("memo", "文件集合，可一次推送多个文件");
        rules.add(filesRule);

        Map<String, Object> rescatalogRule = new HashMap<>();
        rescatalogRule.put("field", "rescatalog_id");
        rescatalogRule.put("name", "资料集ID");
        rescatalogRule.put("type", "string");
        rescatalogRule.put("required", true);
        rescatalogRule.put("memo", "资料集id");
        rules.add(rescatalogRule);

        return rules;
    }

    /**
     * 解析物理列名：优先取 metadata_code（与发布建表 MySQL 列名一致），name_item 作为回退
     */
    private String resolveColumn(Map<String, Object> meta) {
        Object code = meta.get("metadata_code");
        if (code != null && !code.toString().trim().isEmpty()) {
            return code.toString().trim();
        }
        Object nameItem = meta.get("name_item");
        return nameItem == null ? "" : nameItem.toString().trim();
    }
}
