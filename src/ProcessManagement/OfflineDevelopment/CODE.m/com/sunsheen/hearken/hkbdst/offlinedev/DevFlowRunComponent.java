package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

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
 * 定时运行按流程调度节点的 {@code cycle} 取<b>严格时次</b>（minute→{@code yyyyMMdd_HHmm}、
 * hour→{@code yyyyMMdd_HH00}、day/week/month→{@code yyyyMMdd_0000}），同一时次只允许一个实例
 * （唯一键 {@code uk_dev_flow_run(flow_id, run_batch)}）。定时调度器会直接把算好的 {@code run_batch} 传进来。
 *
 * <p>提交前的四道校验：流程存在且为 flow、节点数 ≥ 1、每个节点脚本非空、流程没有等待/运行中的实例
 * （B3：定时撞手工时不重复起实例）。落库为流程实例 + 按节点顺序的全部节点实例（均 {@code waiting}），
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

    @Autowired
    private Environment environment;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @Value("${prod.url:}")
    private String prodUrl;

    private final RestTemplate restTemplate = createRestTemplate();

    /** 是否运行在 dev 环境：定时调度仅在 dev 环境运行，prod 环境不允许。 */
    private boolean isDev() {
        if (environment != null && environment.acceptsProfiles(Profiles.of("dev"))) {
            return true;
        }
        if (activeProfile != null) {
            for (String p : activeProfile.split("[,;\\s]+")) {
                if ("dev".equalsIgnoreCase(p.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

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
        String triggerType = DevValues.firstNonEmpty(DevValues.str(param.get("trigger_type")),
                DevNodeConstants.TRIGGER_MANUAL);

        // 定时调度仅在 dev 环境运行，prod 不允许
        if (DevNodeConstants.TRIGGER_SCHEDULE.equals(triggerType) && !isDev()) {
            logger.info("当前环境[{}]非 dev 环境，跳过定时流程运行：flow_id={}", activeProfile, flowId);
            Map<String, Object> skipped = new LinkedHashMap<>();
            skipped.put("skipped", true);
            skipped.put("msg", "非 dev 环境不运行定时调度流程");
            return skipped;
        }

        // 手动执行：所有环境统一转发到 prod.url 上的执行器；带转发标记说明已到达执行服务器，直接在本机执行
        if (DevNodeConstants.TRIGGER_MANUAL.equals(triggerType)
                && !DevNodeConstants.FORWARDED_YES.equals(DevValues.str(param.get(DevNodeConstants.PARAM_FORWARDED)))) {
            if (prodUrl != null && !prodUrl.trim().isEmpty()) {
                logger.info("当前环境[{}]，手动运行流程[{}]转发至执行服务器：{}", activeProfile, flowId, prodUrl);
                Map<String, Object> body = new LinkedHashMap<>();
                for (Object key : param.keySet()) {
                    body.put(String.valueOf(key), param.get(key));
                }
                body.put(DevNodeConstants.PARAM_FORWARDED, DevNodeConstants.FORWARDED_YES);
                return forwardToProd(body);
            }
            // 执行服务器本身未配置 prod.url 时兜底本机执行
            logger.warn("当前环境[{}]未配置 prod.url，手动运行流程[{}]在本机执行", activeProfile, flowId);
        }

        Map<String, Object> flow = catalogSupport.requireCatalogOfKind(flowId, DevNodeConstants.KIND_FLOW);
        String flowName = DevValues.str(flow.get("node_name"));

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
            throw new RuntimeException("流程正在运行（时次 " + runningInstances.get(0).get("run_batch")
                    + "），请等待执行结束或终止后再运行");
        }

        // 3. 时次与业务日期
        String runBatch = DevValues.str(param.get("run_batch"));
        if (runBatch.isEmpty()) {
            runBatch = DevValues.runBatch(LocalDateTime.now(), scheduleCycle(flowId), manual);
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
        logger.info("提交流程运行：当前环境[{}]，flow_id={}（{}），run_id={}，时次={}，触发方式={}，节点数={}",
                activeProfile, flowId, flowName, runId, runBatch, triggerType, nodeRuns.size());
        return result;
    }

    /** 流程调度节点的调度周期（定时运行算严格时次用；没配调度时按分钟粒度） */
    private String scheduleCycle(String flowId) {
        List<Map<String, Object>> cronNodes = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_FLOW_CRON_NODES, "flow_id", flowId);
        return cronNodes.isEmpty() ? DevNodeConstants.CYCLE_MINUTE : DevValues.str(cronNodes.get(0).get("cycle"));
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

    /** 代理转发至开发环境（prod）接口触发执行器 */
    private Map<String, Object> forwardToProd(Map param) {
        String base = prodUrl.trim();
        if (!base.endsWith("/")) {
            base += "/";
        }
        if (!base.contains("/sunsheen_system/service") && !base.contains("/service")) {
            base += "sunsheen_system/service/";
        }
        String targetUrl = base + "json/DevFlowRun.json";
        try {
            Map<?, ?> response = restTemplate.postForObject(targetUrl, param, Map.class);
            if (response == null) {
                throw new RuntimeException("开发环境流程执行器无响应：targetUrl=" + targetUrl);
            }
            Object code = response.get("code");
            boolean ok = false;
            if (code instanceof Number number) {
                int val = number.intValue();
                ok = (val == 1 || val == 200);
            }
            if (!ok) {
                throw new RuntimeException("开发环境执行流程失败：" + response.get("msg"));
            }
            Object data = response.get("data");
            if (data instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> dataMap = (Map<String, Object>) data;
                return dataMap;
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("data", data);
            res.put("msg", DevValues.str(response.get("msg")));
            return res;
        } catch (Exception e) {
            logger.error("代理触发开发环境流程执行器失败：targetUrl={}", targetUrl, e);
            throw new RuntimeException("代理触发开发环境流程执行器失败：" + e.getMessage(), e);
        }
    }

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8000);
        factory.setReadTimeout(15000);
        return new RestTemplate(factory);
    }
}
