package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 数据去重流程保存构件。
 *
 * <p>保存流程画布上配置的流程（Key、名称、说明、节点连线 JSON），
 * 以及「选择清洗数据」节点摘要：目标资料集、去重策略、去重字段、保留策略。
 * 请求方式 POST /data/DedupFlowSave.json
 */
@Service("DedupFlowSaveComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowSaveComponent extends ABaseComponent {

    @Autowired
    private DedupFlowService dedupFlowService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowSaveComponent", memo = "保存数据去重流程", type = "data")
    @Params({
        @ParamItem(type = "String", name = "flow_id", comment = "流程Key"),
        @ParamItem(type = "String", name = "flow_name", comment = "流程名称"),
        @ParamItem(type = "String", name = "description", comment = "流程说明"),
        @ParamItem(type = "String", name = "flow_json", comment = "节点与连线JSON"),
        @ParamItem(type = "String", name = "dataset_id", comment = "目标资料集ID"),
        @ParamItem(type = "String", name = "dataset_name", comment = "目标资料集名称"),
        @ParamItem(type = "String", name = "dedup_strategy", comment = "去重策略 exact/fields"),
        @ParamItem(type = "String", name = "dedup_fields", comment = "去重字段编码，逗号分隔"),
        @ParamItem(type = "String", name = "keep_strategy", comment = "保留策略 latest/earliest")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果")
    })
    public Object run(Map param) {
        String flowId = param == null || param.get("flow_id") == null ? "" : param.get("flow_id").toString().trim();
        String flowName = param == null || param.get("flow_name") == null ? "" : param.get("flow_name").toString().trim();
        if (flowId.isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        if (flowName.isEmpty()) {
            throw new RuntimeException("流程名称不能为空");
        }
        dedupFlowService.save(param);

        Map<String, Object> result = new HashMap<>();
        result.put("flow_id", flowId);
        result.put("flow_name", flowName);
        result.put("msg", "流程保存成功");
        return result;
    }
}
