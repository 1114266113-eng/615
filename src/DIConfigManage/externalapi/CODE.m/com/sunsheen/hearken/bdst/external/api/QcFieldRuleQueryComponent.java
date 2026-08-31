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
 * 资料集数据质量控制规则查询构件（字段级，扁平列表）
 * 以 rescatalog_id 为维度查询该资料集的管控规则：
 *   - 只传 rescatalog_id：返回该资料集的全部字段规则
 *   - 同时传 metadata_id：只返回该元数据字段的规则（0 或 1 条）
 * 统一返回规则列表（数组），便于调用方一致处理；未配置任何规则时返回空数组。
 * 规则表 bdst_qc_rule 同时存 metadata_id 与 field_name（物理列名）：
 *   - metadata_id 用于按元数据查询与追溯
 *   - field_name  用于推送校验（数据行以物理列为 key）
 * 请求方式 POST /json/QcFieldRuleQuery.json
 * 请求体:
 *   { "rescatalog_id": "资料集ID" }
 *   { "rescatalog_id": "资料集ID", "metadata_id": "元数据ID" }   // 可选，精确过滤某个字段
 * 返回:
 *   [
 *     { "rescatalog_id","metadata_id","field_name","required","unique","regex" }
 *   ]
 */
@Service("QcFieldRuleQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QcFieldRuleQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "QcFieldRuleQueryComponent", memo = "查询资料集数据质量控制规则（字段级列表）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）"),
        @ParamItem(type = "java.lang.String", name = "metadata_id", comment = "元数据ID（可选，传则只返回该字段规则）")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "rules", comment = "字段规则列表；未配置时为空数组")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String metadataId = param.get("metadata_id") == null ? null : param.get("metadata_id").toString();
        if (metadataId != null && metadataId.trim().isEmpty()) {
            metadataId = null;
        }

        // 指定 metadata_id 时走精确查询（命中 idx_qc_rule_res_meta 索引）；否则按资料集查全部
        Map<String, Object> query = new HashMap<>();
        query.put("rescatalog_id", rescatalogId);
        if (metadataId != null) {
            query.put("metadata_id", metadataId);
            query.put("dataId", "DataPush.selectQcRuleByField");
        } else {
            query.put("dataId", "DataPush.selectQcRules");
        }
        List<Map<String, Object>> rows = (List<Map<String, Object>>) queryDataForList.run(query);

        List<Map<String, Object>> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        for (Map<String, Object> rule : rows) {
            String fieldName = str(rule.get("field_name"));
            if (fieldName.isEmpty()) {
                continue;
            }
            Map<String, Object> item = new HashMap<>();
            item.put("rescatalog_id", str(rule.get("rescatalog_id")));
            item.put("metadata_id", str(rule.get("metadata_id")));
            item.put("field_name", fieldName);
            item.put("required", "1".equals(str(rule.get("required"))));
            item.put("unique", "1".equals(str(rule.get("unique_flag"))));
            item.put("regex", rule.get("rule_value"));
            result.add(item);
        }
        return result;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
