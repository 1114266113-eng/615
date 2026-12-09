package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 去重流程历史执行记录查询构件。
 *
 * <p>请求方式 POST /data/DedupFlowRunList.json
 */
@Service("DedupFlowRunListComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowRunListComponent extends ABaseComponent {

    @Autowired
    private DedupFlowRunService dedupFlowRunService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowRunListComponent", memo = "查询去重流程历史执行记录", type = "data")
    @Params({
        @ParamItem(type = "String", name = "flow_id", comment = "流程Key，为空时查询全部"),
        @ParamItem(type = "String", name = "limit", comment = "返回条数，默认20")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "执行记录列表")
    })
    public Object run(Map param) {
        String flowId = param == null || param.get("flow_id") == null ? "" : param.get("flow_id").toString().trim();
        int limit = 20;
        if (param != null && param.get("limit") != null) {
            try {
                limit = Integer.parseInt(param.get("limit").toString().trim());
            } catch (Exception ignore) {
                limit = 20;
            }
        }
        return dedupFlowRunService.listRuns(flowId, limit);
    }
}
