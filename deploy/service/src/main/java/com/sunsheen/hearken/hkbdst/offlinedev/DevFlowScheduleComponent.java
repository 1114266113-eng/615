package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 设置流程级定时任务（审核页流程调度标签的弹窗）。
 *
 * <pre>
 * POST /data/DevFlowSchedule.json
 * { "flow_id": "...", "cycle": "day", "cron": "0 0 2 * * ?" }   // cron 传空串 = 清空流程调度
 * → { "flow_id": "...", "cycle": "day", "cron": "0 0 2 * * ?", "cron_valid": true, "msg": "已保存" }
 * </pre>
 *
 * <p><b>流程级调度与节点级调度的区别</b>：节点级调度把 cron 落在 {@code bdst_dev_task} 的节点行，
 * 且要求节点已在流程画布上（通过 {@code bdst_dev_flow_node} 关联且 {@code pos_x} 非空）才会被 {@code DevFlowScheduler} 扫到；
 * 流程级调度把 cron 直接落在<b>流程自己的 {@code bdst_dev_catalog} 行</b>（{@code node_type='flow'}），
 * 调度器按流程触发，不需要任何节点参与。两者都能触发整条流程，所以<b>互斥</b>：
 * <ul>
 *   <li>本构件：配置流程级 cron 时，若该流程画布上已有节点配了 cron，报错并指名，要求先清空节点 cron；</li>
 *   <li>{@code DevTaskSaveComponent}：为节点配置 cron 时，若节点被引用的任一流程已配流程级调度，同样报错。</li>
 * </ul>
 * 这样「一个流程只有一个调度入口」，不会出现同一时次被触发两次。同一节点被多条流程共享时，每个流程仍独立遵守此规则。
 *
 * <p>{@code cron} 传空串表示<b>清空流程调度</b>，永远允许（与节点级同一口径）。
 * {@code cycle} 只影响定时运行算「严格时次」{@code run_batch} 的粒度，缺省按天。
 */
