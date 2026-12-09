package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 去重流程执行进度查询构件。
 *
 * <p>前端执行进度弹窗轮询本接口获取实例状态、节点进度、行数与日志。
 * 请求方式 POST /data/DedupFlowRunQuery.json
 */
@Service("DedupFlowRunQueryComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowRunQueryComponent extends ABaseComponent {

    @Autowired
    private DedupFlowRunService dedupFlowRunService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowRunQueryComponent", memo = "查询去重流程执行进度", type = "data")
    @Params({
        @ParamItem(type = "String", name = "run_id", comment = "执行实例ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "执行实例与节点进度")
    })
    public Object run(Map param) {
        String runId = param == null || param.get("run_id") == null ? "" : param.get("run_id").toString().trim();
        if (runId.isEmpty()) {
            throw new RuntimeException("run_id 不能为空");
        }
        Map<String, Object> run = dedupFlowRunService.getRun(runId);
        if (run == null) {
            throw new RuntimeException("执行实例不存在：" + runId);
        }
        return run;
    }
}
