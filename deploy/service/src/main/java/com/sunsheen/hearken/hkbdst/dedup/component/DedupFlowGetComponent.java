package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 数据去重流程详情查询构件（编辑流程时回显节点与连线）。
 *
 * <p>请求方式 POST /data/DedupFlowGet.json
 */
@Service("DedupFlowGetComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowGetComponent extends ABaseComponent {

    @Autowired
    private DedupFlowService dedupFlowService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowGetComponent", memo = "查询数据去重流程详情", type = "data")
    @Params({
        @ParamItem(type = "String", name = "flow_id", comment = "流程Key")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "流程详情，含节点连线JSON")
    })
    public Object run(Map param) {
        String flowId = param == null || param.get("flow_id") == null ? "" : param.get("flow_id").toString().trim();
        if (flowId.isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        Map<String, Object> flow = dedupFlowService.get(flowId);
        if (flow == null) {
            throw new RuntimeException("流程不存在：" + flowId);
        }
        return flow;
    }
}
