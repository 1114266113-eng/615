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
 * 单个字段数据质量控制规则查询构件
 * 按 rescatalog_id + metadata_id 查询该元数据字段的管控规则（必填/判重/正则），返回单条对象。
 * 规则表 bdst_qc_rule 同时存 metadata_id 与 field_name（物理列名）：
 *   - metadata_id 用于按元数据查询与追溯
 *   - field_name  用于推送校验（数据行以物理列为 key）
 * 因此本构件可直接按 metadata_id 一步直查，无需再做元数据到物理列名的映射。
 * 请求方式 POST /json/QcFieldRuleQuery.json
 * 请求体:
 *   { "rescatalog_id": "资料集ID", "metadata_id": "元数据metadata_id" }
 * 返回（已配置）:
 *   { "rescatalog_id","metadata_id","field_name","required","unique","regex" }
 * 返回（未配置）: null（msg 提示该字段未配置质量控制规则）
 */
@Service("QcFieldRuleQueryComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QcFieldRuleQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "QcFieldRuleQueryComponent", memo = "查询资料集单个元数据字段的质量控制规则", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）"),
        @ParamItem(type = "java.lang.String", name = "metadata_id", comment = "元数据ID（必填）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "单条字段规则；未配置时为 null")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String metadataId = param.get("metadata_id") == null ? null : param.get("metadata_id").toString();
        if (metadataId == null || metadataId.trim().isEmpty()) {
            throw new RuntimeException("参数 metadata_id 必传");
        }

        Map<String, Object> query = new HashMap<>();
        query.put("rescatalog_id", rescatalogId);
        query.put("metadata_id", metadataId);
        query.put("dataId", "DataPush.selectQcRuleByField");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        if (list == null || list.isEmpty()) {
            return null;
        }
        Map<String, Object> rule = list.get(0);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", str(rule.get("rescatalog_id")));
        result.put("metadata_id", str(rule.get("metadata_id")));
        result.put("field_name", str(rule.get("field_name")));
        result.put("required", "1".equals(str(rule.get("required"))));
        result.put("unique", "1".equals(str(rule.get("unique_flag"))));
        result.put("regex", rule.get("rule_value"));
        return result;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
