package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevFlowExecutor;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 重跑（设计 §2.2 #20、§4.5，监控页工具栏「重跑」）。
 *
 * <pre>
 * POST /data/DevFlowRerun.json
 * { "run_id": "...", "node_ids": ["...", "..."] }   // node_ids 省略或为空 = 重跑整个时次
 * → { "run_id": "...", "rerun_nodes": 6, "msg": "已提交重跑" }
 * </pre>
 *
 * <p><b>重跑 = 同一实例内重跑，不新建实例</b>：两个唯一键
 * （{@code uk_dev_flow_run(flow_id, run_batch)}、{@code uk_dev_node_run(run_id, node_id)}）决定了
 * 一个时次里一个节点只有一行，所以只能把节点实例重置为 {@code waiting}（{@code rerun_flag='10'}），
 * 再由执行器只跑这些 {@code waiting} 节点及其下游。代价是 {@code log_text} 是覆盖式的（D3）。
 *
 * <p>正在运行的实例不允许重跑（避免两个人同时点）；正在运行的<b>节点</b>也会被跳过
 * （{@code updateNodeRunRerun*} 的 WHERE 带 {@code run_state <> 'running'}）。
 *
 * <p>与「运行流程」一样不加 {@code @Transactional}：这里是「重置状态 → 交异步执行」的顺序，
 * 重置必须先落库提交，异步执行体才读得到 {@code waiting} 的节点。
 */
@Service("DevFlowRerunComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevFlowRerunComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowRerunComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevFlowExecutor flowExecutor;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevFlowRerunComponent", memo = "离线开发：重跑时次（同一实例内重置节点并重新执行）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "run_id", comment = "流程执行实例ID（监控页选中的时次）"),
        @ParamItem(type = "java.util.List", name = "node_ids", comment = "要重跑的节点ID列表，省略或为空表示重跑整时次"),
        @ParamItem(type = "java.lang.String", name = "rerun_mode", comment = "重跑模式：SINGLE_NODE（仅当前节点）/ DOWNSTREAM（级联下游）/ ALL（整时次）"),
        @ParamItem(type = "java.lang.Boolean", name = "cascade_downstream", comment = "是否级联重跑下游节点，单节点重跑传 false")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "重跑结果：run_id / rerun_nodes / msg")
    })
    public Object run(Map param) {
        String runId = DevValues.str(param.get("run_id"));
        if (runId.isEmpty()) {
            throw new RuntimeException("参数 run_id 必传");
        }
        Map<String, Object> run = dataPort.selectById(DevNodeConstants.ID_SELECT_FLOW_RUN_BY_ID, "run_id", runId);
        if (run.isEmpty()) {
            throw new RuntimeException("运行实例不存在：" + runId);
        }
        if (DevNodeConstants.RUN_RUNNING.equals(DevValues.str(run.get("run_state")))) {
            throw new RuntimeException("实例正在运行（时次 " + run.get("run_batch")
                    + "），无法重跑；请等待执行结束后再重跑，或在监控页先终止");
        }

        List<Map<String, Object>> nodeRuns = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_NODE_RUN_BY_FLOW_RUN, "run_id", runId);
        if (nodeRuns.isEmpty()) {
            throw new RuntimeException("该运行实例没有节点实例，无法重跑：" + runId);
        }

        List<String> wantedNodeIds = DevValues.asStringList(param.get("node_ids"));
        String rerunMode = DevValues.str(param.get("rerun_mode"));
        boolean cascadeDownstream = true;
        if ("SINGLE_NODE".equalsIgnoreCase(rerunMode)
                || "false".equalsIgnoreCase(DevValues.str(param.get("cascade_downstream")))) {
            cascadeDownstream = false;
        }

        int rerunCount;
        if (wantedNodeIds.isEmpty()) {
            cascadeDownstream = true;
            dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_RERUN_ALL, row("run_id", runId));
            rerunCount = countRerunnable(nodeRuns, null);
        } else {
            Set<String> known = new LinkedHashSet<>();
            for (Map<String, Object> nodeRun : nodeRuns) {
                known.add(DevValues.str(nodeRun.get("node_id")));
            }
            List<String> unknown = new ArrayList<>();
            for (String nodeId : wantedNodeIds) {
                if (!known.contains(nodeId)) {
                    unknown.add(nodeId);
                }
            }
            if (!unknown.isEmpty()) {
                throw new RuntimeException("以下节点不属于该运行实例，无法重跑：" + String.join("、", unknown));
            }
            for (Map<String, Object> nodeRun : nodeRuns) {
                String nodeId = DevValues.str(nodeRun.get("node_id"));
                if (!wantedNodeIds.contains(nodeId)
                        || DevNodeConstants.RUN_RUNNING.equals(DevValues.str(nodeRun.get("run_state")))) {
                    continue;
                }
                dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_RERUN_ONE,
                        row("node_run_id", DevValues.str(nodeRun.get("node_run_id"))));
            }
            rerunCount = countRerunnable(nodeRuns, wantedNodeIds);
        }

        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_RUN_RERUN, row("run_id", runId));
        flowExecutor.executeAsync(runId, cascadeDownstream, wantedNodeIds);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("run_id", runId);
        result.put("flow_id", run.get("flow_id"));
        result.put("run_batch", run.get("run_batch"));
        result.put("rerun_nodes", rerunCount);
        String msg;
        if (wantedNodeIds.isEmpty()) {
            msg = "已提交整时次重跑（" + rerunCount + " 个节点）";
        } else if (!cascadeDownstream) {
            msg = "已提交单独重跑指定节点（" + rerunCount + " 个节点）";
        } else {
            msg = "已提交从指定节点开始重跑（" + rerunCount + " 个节点）";
        }
        result.put("msg", msg);
        logger.info("提交重跑：run_id={}，时次={}，指定节点={}，重跑节点数={}，级联下游={}",
                runId, run.get("run_batch"), wantedNodeIds, rerunCount, cascadeDownstream);
        return result;
    }

    /** 统计本次会被重置的节点数（正在运行的节点会被 SQL 跳过，不纳入统计） */
    private int countRerunnable(List<Map<String, Object>> nodeRuns, List<String> wantedNodeIds) {
        int count = 0;
        for (Map<String, Object> nodeRun : nodeRuns) {
            if (DevNodeConstants.RUN_RUNNING.equals(DevValues.str(nodeRun.get("run_state")))) {
                continue;
            }
            if (wantedNodeIds != null && !wantedNodeIds.contains(DevValues.str(nodeRun.get("node_id")))) {
                continue;
            }
            count++;
        }
        return count;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
