package com.sunsheen.hearken.hkbdst.offlinedev;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.execute.CatalogNode;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeContext;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeExecutorFactory;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeOutput;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeOutputStore;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeResult;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevOutputResolver;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevStagingTables;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevTargetResolver;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevTask;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 试跑单个节点（设计 §2.2 运行族的补充入口）。
 *
 * <pre>
 * POST /data/DevNodeRun.json
 * { "node_id": "...", "script_source": "draft", "code_content": "...", "biz_date": "20261013" }
 * → { "node_id": "...", "node_name": "...", "node_type": "sparksql", "success": true,
 *     "run_state": "success", "read_rows": 3, "write_rows": 0, "duration_sec": 1,
 *     "script_source": "draft", "log_text": "[INFO] ...", "error_code": null, "error_msg": null }
 * </pre>
 *
 * <p><b>脚本来源</b>：{@code script_source='draft'} 时用请求里的 {@code code_content}（编辑器当前内容）
 * 执行——<b>不落库、优先于库里脚本</b>，页面上「改了脚本直接点运行」因此能跑出改后的效果；
 * 省略该参数时用库里已保存的 {@code bdst_dev_task.code_content}（接口联调只传 {@code node_id} 的旧口径）。
 * 响应里的 {@code script_source} 回显本次实际用的是哪一种，前端据此提示用户「跑的是草稿还是已保存版」。
 *
 * <p><b>为什么需要它</b>：正式运行（{@link DevFlowRunComponent}）的执行单元是<b>作业流程</b>——
 * 先建 {@code bdst_dev_flow_run} + {@code bdst_dev_node_run}，再由 {@code DevFlowExecutor} 按 DAG 拓扑执行。
 * 所以「挂在目录下、尚未纳入任何流程」的节点定义没法跑。本构件给这类节点一个<b>试跑</b>入口：
 * 不建流程实例、不写 {@code bdst_dev_flow_run} / {@code bdst_dev_node_run}，直接按 {@code node_type}
 * 取执行器执行一次，把日志与结果原样返回，让用户在纳入流程前先验证脚本。
 *
 * <p><b>与正式运行的区别（有意为之）</b>：
 * <ul>
 *   <li>只跑<b>一次</b>，不按节点的 {@code retry_times} / {@code retry_interval} 重试——试跑要的是即时反馈；</li>
 *   <li>不写运行实例，因此<b>不出现在监控页 / 运行统计</b>里，也不受「流程正在运行」校验影响；</li>
 *   <li>不校验 {@code release_state}——试跑就是给未发布节点用的；</li>
 *   <li>同步返回（不异步 + 轮询）：脚本本身受节点超时 {@code timeout_value/unit} 约束，
 *       没配超时时由目标库自身的语句超时兜底。</li>
 * </ul>
 *
 * <p>并发防重：同一个节点同时只允许一次试跑（进程内 {@link #RUNNING_NODES}，重启即失忆），
 * 用来挡住连点；跨实例不防（单实例部署，与 Q6 一致）。
 */
@Service("DevNodeRunComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevNodeRunComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevNodeRunComponent.class);

    /** 试跑中的节点：同一个节点同时只允许一次试跑（进程内，重启即失忆） */
    private static final Set<String> RUNNING_NODES = ConcurrentHashMap.newKeySet();

    /** script_source 取值：用请求里的编辑器内容（草稿，不落库） */
    private static final String SOURCE_DRAFT = "draft";

    /** script_source 取值：用库里已保存的脚本 */
    private static final String SOURCE_SAVED = "saved";

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Autowired
    private DevNodeExecutorFactory executorFactory;

    @Autowired
    private DevOutputResolver outputResolver;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Autowired
    private DevTargetResolver targetResolver;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevNodeRunComponent", memo = "离线开发：试跑单个节点（不建运行实例）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "node_id", comment = "节点ID（bdst_dev_catalog.catalog_id）"),
        @ParamItem(type = "java.lang.String", name = "script_source", comment = "脚本来源：draft＝用下面的 code_content；省略＝用库里已保存的脚本"),
        @ParamItem(type = "java.lang.String", name = "code_content", comment = "编辑器当前脚本（script_source='draft' 时必传，不落库）"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "本次试跑的执行库（SQL 节点，随草稿生效、不落库），选填"),
        @ParamItem(type = "java.lang.String", name = "biz_date", comment = "业务日期 yyyyMMdd（脚本 ${bizdate} 用），选填"),
        @ParamItem(type = "java.lang.Boolean", name = "use_last_output", comment = "是否使用上次成功运行的上游输出（脚本含 ${up...} 时必须为 true）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result",
                comment = "试跑结果：success / run_state / error_code / error_msg / read_rows / write_rows / log_text / script_source")
    })
    public Object run(Map param) {
        String nodeId = DevValues.str(param.get("node_id"));
        // 1. 必须是「离线开发节点」定义（folder / flow 不能试跑）
        Map<String, Object> node = catalogSupport.requireCatalogOfKind(nodeId, DevNodeConstants.KIND_NODE);
        String nodeName = DevValues.str(node.get("node_name"));

        // 2. 节点可执行配置（脚本 / 超时 / 目标库 / 节点类型）
        Map<String, Object> taskRow = dataPort.selectById(
                DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID, "catalog_id", nodeId);
        if (taskRow.isEmpty()) {
            throw new RuntimeException("节点[" + nodeName + "]缺少任务配置，无法试跑");
        }
        DevTask task = DevTask.of(taskRow);

        // 3. 脚本来源：draft 用请求里的编辑器内容（不落库、优先于库里脚本），否则用库里已保存的脚本。
        //    draft 下 code_content 为空是「用户把编辑器清空了」，不是「没传」，所以不能回落库里脚本。
        boolean draft = SOURCE_DRAFT.equalsIgnoreCase(DevValues.str(param.get("script_source")));
        String scriptSource = draft ? SOURCE_DRAFT : SOURCE_SAVED;
        if (draft) {
            task = task.withCodeContent(DevValues.str(param.get("code_content")));
            // 执行库也可随草稿送：编辑器里刚选的库对本次试跑直接生效（不落库）
            if (DevValues.has(param, "target_connect_id")) {
                task = task.withTargetConnectId(DevValues.str(param.get("target_connect_id")));
            }
        }
        if (task.getCodeContent().trim().isEmpty()) {
            throw new RuntimeException(draft
                    ? "节点[" + nodeName + "]的编辑器内容为空，无法试跑"
                    : "节点[" + nodeName + "]未填写脚本，无法试跑"
                            + "（试跑执行的是已保存的脚本，请先在脚本编辑器点「提交」保存）");
        }

        // 4. 同一节点同时只允许一次试跑
        if (!RUNNING_NODES.add(nodeId)) {
            throw new RuntimeException("节点[" + nodeName + "]正在试跑，请等待本次试跑结束");
        }
        try {
            // 二期：脚本含 ${up...} 时，要么明确拒绝，要么用「上次成功运行」的上游输出试跑
            Map<String, String> trialUpstreamMap = null;
            if (DevReferenceParser.containsUpReference(task.getCodeContent())) {
                String raw = DevValues.str(param.get("use_last_output"));
                boolean useLast = "true".equalsIgnoreCase(raw) || "1".equals(raw);
                if (!useLast) {
                    return trialNeedsFlow(nodeId, nodeName, task, scriptSource,
                            "该脚本依赖上游数据，请在流程内运行；或勾选「带上次运行数据」用最近一次成功输出试跑");
                }
                trialUpstreamMap = resolveTrialUpstreamMap(nodeId, task.getCodeContent());
                if (trialUpstreamMap == null) {
                    return trialNeedsFlow(nodeId, nodeName, task, scriptSource,
                            "找不到可用的上次运行数据（引用到的上游节点还没有成功运行过的输出），请先在流程内运行一次");
                }
            }
            return execute(nodeId, nodeName, task, scriptSource, DevValues.str(param.get("biz_date")),
                    trialUpstreamMap);
        } finally {
            RUNNING_NODES.remove(nodeId);
        }
    }

    /** 组装上下文并执行一次（异常兜底成失败结果，保证日志不丢） */
    private Map<String, Object> trialNeedsFlow(String nodeId, String nodeName, DevTask task, String scriptSource,
                                               String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("node_id", nodeId);
        resp.put("node_name", nodeName);
        resp.put("node_type", task.getNodeType());
        resp.put("success", false);
        resp.put("run_state", DevNodeConstants.RUN_FAILED);
        resp.put("error_code", DevNodeConstants.ERR_TRIAL_NEEDS_FLOW);
        resp.put("error_msg", message);
        resp.put("log_text", "[ERROR] " + message + "（error_code=" + DevNodeConstants.ERR_TRIAL_NEEDS_FLOW + "）\n");
        resp.put("script_source", scriptSource);
        return resp;
    }

    /**
     * 为「带上次运行数据试跑」找到别名→节点ID 映射：
     * 节点可能被多个流程引用，逐流程找「所有引用都能命中最近一次成功输出」的那一个。
     */
    private Map<String, String> resolveTrialUpstreamMap(String nodeId, String script) {
        List<DevReferenceParser.ParsedReference> refs = DevReferenceParser.extractReferences(script);
        if (refs.isEmpty()) {
            return new LinkedHashMap<>();
        }
        List<Map<String, Object>> usages = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_NODE_USAGE, "catalog_id", nodeId);
        for (Map<String, Object> usage : usages) {
            String flowId = DevValues.str(usage.get("flow_id"));
            if (flowId.isEmpty()) {
                continue;
            }
            Map<String, String> aliasMap = new LinkedHashMap<>();
            for (Map<String, Object> row : dataPort.selectListById(
                    DevNodeConstants.ID_SELECT_FLOW_NODES_WITH_TASK, "flow_id", flowId)) {
                String catalogId = DevValues.str(row.get("catalog_id"));
                if (catalogId.isEmpty()) {
                    continue;
                }
                aliasMap.put(catalogId, catalogId);
                String alias = DevValues.str(row.get("node_alias"));
                if (!alias.isEmpty()) {
                    aliasMap.put(alias, catalogId);
                }
            }
            boolean allFound = true;
            for (DevReferenceParser.ParsedReference ref : refs) {
                String upId = aliasMap.get(ref.getAliasOrId());
                if (upId == null || outputStore.findLatest(upId, ref.getOutputName()) == null) {
                    allFound = false;
                    break;
                }
            }
            if (allFound) {
                return aliasMap;
            }
        }
        return null;
    }

    private Map<String, Object> execute(String nodeId, String nodeName, DevTask task, String scriptSource,
                                        String bizDateParam, Map<String, String> trialUpstreamMap) {
        String runBatch = DevValues.runBatch(LocalDateTime.now(), DevNodeConstants.CYCLE_MINUTE, true);
        String bizDate = bizDateParam.isEmpty()
                ? DevValues.bizDateOf(runBatch)
                : bizDateParam.replace("-", "").replace("/", "");

        CatalogNode catalogNode = new CatalogNode(nodeId, nodeName, null, null, null);
        // flowRunId / flowId / nodeRunId 为空：试跑不归属任何流程实例
        DevNodeContext ctx = new DevNodeContext(catalogNode, task, null, null, bizDate, runBatch, null);
        ctx.setOutputResolver(outputResolver);
        if (trialUpstreamMap != null) {
            ctx.setUpstreamCatalogMap(trialUpstreamMap);
            ctx.setTrialUsingLastOutput(true);
            ctx.info("带上次运行数据试跑：按最近一次成功输出解析 ${up...} 引用");
            if (task.getOutputProvider() != null && !DevNodeConstants.OUTPUT_PROVIDER_NONE
                    .equalsIgnoreCase(task.getOutputProvider())) {
                ctx.info("试跑不发布输出；若生成了临时 staging 表，试跑结束后会立即删除");
            }
        }
        ctx.info("试跑开始：节点[" + nodeName + "]，类型[" + task.getNodeType() + "]，业务日期 " + bizDate
                + (task.timeoutSeconds() > 0 ? "，单语句超时 " + task.timeoutSeconds() + " 秒" : ""));
        ctx.info(SOURCE_DRAFT.equals(scriptSource)
                ? "脚本来源：编辑器当前内容（未落库；本次结果不代表已保存脚本的执行结果）"
                : "脚本来源：已保存的脚本（bdst_dev_task.code_content）");
        ctx.info("试跑为单次执行：不写运行实例、不重试、不计入监控");
        if (!DevNodeConstants.OUTPUT_PROVIDER_NONE.equalsIgnoreCase(task.getOutputProvider())) {
            ctx.info("试跑不发布输出");
        }

        DevNodeResult result;
        try {
            result = executorFactory.of(task.getNodeType()).execute(ctx);
        } catch (Throwable t) {
            // 执行器内部原则上已兜异常；这里再兜一层，避免试跑把 500 抛给前端而看不到日志
            logger.error("试跑节点异常：node_id={}（{}）", nodeId, nodeName, t);
            String message = rootMessage(t);
            ctx.error("试跑异常：" + message);
            result = DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }
        // 试跑不发布输出：把引擎为本次试跑分配的 staging 表清掉，避免脏表落在目标库
        cleanupTrialTables(ctx, task);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("node_id", nodeId);
        out.put("node_name", nodeName);
        out.put("node_type", task.getNodeType());
        out.put("success", result.isSuccess());
        out.put("run_state", result.isSuccess() ? DevNodeConstants.RUN_SUCCESS : DevNodeConstants.RUN_FAILED);
        out.put("error_code", result.getErrorCode());
        out.put("error_msg", result.getErrorMsg());
        out.put("read_rows", result.getReadRows());
        out.put("write_rows", result.getWriteRows());
        out.put("fail_rows", result.getFailRows());
        out.put("duration_sec", ctx.durationSeconds());
        out.put("biz_date", bizDate);
        out.put("log_text", DevValues.cutLog(ctx.logText()));
        out.put("result_json", result.getResultJson());
        if (result.getResultJson() != null && !result.getResultJson().isEmpty()) {
            try {
                cn.hutool.json.JSONObject obj = cn.hutool.json.JSONUtil.parseObj(result.getResultJson());
                if (obj.containsKey("data")) {
                    out.put("result_data", obj.get("data"));
                }
            } catch (Exception ignored) {}
        }
        out.put("script_source", scriptSource);
        out.put("msg", result.isSuccess() ? "试跑成功" : "试跑失败");
        logger.info("试跑节点：node_id={}（{}），类型={}，脚本来源={}，结果={}，耗时={}s",
                nodeId, nodeName, task.getNodeType(), scriptSource, out.get("run_state"), out.get("duration_sec"));
        return out;
    }

    /** 试跑结束后删除临时 staging 表（只删 bdst_stg_ 前缀、本次上下文分配过的） */
    private void cleanupTrialTables(DevNodeContext ctx, DevTask task) {
        Set<String> tables = new LinkedHashSet<>(ctx.getOutputTables().values());
        for (DevNodeOutput output : ctx.getDeclaredOutputs()) {
            if (output != null && output.getTableName() != null) {
                tables.add(output.getTableName());
            }
        }
        if (tables.isEmpty()) {
            return;
        }
        try {
            DevTargetResolver.Target target = targetResolver.resolve(task.getTargetConnectId());
            try (Connection conn = target.getDataSource().getConnection()) {
                for (String table : tables) {
                    if (table != null && table.toLowerCase().contains("bdst_stg_")) {
                        DevStagingTables.dropStagingTable(conn, table);
                    }
                }
            }
            ctx.info("试跑结束：已清理本次分配的临时表 " + tables.size() + " 张");
        } catch (Exception e) {
            logger.warn("试跑清理临时表失败：{}", e.getMessage());
        }
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }
}
