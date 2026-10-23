package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevFlowDag;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 保存节点脚本与任务属性（设计 §2.2 #10 / #11 / #12）。
 *
 * <pre>
 * POST /data/DevTaskSave.json
 * {
 *   "catalog_id": "...", "node_name": "清洗订单明细", "code_content": "-- ...",
 *   "cycle": "day", "cron": "0 0 2 * * ?",
 *   "retry_times": 3, "retry_interval": 5,
 *   "timeout_value": 30, "timeout_unit": "minute",
 *   "resource_group": "default_resource_group",
 *   "target_connect_id": "default",
 *   "up_task_ids": ["...", "..."]        // 或 up_node_names: ["ods_user_sync"]（按共同流程节点名解析）
 * }
 * → { "task_id": "...", "cron_valid": true, "msg": "已保存" }
 * </pre>
 *
 * <p><b>脚本内容按节点类型分流（{@code node_type}）</b>：
 * <ul>
 *   <li>{@code sync} / {@code unstructured}：内容是「源库 → 目标库 + 字段映射」的 JSON 规格，
 *       由 {@link DevSyncSpec} 校验并归一化后落库，同时把目标库回写为节点级 {@code target_connect_id}；</li>
 *   <li>{@code hiveddl}：<b>只允许写 SQL 语句</b>（{@link DevSqlScripts#requireSqlOnly}），
 *       并且<b>必须先选执行库</b>——库里没有 {@code target_connect_id}、本次也没传就拒绝保存；</li>
 *   <li>其余类型（hive / sparksql / pyspark / python / shell）：原样落库，不做内容校验。</li>
 * </ul>
 *
 * <p><b>字段级更新语义</b>：传了哪个字段就更新哪个字段（{@code code_content} 走脚本映射，
 * 调度字段走调度映射并<b>合并未传字段的现值</b>），脚本编辑器只传 {@code catalog_id + code_content} 时
 * 不会碰调度配置。{@code cron} 传空串表示<b>清空调度</b>，永远允许。
 *
 * <p><b>{@code node_name}（改名）</b>：目录树与流程画布是同一份数据（画布节点就是
 * {@code bdst_dev_catalog} 行），所以「任务属性」弹窗里改名就是改那一个节点名，所有引用该节点的流程画布
 * 上的节点名称随之同步；重名校验口径见 {@link DevCatalogSupport#checkNodeName}（同上级目录 + 每个引用流程内都不允许重名）。
 *
 * <p><b>「一流程一个调度入口」（Q5 方案 B）</b>：{@code cron} 非空时校验该节点被引用的<b>所有流程</b>，
 * 对每个引用流程检查是否已有其它已配 cron 的节点或已配流程级调度，命中即报错并中止保存。
 * 为避免「先查后写」并发漏网，对所引用的流程按 ID 升序依次加进程内锁串行化保存（防死锁）。
 *
 * <p>依赖校验：上游不能是自身、且必须与当前节点存在共同引用的作业流程；把「各流程现有依赖 + 本次新依赖」分别做拓扑排序，
 * 任一流程有环直接拒绝（复用 {@link DevFlowDag}，与保存 DAG、执行装图同一套判断）。
 */
@Service("DevTaskSaveComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevTaskSaveComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevTaskSaveComponent.class);

    /** 一个流程只允许一个节点配 cron：同流程保存串行化，避免「先查后写」并发漏网 */
    private static final Map<String, Object> FLOW_LOCKS = new ConcurrentHashMap<>();

    private static final List<String> TIMEOUT_UNITS = List.of("minute", "hour");

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevTaskSaveComponent", memo = "离线开发：保存节点脚本 / 调度配置 / 上游依赖", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "catalog_id", comment = "节点ID（bdst_dev_task.catalog_id）"),
        @ParamItem(type = "java.lang.String", name = "node_name", comment = "节点名称（改名，选填；改后目录树与流程画布上的节点名同步）"),
        @ParamItem(type = "java.lang.String", name = "code_content", comment = "脚本内容：sync 节点传同步规格 JSON（源库/目标库/字段映射），hiveddl 只允许写 SQL 语句"),
        @ParamItem(type = "java.lang.String", name = "cycle", comment = "调度周期：minute/hour/day/week/month"),
        @ParamItem(type = "java.lang.String", name = "cron", comment = "Cron 表达式，传空串表示清空调度"),
        @ParamItem(type = "java.lang.Integer", name = "retry_times", comment = "失败重试次数，0-10"),
        @ParamItem(type = "java.lang.Integer", name = "retry_interval", comment = "失败重试间隔（分钟）"),
        @ParamItem(type = "java.lang.Integer", name = "timeout_value", comment = "超时时间值，需大于 0"),
        @ParamItem(type = "java.lang.String", name = "timeout_unit", comment = "超时单位：minute / hour"),
        @ParamItem(type = "java.lang.String", name = "resource_group", comment = "资源组"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "执行目标库连接ID（hiveddl 保存脚本时必传；留空用系统主库）"),
        @ParamItem(type = "java.lang.String", name = "owner_id", comment = "责任人（用户 account），选填"),
        @ParamItem(type = "java.lang.String", name = "memo", comment = "节点描述，选填"),
        @ParamItem(type = "java.lang.String", name = "output_mode", comment = "交付形态：auto/inline/table"),
        @ParamItem(type = "java.lang.String", name = "output_provider", comment = "数据来源：engine/script/external/none"),
        @ParamItem(type = "java.lang.Integer", name = "output_statement", comment = "取第几条语句的结果集：0=最后一条"),
        @ParamItem(type = "java.lang.String", name = "output_table", comment = "external输出的业务表名"),
        @ParamItem(type = "java.lang.String", name = "output_empty_policy", comment = "空结果策略：empty/fail"),
        @ParamItem(type = "java.util.List", name = "up_task_ids", comment = "上游依赖节点ID列表（传空数组表示清空依赖）"),
        @ParamItem(type = "java.util.List", name = "up_node_names", comment = "上游依赖节点名称列表（同流程内按名解析，与 up_task_ids 二选一）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果：task_id / cron_valid / msg")
    })
    @Transactional
    public Object run(Map param) {
        String catalogId = DevValues.str(param.get("catalog_id"));
        if (catalogId.isEmpty()) {
            throw new RuntimeException("参数 catalog_id 必传");
        }
        Map<String, Object> task = dataPort.selectById(DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID, "catalog_id", catalogId);
        if (task.isEmpty()) {
            throw new RuntimeException("节点配置不存在：" + catalogId + "（目录节点没有脚本与调度配置，无法保存）");
        }
        String taskId = DevValues.str(task.get("task_id"));
        Set<String> flowIds = referencingFlowIds(catalogId, task, param);
        String nodeName = DevValues.str(task.get("node_name"));
        String nodeType = DevValues.str(task.get("node_type"));

        // 1. 脚本（#11 只传 catalog_id + code_content）：按节点类型做落库前的校验与归一化
        if (DevValues.has(param, "code_content")) {
            String content = DevValues.str(param.get("code_content"));
            // 执行库：SQL 节点在脚本编辑器里选库，随脚本一起提交（与调度字段走同一条参数）
            String scriptConnectId = DevValues.trimToNull(DevValues.str(param.get("target_connect_id")));
            if (DevNodeConstants.SYNC_NODE_TYPES.contains(nodeType)) {
                // 数据同步节点不写脚本：内容是「源库 → 目标库 + 字段映射」的 JSON 规格，
                // 校验后按归一化结果落库；节点级执行库取规格里的目标库，审核快照 / 监控页口径保持一致
                DevSyncSpec spec = DevSyncSpec.parse(content);
                content = spec.toJson();
                scriptConnectId = spec.getTargetConnectId();
            } else if (DevNodeConstants.HIVEDDL.equals(nodeType)) {
                // HiveDDL 节点：只允许写 SQL 语句，并且必须先选执行库（没库不知道往哪儿建表）
                if (scriptConnectId == null) {
                    scriptConnectId = DevValues.trimToNull(DevValues.str(task.get("target_connect_id")));
                }
                if (scriptConnectId == null) {
                    throw new RuntimeException("HiveDDL 节点必须先选择执行库（target_connect_id）再保存脚本");
                }
                if (!content.trim().isEmpty()) {
                    DevSqlScripts.requireSqlOnly(content, "HiveDDL 节点只允许写 SQL 语句");
                }
            }
            if (!content.trim().isEmpty()) {
                List<com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.ParsedReference> refs =
                        com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.extractReferences(content);
                for (com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.ParsedReference ref : refs) {
                    if (catalogId.equals(ref.getAliasOrId())) {
                        throw new RuntimeException("节点不能引用自己的输出：" + ref.getRaw());
                    }
                }
            }
            dataPort.save(DevNodeConstants.ID_UPDATE_TASK_SCRIPT, row("catalog_id", catalogId,
                    "code_content", content));
            if (scriptConnectId != null && !scriptConnectId.equals(DevValues.str(task.get("target_connect_id")))) {
                dataPort.save(DevNodeConstants.ID_UPDATE_TASK_TARGET_CONNECT, row("catalog_id", catalogId,
                        "target_connect_id", scriptConnectId));
            }
        }

        // 2. 节点名称（改名，选填，传了才更新）：目录树与画布共用同一行，改名即两边同步；
        //    重名校验要同时看上级目录（同级重名）与所引用的作业流程（画布上不能出现同名节点）
        if (DevValues.has(param, "node_name")) {
            String newName = catalogSupport.requireNodeName(DevValues.str(param.get("node_name")));
            if (!newName.equals(DevValues.str(task.get("node_name")))) {
                catalogSupport.checkSiblingName(DevValues.str(task.get("parent_id")), newName, catalogId);
                for (String fid : flowIds) {
                    catalogSupport.checkNodeName(catalogId, DevValues.str(task.get("parent_id")), fid, newName);
                }
                dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_NAME, row("catalog_id", catalogId,
                        "node_name", newName));
                nodeName = newName;
            }
        }

        // 3. 责任人 / 描述（选填，传了才更新）
        if (DevValues.has(param, "owner_id") && !DevValues.str(param.get("owner_id")).isEmpty()) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_OWNER, row("catalog_id", catalogId,
                    "owner_id", catalogSupport.requireOwner(DevValues.str(param.get("owner_id")))));
        }
        if (DevValues.has(param, "memo")) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_MEMO, row("catalog_id", catalogId,
                    "memo", DevValues.str(param.get("memo"))));
        }

        // 4. 调度配置（合并现值后整行写入）
        int upTaskCount = -1;
        if (touchSchedule(param)) {
            Map<String, Object> schedule = mergeSchedule(param, task);
            validateSchedule(schedule, flowIds, taskId, DevValues.str(task.get("node_name")));
            dataPort.save(DevNodeConstants.ID_UPDATE_TASK_SCHEDULE, schedule);
        }

        // 5. 上游依赖（整组重建）
        if (DevValues.has(param, "up_task_ids") || DevValues.has(param, "up_node_names")) {
            List<String> upTaskIds = resolveDeps(param, task, flowIds, taskId);
            for (String fid : flowIds) {
                assertDepAcyclic(fid, taskId, upTaskIds);
            }
            dataPort.save(DevNodeConstants.ID_DELETE_TASK_DEP, row("task_id", taskId));
            List<Map<String, Object>> depRows = new ArrayList<>();
            for (String upTaskId : upTaskIds) {
                Map<String, Object> dep = new LinkedHashMap<>();
                dep.put("dep_id", DevValues.newId());
                dep.put("task_id", taskId);
                dep.put("up_task_id", upTaskId);
                depRows.add(dep);
            }
            dataPort.saveList(DevNodeConstants.ID_INSERT_TASK_DEP, depRows);
            upTaskCount = depRows.size();
        }

        // 6. 节点输出契约配置（按传参更新）
        if (touchOutput(param)) {
            String provider = DevValues.str(param.get("output_provider"));
            if (provider.isEmpty()) {
                provider = DevValues.firstNonEmpty(DevValues.str(task.get("output_provider")), DevNodeConstants.OUTPUT_PROVIDER_ENGINE);
            }
            if (DevNodeConstants.OUTPUT_PROVIDER_ENGINE.equalsIgnoreCase(provider)
                    || DevNodeConstants.OUTPUT_PROVIDER_SCRIPT.equalsIgnoreCase(provider)) {
                if (!DevNodeConstants.SQL_NODE_TYPES.contains(nodeType)) {
                    throw new RuntimeException("该节点类型[" + nodeType + "]不支持 " + provider + " 输出来源，请改用 external 或 none 输出");
                }
            }
            // 同步类节点写入哪些表由同步规格的 target.table 决定，执行器会把目标表登记为输出，
            // 不要求用户再把表名重复填一遍（填了也以 target.table 为准）
            boolean syncNode = DevNodeConstants.SYNC_NODE_TYPES.contains(nodeType);
            String outputTable = DevValues.str(param.get("output_table"));
            if (DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL.equalsIgnoreCase(provider)) {
                if (outputTable.isEmpty()) {
                    outputTable = DevValues.str(task.get("output_table"));
                }
                if (outputTable.isEmpty()) {
                    if (!syncNode) {
                        throw new RuntimeException("external 输出必须填写已写入的业务表名");
                    }
                } else {
                    com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.validateIdentifier(outputTable.trim());
                }
            } else if (DevNodeConstants.OUTPUT_PROVIDER_NONE.equalsIgnoreCase(provider)) {
                outputTable = null;
            }
            String mode = DevValues.firstNonEmpty(DevValues.str(param.get("output_mode")),
                    DevValues.str(task.get("output_mode")), DevNodeConstants.OUTPUT_MODE_AUTO);
            int statement = DevValues.has(param, "output_statement")
                    ? DevValues.intValue(param.get("output_statement"), 0)
                    : DevValues.intValue(task.get("output_statement"), 0);
            String emptyPolicy = DevValues.firstNonEmpty(DevValues.str(param.get("output_empty_policy")),
                    DevValues.str(task.get("output_empty_policy")), DevNodeConstants.EMPTY_POLICY_EMPTY).trim();
            // 值域归一：历史值 empty_dataset 归为 empty；skip 本期未实现，直接报错而不是静默按 empty 跑
            if ("empty_dataset".equalsIgnoreCase(emptyPolicy)) {
                emptyPolicy = DevNodeConstants.EMPTY_POLICY_EMPTY;
            }
            if (!DevNodeConstants.EMPTY_POLICY_EMPTY.equalsIgnoreCase(emptyPolicy)
                    && !DevNodeConstants.EMPTY_POLICY_FAIL.equalsIgnoreCase(emptyPolicy)) {
                throw new RuntimeException("空输出策略[" + emptyPolicy
                        + "]不合法，仅支持 empty（产出空结果，下游照常执行）/ fail（上游直接失败）");
            }

            Map<String, Object> outputParam = row(
                    "catalog_id", catalogId,
                    "output_provider", provider,
                    "output_mode", mode,
                    "output_statement", statement,
                    "output_table", outputTable,
                    "output_empty_policy", emptyPolicy);
            dataPort.save(DevNodeConstants.ID_UPDATE_TASK_OUTPUT, outputParam);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("task_id", taskId);
        result.put("catalog_id", catalogId);
        // 节点名称回传：前端据此把画布上 / 页签里的同名旧文字换成新名字
        result.put("node_name", nodeName);
        result.put("cron_valid", true);
        result.put("up_task_count", upTaskCount < 0 ? null : upTaskCount);
        result.put("msg", "已保存");
        logger.info("保存节点任务配置：catalog_id={}，task_id={}，调度字段={}，依赖数={}",
                catalogId, taskId, touchSchedule(param), upTaskCount);
        return result;
    }

    /** 是否有任何调度字段传入 */
    /** 是否有任何输出契约字段传入 */
    private boolean touchOutput(Map param) {
        String[] keys = { "output_provider", "output_mode", "output_table", "output_statement", "output_empty_policy" };
        for (String key : keys) {
            if (DevValues.has(param, key)) {
                return true;
            }
        }
        return false;
    }

    /** 是否有任何调度字段传入 */
    private boolean touchSchedule(Map param) {
        String[] keys = { "cycle", "cron", "retry_times", "retry_interval", "timeout_value",
                "timeout_unit", "resource_group", "target_connect_id" };
        for (String key : keys) {
            if (DevValues.has(param, key)) {
                return true;
            }
        }
        return false;
    }

    /** 合并调度配置：传了的用新值，没传的保留现值（脚本编辑器只提单字段时不会误改调度） */
    private Map<String, Object> mergeSchedule(Map param, Map<String, Object> task) {
        Map<String, Object> schedule = new LinkedHashMap<>();
        schedule.put("catalog_id", DevValues.str(task.get("catalog_id")));
        schedule.put("cycle", nullablePick(param, task, "cycle"));
        schedule.put("cron", nullablePick(param, task, "cron"));
        schedule.put("retry_times", intPick(param, task, "retry_times", 0));
        schedule.put("retry_interval", intPick(param, task, "retry_interval", 5));
        schedule.put("timeout_value", intPick(param, task, "timeout_value", null));
        schedule.put("timeout_unit", nullablePick(param, task, "timeout_unit"));
        schedule.put("resource_group", nullablePick(param, task, "resource_group"));
        schedule.put("target_connect_id", nullablePick(param, task, "target_connect_id"));
        return schedule;
    }

    private String nullablePick(Map param, Map<String, Object> task, String key) {
        String value = DevValues.has(param, key) ? DevValues.str(param.get(key)) : DevValues.str(task.get(key));
        return DevValues.trimToNull(value);
    }

    private Integer intPick(Map param, Map<String, Object> task, String key, Integer defaultValue) {
        if (DevValues.has(param, key)) {
            Integer value = DevValues.intOrNull(param.get(key));
            return value == null ? defaultValue : value;
        }
        Integer current = DevValues.intOrNull(task.get(key));
        return current == null ? defaultValue : current;
    }

    /** 调度配置校验：cron 可解析、周期/单位合法、重试与超时在允许范围、一流程一个调度入口 */
    private void validateSchedule(Map<String, Object> schedule, Set<String> flowIds, String taskId, String nodeName) {
        String cron = DevValues.str(schedule.get("cron"));
        if (!cron.isEmpty()) {
            try {
                // 与 QuickGatherScheduler.isDue 同一口径：兼容 Quartz 风格的 ?
                CronExpression.parse(cron.replace('?', '*'));
            } catch (RuntimeException e) {
                throw new RuntimeException("Cron 表达式不合法：" + cron + "（" + e.getMessage() + "）");
            }
        }
        String cycle = DevValues.str(schedule.get("cycle"));
        if (!cycle.isEmpty() && !DevNodeConstants.CYCLE_TYPES.contains(cycle)) {
            throw new RuntimeException("调度周期不合法：" + cycle + "，仅支持 "
                    + String.join(" / ", DevNodeConstants.CYCLE_TYPES));
        }
        int retryTimes = DevValues.intValue(schedule.get("retry_times"), 0);
        if (retryTimes < 0 || retryTimes > 10) {
            throw new RuntimeException("失败重试次数必须在 0-10 之间：" + retryTimes);
        }
        int retryInterval = DevValues.intValue(schedule.get("retry_interval"), 5);
        if (retryInterval < 0) {
            throw new RuntimeException("失败重试间隔不能为负数：" + retryInterval);
        }
        Integer timeoutValue = DevValues.intOrNull(schedule.get("timeout_value"));
        if (timeoutValue != null && timeoutValue <= 0) {
            throw new RuntimeException("超时时间必须大于 0：" + timeoutValue);
        }
        String timeoutUnit = DevValues.str(schedule.get("timeout_unit"));
        if (!timeoutUnit.isEmpty() && !TIMEOUT_UNITS.contains(timeoutUnit)) {
            throw new RuntimeException("超时单位不合法：" + timeoutUnit + "，仅支持 minute / hour");
        }
        if (cron.isEmpty()) {
            // 清空 cron：永远是允许的（这是更换调度入口的唯一途径）
            return;
        }
        if (flowIds == null || flowIds.isEmpty()) {
            throw new RuntimeException("节点[" + nodeName + "]不在任何作业流程内，无法配置调度（cron）；"
                    + "请先把节点放入作业流程");
        }

        // 按排序后的 flowId 列表逐级加锁（防死锁），校验每个引用流程的调度互斥
        List<String> sortedFlowIds = new ArrayList<>(flowIds);
        Collections.sort(sortedFlowIds);
        lockAndValidateCron(sortedFlowIds, 0, taskId, nodeName);
    }

    private void lockAndValidateCron(List<String> sortedFlowIds, int index, String taskId, String nodeName) {
        if (index >= sortedFlowIds.size()) {
            // 所有流程锁已获取，逐一校验互斥规则
            for (String flowId : sortedFlowIds) {
                // 1. 流程内其他节点是否已配 cron
                List<Map<String, Object>> others = dataPort.select(DevNodeConstants.ID_SELECT_FLOW_CRON_NODES,
                        row("flow_id", flowId, "task_id", taskId));
                if (!others.isEmpty()) {
                    List<String> names = new ArrayList<>();
                    for (Map<String, Object> other : others) {
                        names.add(DevValues.str(other.get("node_name")));
                    }
                    throw new RuntimeException("流程[" + catalogSupport.flowName(flowId) + "]已由节点["
                            + String.join("、", names) + "]配置调度，请先清空其 cron 再为当前节点配置（一个流程只能有一个调度入口）");
                }
                // 2. 流程级调度与节点级调度互斥：流程自己那行配了 cron 时，不允许再给节点配
                Map<String, Object> flowSchedule = dataPort.selectById(DevNodeConstants.ID_SELECT_FLOW_SCHEDULE,
                        "catalog_id", flowId);
                if (!DevValues.str(flowSchedule.get("cron")).isEmpty()) {
                    throw new RuntimeException("流程[" + catalogSupport.flowName(flowId) + "]已配置流程级调度，"
                            + "请先在审核页清空流程调度再为当前节点配置 cron（一个流程只能有一个调度入口）");
                }
            }
            return;
        }
        synchronized (lockOf(sortedFlowIds.get(index))) {
            lockAndValidateCron(sortedFlowIds, index + 1, taskId, nodeName);
        }
    }

    private Object lockOf(String flowId) {
        return FLOW_LOCKS.computeIfAbsent(flowId, key -> new Object());
    }

    /** 上游依赖解析：优先用 up_task_ids，其次按共同流程节点名解析 up_node_names */
    private List<String> resolveDeps(Map param, Map<String, Object> task, Set<String> flowIds, String taskId) {
        String selfName = DevValues.str(task.get("node_name"));
        Set<String> result = new LinkedHashSet<>();
        if (DevValues.has(param, "up_task_ids")) {
            for (String upTaskId : DevValues.asStringList(param.get("up_task_ids"))) {
                if (upTaskId.equals(taskId)) {
                    throw new RuntimeException("上游依赖不能包含自身：" + selfName);
                }
                Map<String, Object> up = dataPort.selectById(DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID,
                        "catalog_id", upTaskId);
                if (up.isEmpty()) {
                    throw new RuntimeException("上游依赖节点不存在或已删除：" + upTaskId);
                }
                Set<String> upFlowIds = getTaskFlowIds(upTaskId, up);
                Set<String> common = new LinkedHashSet<>(flowIds);
                common.retainAll(upFlowIds);
                if (common.isEmpty()) {
                    throw new RuntimeException("上游依赖[" + up.get("node_name") + "]与当前节点不存在共同引用的作业流程，无法依赖");
                }
                result.add(upTaskId);
            }
            return new ArrayList<>(result);
        }

        List<String> names = DevValues.asStringList(param.get("up_node_names"));
        Map<String, String> nameToId = new HashMap<>();
        for (String fid : flowIds) {
            for (Map<String, Object> row : dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_NODES, "flow_id", fid)) {
                nameToId.put(DevValues.str(row.get("node_name")), DevValues.str(row.get("catalog_id")));
            }
        }
        List<String> unknown = new ArrayList<>();
        for (String name : names) {
            if (name.equals(selfName)) {
                throw new RuntimeException("上游依赖不能包含自身：" + selfName);
            }
            String id = nameToId.get(name);
            if (id == null || id.isEmpty()) {
                unknown.add(name);
            } else {
                result.add(id);
            }
        }
        if (!unknown.isEmpty()) {
            throw new RuntimeException("以下上游依赖节点在当前节点所在的作业流程内不存在：" + String.join("、", unknown));
        }
        return new ArrayList<>(result);
    }

    /** 获取某个任务节点所属的所有流程ID集合（通过关联表 bdst_dev_flow_node） */
    private Set<String> getTaskFlowIds(String catalogId, Map<String, Object> taskRow) {
        Set<String> fids = new LinkedHashSet<>();
        List<Map<String, Object>> usages = catalogSupport.nodeUsage(catalogId, null);
        for (Map<String, Object> u : usages) {
            String fid = DevValues.str(u.get("flow_id"));
            if (!fid.isEmpty() && !"0".equals(fid)) {
                fids.add(fid);
            }
        }
        String parentId = DevValues.str(taskRow.get("parent_id"));
        if (fids.isEmpty() && !parentId.isEmpty() && !"0".equals(parentId)) {
            Map<String, Object> parentCat = catalogSupport.findCatalog(parentId);
            if (DevNodeConstants.KIND_FLOW.equals(parentCat.get("node_type"))) {
                fids.add(parentId);
            }
        }
        return fids;
    }

    /** 获取当前节点关联的所有流程ID集合（通过关联表与入参兼容） */
    private Set<String> referencingFlowIds(String catalogId, Map<String, Object> task, Map param) {
        Set<String> flowIds = getTaskFlowIds(catalogId, task);
        String paramFlow = DevValues.str(param.get("flow_id"));
        if (!paramFlow.isEmpty() && !"0".equals(paramFlow)) {
            flowIds.add(paramFlow);
        }
        return flowIds;
    }

    /** 依赖环检测：流程里所有任务 + 「现有依赖（排除本节点旧依赖）+ 本次新依赖」一起拓扑排序 */
    private void assertDepAcyclic(String flowId, String taskId, List<String> newUpTaskIds) {
        if (flowId.isEmpty() || "0".equals(flowId)) {
            return;
        }
        List<String> taskIds = new ArrayList<>();
        for (Map<String, Object> row : dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_NODE_IDS, "flow_id", flowId)) {
            String id = DevValues.str(row.get("catalog_id"));
            if (!id.isEmpty()) {
                taskIds.add(id);
            }
        }
        List<String[]> edges = new ArrayList<>();
        for (Map<String, Object> dep : dataPort.selectListById(
                DevNodeConstants.ID_SELECT_TASK_DEP_BY_FLOW, "flow_id", flowId)) {
            String depTaskId = DevValues.str(dep.get("task_id"));
            if (depTaskId.equals(taskId)) {
                continue;
            }
            edges.add(new String[] { DevValues.str(dep.get("up_task_id")), depTaskId });
        }
        for (String upTaskId : newUpTaskIds) {
            edges.add(new String[] { upTaskId, taskId });
        }
        DevFlowDag dag = DevFlowDag.of(taskIds, edges);
        if (dag.hasCycle()) {
            throw new RuntimeException("作业流程[" + catalogSupport.flowName(flowId) + "]中上游依赖存在相互依赖（环），无法保存："
                    + String.join(" → ", dag.cycleNodes()));
        }
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
