package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 去重流程取消执行构件。
 *
 * <p>请求方式 POST /data/DedupFlowRunCancel.json
 */
@Service("DedupFlowRunCancelComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowRunCancelComponent extends ABaseComponent {

    @Autowired
    private DedupFlowRunService dedupFlowRunService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowRunCancelComponent", memo = "取消去重流程执行", type = "data")
    @Params({
        @ParamItem(type = "String", name = "run_id", comment = "执行实例ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "取消结果")
    })
    public Object run(Map param) {
        String runId = param == null || param.get("run_id") == null ? "" : param.get("run_id").toString().trim();
        if (runId.isEmpty()) {
            throw new RuntimeException("run_id 不能为空");
        }
        dedupFlowRunService.cancelRun(runId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("run_id", runId);
        result.put("status", "40");
        result.put("msg", "已取消执行");
        return result;
    }
}
