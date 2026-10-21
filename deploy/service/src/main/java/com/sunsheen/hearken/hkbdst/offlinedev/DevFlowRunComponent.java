package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
 * 离线开发 · 运行流程（设计 §2.2 #13、§4.4）。
 *
 * <pre>
 * POST /data/DevFlowRun.json
 * { "flow_id": "...", "biz_date": "2026-10-12", "trigger_type": "manual" }
 * → { "run_id": "...", "run_batch": "20261012_153042", "run_state": "waiting", "node_count": 6, "msg": "已提交运行" }
 * </pre>
 *
 * <p>执行时次 {@code run_batch}：手工运行取触发时刻（{@code yyyyMMdd_HHmmss}，天然唯一，同一天可多次运行）；
 * 定时运行由调度器按 <b>cron 命中秒</b>生成同形态时次（{@code yyyyMMdd_HHmmss}）后传入，
 * 同一时次只允许一个实例（唯一键 {@code uk_dev_flow_run(flow_id, run_batch)}）。
 * 秒级调度上线后 {@code cycle} 不再参与时次计算（见 {@code docs/离线开发-秒级调度设计.md}）。
 *
 * <p>提交前的四道校验：流程存在且为 flow、节点数 ≥ 1、每个节点脚本非空、流程没有等待/运行中的实例
 * （B3：定时撞手工时不重复起实例）。其中「流程正在运行」对<b>定时触发</b>不报错，返回 {@code skipped}——
 * 秒级调度下上一时次没跑完是常态，报错会刷屏且监控上看不出真实原因。落库为流程实例 + 按节点顺序的全部节点实例（均 {@code waiting}），
 * 随后交给 {@link DevFlowExecutor} 异步执行，本接口立即返回 {@code run_id}，前端按 2s 轮询运行结果。
 *
 * <p><b>不加 {@code @Transactional}</b>：本构件把执行交给异步线程，如果落库处在一个未提交的事务里，
 * 异步线程可能读不到刚建的实例（表现为「运行实例不存在」）。与既有 {@code ExcelImportSubmitComponent}
 * 的做法一致：每条落库各自提交，提交完成后再交异步执行。
 */
