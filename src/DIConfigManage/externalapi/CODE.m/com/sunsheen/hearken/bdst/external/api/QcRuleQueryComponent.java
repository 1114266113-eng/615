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
 * 通过 rescatalog_id 查询该资料集已配置（启用）的质量控制规则，返回「字段级」结构，
 * 与前端"数据入库设置"的模型对齐，便于编辑回显。
 * 规则组已废弃，不再查询 bdst_qc_rule_group，也不再返回 connector。
 * 返回结构：
 *   [{
 *     "field_rules": [
 *       { "field_id": "物理列名", "field_code": "物理列名", "required": true, "unique": false, "regex": "..." }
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
        @ReturnItem(type = "java.util.List", name = "rule_configs", comment = "规则配置列表（含字段级规则）")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }

        // 查询字段级规则
        List<Map<String, Object>> rules = queryQcRules(rescatalogId);

        List<Map<String, Object>> fieldRules = new ArrayList<>();
        if (rules != null) {
            for (Map<String, Object> rule : rules) {
                String fieldName = str(rule.get("field_name"));
                if (fieldName.isEmpty()) {
                    continue;
                }
                String metadataId = str(rule.get("metadata_id"));
                Map<String, Object> fr = new HashMap<>();
                // 有 metadata_id 时回显它，便于前端再次保存时回填 field_id；否则回退物理列名
                fr.put("field_id", metadataId.isEmpty() ? fieldName : metadataId);
                fr.put("field_code", fieldName);
                fr.put("required", "1".equals(str(rule.get("required"))));
                fr.put("unique", "1".equals(str(rule.get("unique_flag"))));
                fr.put("regex", rule.get("rule_value"));
                fieldRules.add(fr);
            }
        }

        // 保持 rule_configs 数组外壳，与保存接口入参结构一致，便于前端直接回显与再次保存
        Map<String, Object> config = new HashMap<>();
        config.put("field_rules", fieldRules);
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(config);
        return result;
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