@Service("DevFlowScheduleComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevFlowScheduleComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowScheduleComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevFlowScheduleComponent", memo = "离线开发：设置流程级定时任务（cron 落在流程目录行）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "flow_id", comment = "作业流程ID"),
        @ParamItem(type = "java.lang.String", name = "cycle", comment = "调度周期：minute/hour/day/week/month，选填，缺省 day"),
        @ParamItem(type = "java.lang.String", name = "cron", comment = "Cron 表达式，传空串表示清空流程级调度")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果：flow_id / cycle / cron / cron_valid / msg")
    })
    @Transactional
    public Object run(Map param) {
        String flowId = DevValues.str(param.get("flow_id"));
        if (flowId.isEmpty()) {
            flowId = DevValues.str(param.get("catalog_id"));
        }
        Map<String, Object> flow = catalogSupport.requireCatalogOfKind(flowId, DevNodeConstants.KIND_FLOW);
        String flowName = DevValues.str(flow.get("node_name"));

        // 已提交审核的作业流程不允许修改任务属性
        List<Map<String, Object>> submits = dataPort.select(DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ,
                row("biz_type", DevNodeConstants.BIZ_FLOW, "biz_id", flowId));
        if (!submits.isEmpty()) {
            String auditState = DevValues.str(submits.get(0).get("audit_state"));
            if (DevNodeConstants.AUDIT_WAIT.equals(auditState) || DevNodeConstants.AUDIT_PASS.equals(auditState)) {
                throw new RuntimeException("作业流程[" + flowName + "]已提交审核，不允许修改任务属性");
            }
        }

        // 更新流程名称（改名，选填，传了才更新）
        if (DevValues.has(param, "node_name")) {
            String newName = catalogSupport.requireNodeName(DevValues.str(param.get("node_name")));
            if (!newName.equals(flowName)) {
                catalogSupport.checkSiblingName(DevValues.str(flow.get("parent_id")), newName, flowId);
                dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_NAME, row("catalog_id", flowId, "node_name", newName));
                flowName = newName;
            }
        }
        // 更新责任人（选填）
        if (DevValues.has(param, "owner_id") && !DevValues.str(param.get("owner_id")).isEmpty()) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_OWNER, row("catalog_id", flowId,
                    "owner_id", catalogSupport.requireOwner(DevValues.str(param.get("owner_id")))));
        }
        // 更新描述（选填）
        if (DevValues.has(param, "memo")) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_MEMO, row("catalog_id", flowId,
                    "memo", DevValues.str(param.get("memo"))));
        }

        // 更新上游依赖（选填）
        if (DevValues.has(param, "up_task_ids")) {
            List<String> upTaskIds = DevValues.asStringList(param.get("up_task_ids"));
            dataPort.save(DevNodeConstants.ID_DELETE_TASK_DEP, row("task_id", flowId));
            if (!upTaskIds.isEmpty()) {
                List<Map<String, Object>> depRows = new ArrayList<>();
                for (String upId : upTaskIds) {
                    if (upId != null && !upId.trim().isEmpty() && !upId.equals(flowId)) {
                        Map<String, Object> dep = new LinkedHashMap<>();
                        dep.put("dep_id", DevValues.newId());
                        dep.put("task_id", flowId);
                        dep.put("up_task_id", upId.trim());
                        depRows.add(dep);
                    }
                }
                if (!depRows.isEmpty()) {
                    dataPort.saveList(DevNodeConstants.ID_INSERT_TASK_DEP, depRows);
                }
            }
        }

        String cron = DevValues.str(param.get("cron"));
        String cycle = DevValues.str(param.get("cycle"));
        if (!cron.isEmpty() && cycle.isEmpty()) {
            // 流程级调度缺省按天算严格时次，避免 cron 当天只应触发一次却被按分钟切分
            cycle = DevNodeConstants.CYCLE_DAY;
        }
        validate(cron, cycle);

        // 一流程一个调度入口：流程级与节点级互斥
        if (!cron.isEmpty()) {
            List<Map<String, Object>> nodeCronNodes = dataPort.select(
                    DevNodeConstants.ID_SELECT_FLOW_CRON_NODES, single("flow_id", flowId));
            if (!nodeCronNodes.isEmpty()) {
                List<String> names = new ArrayList<>();
                for (Map<String, Object> node : nodeCronNodes) {
                    names.add(DevValues.str(node.get("node_name")));
                }
                throw new RuntimeException("流程[" + flowName + "]已由节点[" + String.join("、", names)
                        + "]配置调度，请先清空其 cron 再为流程配置调度（一个流程只能有一个调度入口）");
            }
        }

        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_SCHEDULE, row(
                "catalog_id", flowId,
                "cycle", DevValues.trimToNull(cycle),
                "cron", DevValues.trimToNull(cron)));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("flow_id", flowId);
        result.put("catalog_id", flowId);
        result.put("node_name", flowName);
        result.put("flow_name", flowName);
        result.put("cycle", cycle);
        result.put("cron", cron);
        result.put("cron_valid", true);
        result.put("msg", "属性已保存");
        logger.info("保存流程属性与调度：flow_id={}（{}），周期={}，cron={}", flowId, flowName, cycle, cron);
        return result;
    }

    /** 调度配置校验：cron 可解析、周期合法 */
    private void validate(String cron, String cycle) {
        if (!cron.isEmpty()) {
            try {
                // 与 QuickGatherScheduler.isDue / DevFlowScheduler.isDue 同一口径：兼容 Quartz 风格的 ?
                CronExpression.parse(cron.replace('?', '*'));
            } catch (RuntimeException e) {
                throw new RuntimeException("Cron 表达式不合法：" + cron + "（" + e.getMessage() + "）");
            }
        }
        if (!cycle.isEmpty() && !DevNodeConstants.CYCLE_TYPES.contains(cycle)) {
            throw new RuntimeException("调度周期不合法：" + cycle + "，仅支持 "
                    + String.join(" / ", DevNodeConstants.CYCLE_TYPES));
        }
    }

    private Map<String, Object> single(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