@Service("DevFlowRunComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevFlowRunComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowRunComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Autowired
    private DevFlowExecutor flowExecutor;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevFlowRunComponent", memo = "离线开发：运行作业流程（建实例 + 异步执行）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "flow_id", comment = "作业流程ID"),
        @ParamItem(type = "java.lang.String", name = "biz_date", comment = "业务日期 yyyyMMdd（脚本 ${bizdate} 用），选填"),
        @ParamItem(type = "java.lang.String", name = "trigger_type", comment = "触发方式：manual 手工（默认）/ schedule 定时"),
        @ParamItem(type = "java.lang.String", name = "run_batch", comment = "执行时次，选填（定时调度器传入，手工运行自动生成）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "运行结果：run_id / run_batch / run_state / node_count / msg")
    })
    public Object run(Map param) {
        String flowId = DevValues.str(param.get("flow_id"));
        Map<String, Object> flow = catalogSupport.requireCatalogOfKind(flowId, DevNodeConstants.KIND_FLOW);
        String flowName = DevValues.str(flow.get("node_name"));

        String triggerType = DevValues.firstNonEmpty(DevValues.str(param.get("trigger_type")),
                DevNodeConstants.TRIGGER_MANUAL);
        if (!DevNodeConstants.TRIGGER_MANUAL.equals(triggerType)
                && !DevNodeConstants.TRIGGER_SCHEDULE.equals(triggerType)) {
            throw new RuntimeException("触发方式不合法：" + triggerType + "，仅支持 manual / schedule");
        }
        boolean manual = DevNodeConstants.TRIGGER_MANUAL.equals(triggerType);

        // 1. 节点与脚本校验：没有节点或脚本为空都不允许起实例（否则运行结果面板只会看到一片失败）
        List<Map<String, Object>> nodes = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_FLOW_NODES_WITH_TASK, "flow_id", flowId);
        if (nodes.isEmpty()) {
            throw new RuntimeException("流程[" + flowName + "]下没有节点，无法运行");
        }
        List<String> emptyScriptNodes = new ArrayList<>();
        for (Map<String, Object> node : nodes) {
            if (DevValues.str(node.get("code_content")).isEmpty()) {
                emptyScriptNodes.add(DevValues.str(node.get("node_name")));
            }
        }
        if (!emptyScriptNodes.isEmpty()) {
            // 正式运行读的是库里已保存的脚本：编辑器里刚写完但没点「提交」的内容不算数，提示里直接给出补救路径
            throw new RuntimeException("以下节点未填写脚本，无法运行：" + String.join("、", emptyScriptNodes)
                    + "；请在画布上右键该节点「编辑脚本」保存脚本后再运行");
        }

        // 2. 并发校验：流程正在跑就不再起新实例（B3）
        List<Map<String, Object>> runningInstances = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_RUNNING_FLOW_RUN_BY_FLOW, "flow_id", flowId);
        if (!runningInstances.isEmpty()) {
            Map<String, Object> running = runningInstances.get(0);
            if (!manual) {
                // 定时触发撞上上一时次还在跑：跳过，不算失败（秒级调度下这是常态）
                Map<String, Object> skipped = new LinkedHashMap<>();
                skipped.put("run_id", running.get("run_id"));
                skipped.put("flow_id", flowId);
                skipped.put("run_batch", running.get("run_batch"));
                skipped.put("run_state", running.get("run_state"));
                skipped.put("skipped", true);
                skipped.put("reason", "上一时次仍在运行");
                skipped.put("msg", "上一时次仍在运行，本次定时触发跳过");
                logger.info("流程[{}]上一时次[{}]仍在运行，跳过本次定时触发", flowName, running.get("run_batch"));
                return skipped;
            }
            throw new RuntimeException("流程正在运行（时次 " + running.get("run_batch")
                    + "），请等待执行结束或终止后再运行");
        }

        // 3. 时次与业务日期
        String runBatch = DevValues.str(param.get("run_batch"));
        if (runBatch.isEmpty()) {
            runBatch = DevValues.runBatch(LocalDateTime.now(), manual);
        }
        String bizDate = DevValues.str(param.get("biz_date"));
        if (bizDate.isEmpty()) {
            bizDate = DevValues.bizDateOf(runBatch);
        } else {
            bizDate = bizDate.replace("-", "").replace("/", "");
        }

        // 4. 同时次重复提交预检（唯一键是最后防线）
        List<Map<String, Object>> existing = dataPort.select(DevNodeConstants.ID_SELECT_FLOW_RUN_BY_BATCH,
                row("flow_id", flowId, "run_batch", runBatch));
        if (!existing.isEmpty()) {
            Map<String, Object> duplicate = existing.get(0);
            if (!manual) {
                // 定时触发同一时次已有实例：跳过，不算异常（设计 §5.5 第 5 步）
                Map<String, Object> skipped = new LinkedHashMap<>();
                skipped.put("run_id", duplicate.get("run_id"));
                skipped.put("run_batch", runBatch);
                skipped.put("run_state", duplicate.get("run_state"));
                skipped.put("skipped", true);
                skipped.put("msg", "该时次已存在运行实例，本次定时触发跳过");
                logger.info("流程[{}]时次[{}]已存在实例，跳过本次定时触发", flowName, runBatch);
                return skipped;
            }
            throw new RuntimeException("该时次已存在运行实例（时次 " + runBatch + "），请稍后重试");
        }

        // 5. 建流程实例 + 节点实例
        String runId = DevValues.newId();
        try {
            dataPort.save(DevNodeConstants.ID_INSERT_FLOW_RUN, row(
                    "run_id", runId,
                    "flow_id", flowId,
                    "project_id", DevValues.str(flow.get("project_id")),
                    "run_batch", runBatch,
                    "biz_date", bizDate,
                    "trigger_type", triggerType));
        } catch (RuntimeException e) {
            if (isDuplicateKey(e)) {
                throw new RuntimeException("该时次已存在运行实例（时次 " + runBatch + "），请刷新后重试");
            }
            throw e;
        }

        List<Map<String, Object>> nodeRuns = new ArrayList<>();
        for (Map<String, Object> node : nodes) {
            Map<String, Object> nodeRun = new LinkedHashMap<>();
            nodeRun.put("node_run_id", DevValues.newId());
            nodeRun.put("run_id", runId);
            nodeRun.put("flow_id", flowId);
            nodeRun.put("node_id", DevValues.str(node.get("catalog_id")));
            nodeRun.put("node_name", DevValues.str(node.get("node_name")));
            nodeRun.put("node_type", DevValues.str(node.get("node_type")));
            nodeRuns.add(nodeRun);
        }
        dataPort.saveList(DevNodeConstants.ID_INSERT_NODE_RUN, nodeRuns);

        // 6. 异步执行（本接口立即返回，前端轮询 #14）
        flowExecutor.executeAsync(runId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("run_id", runId);
        result.put("flow_id", flowId);
        result.put("run_batch", runBatch);
        result.put("biz_date", bizDate);
        result.put("trigger_type", triggerType);
        result.put("run_state", DevNodeConstants.RUN_WAITING);
        result.put("node_count", nodeRuns.size());
        result.put("msg", "已提交运行，可在右侧运行结果面板查看逐节点状态");
        logger.info("提交流程运行：flow_id={}（{}），run_id={}，时次={}，触发方式={}，节点数={}",
                flowId, flowName, runId, runBatch, triggerType, nodeRuns.size());
        return result;
    }

    /** 唯一键冲突识别：平台可能把 SQLIntegrityConstraintViolation 包成多层 RuntimeException */
    private boolean isDuplicateKey(Throwable e) {
        Throwable current = e;
        while (current != null) {
            String name = current.getClass().getSimpleName();
            String message = current.getMessage() == null ? "" : current.getMessage();
            if (name.contains("DuplicateKey") || message.contains("Duplicate")
                    || message.contains("唯一") || message.toLowerCase().contains("unique")) {
                return true;
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return false;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
