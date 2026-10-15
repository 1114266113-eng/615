package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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

import cn.hutool.json.JSONUtil;

/**
 * 离线开发 · 提交审核（设计 §2.2 #10、§4.3、第 6 章）。
 *
 * <pre>
 * POST /data/DevSubmit.json
 * { "biz_type": "flow", "biz_id": "流程ID" }     // node 表示单节点提交
 * → { "submit_id": "...", "biz_type": "flow", "audit_state": "10", "node_count": 6, "msg": "已提交审核" }
 * </pre>
 *
 * <p><b>提交与发布解耦</b>：提交只落 {@code bdst_dev_submit} 单据（{@code audit_state='10'} 待审核），
 * <b>不改</b> {@code bdst_dev_task.release_state}——发布由审核通过时的
 * {@link DevAuditComponent} 写入，调度扫描只看 {@code release_state}（设计 §6 要点 1）。
 *
 * <p><b>快照只读</b>：把提交时刻的 DAG、脚本与调度配置整体序列化进 {@code content_snapshot}
 * （流程提交含节点、连线、依赖；节点提交含该节点的任务配置）。审核页只从这个快照渲染，
 * 开发者在待审期间继续改脚本也不影响审核人看到的版本（设计 §6 要点 2）。
 */
@Service("DevSubmitComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevSubmitComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevSubmitComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevSubmitComponent", memo = "离线开发：提交流程 / 节点进入审核", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "biz_type", comment = "提交对象：flow 作业流程 / node 单个节点"),
        @ParamItem(type = "java.lang.String", name = "biz_id", comment = "对象ID（流程ID或节点ID）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "提交结果：submit_id / audit_state / node_count / msg")
    })
    @Transactional
    public Object run(Map param) {
        String bizType = DevValues.str(param.get("biz_type"));
        String bizId = DevValues.str(param.get("biz_id"));
        if (!DevNodeConstants.BIZ_FLOW.equals(bizType) && !DevNodeConstants.BIZ_NODE.equals(bizType)) {
            throw new RuntimeException("参数 biz_type 必传且只能是 flow / node，当前值：" + bizType);
        }
        Map<String, Object> biz = catalogSupport.requireCatalogOfKind(bizId, bizType);

        // 已有待审核单据时不允许重复提交：否则审核页会出现两条同对象的待审记录，审核人无法判断以哪条为准
        List<Map<String, Object>> history = dataPort.select(DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ,
                row("biz_type", bizType, "biz_id", bizId));
        for (Map<String, Object> item : history) {
            if (DevNodeConstants.AUDIT_WAIT.equals(DevValues.str(item.get("audit_state")))) {
                throw new RuntimeException("[" + biz.get("node_name") + "]已有待审核的提交（提交时间 "
                        + item.get("submit_date") + "），请等待审核结果后再提交");
            }
        }

        Map<String, Object> snapshot = buildSnapshot(bizType, bizId, biz);
        String submitId = DevValues.newId();
        dataPort.save(DevNodeConstants.ID_INSERT_SUBMIT, row(
                "submit_id", submitId,
                "project_id", DevValues.str(biz.get("project_id")),
                "biz_type", bizType,
                "biz_id", bizId,
                "biz_name", DevValues.str(biz.get("node_name")),
                "content_snapshot", JSONUtil.toJsonStr(snapshot)));

        int nodeCount = DevValues.intValue(snapshot.get("node_count"), 0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("submit_id", submitId);
        result.put("biz_type", bizType);
        result.put("biz_id", bizId);
        result.put("biz_name", biz.get("node_name"));
        result.put("audit_state", DevNodeConstants.AUDIT_WAIT);
        result.put("node_count", nodeCount);
        result.put("msg", "已提交审核，请在「离线开发审核」页处理");
        logger.info("提交离线开发成果：submit_id={}，类型={}，对象={}（{}），节点数={}",
                submitId, bizType, bizId, biz.get("node_name"), nodeCount);
        return result;
    }

    /** 组提交快照：流程（节点 + 连线 + 依赖）或单节点（任务配置） */
    private Map<String, Object> buildSnapshot(String bizType, String bizId, Map<String, Object> biz) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("biz_type", bizType);
        snapshot.put("biz_id", bizId);
        snapshot.put("biz_name", DevValues.str(biz.get("node_name")));
        snapshot.put("project_id", DevValues.str(biz.get("project_id")));
        snapshot.put("owner_id", DevValues.str(biz.get("owner_id")));
        snapshot.put("memo", DevValues.str(biz.get("memo")));

        if (DevNodeConstants.BIZ_NODE.equals(bizType)) {
            snapshot.put("task", taskSnapshot(bizId));
            snapshot.put("node_count", 1);
            return snapshot;
        }

        List<Map<String, Object>> nodes = dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_NODES, "flow_id", bizId);
        List<Map<String, Object>> nodeSnapshots = new ArrayList<>();
        List<Map<String, Object>> deps = new ArrayList<>();
        for (Map<String, Object> node : nodes) {
            String catalogId = DevValues.str(node.get("catalog_id"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("catalog_id", catalogId);
            item.put("node_name", DevValues.str(node.get("node_name")));
            item.put("node_type", DevValues.str(node.get("task_node_type")));
            item.put("node_order", DevValues.intOrNull(node.get("node_order")));
            item.put("pos_x", DevValues.intOrNull(node.get("pos_x")));
            item.put("pos_y", DevValues.intOrNull(node.get("pos_y")));
            item.put("task", taskSnapshot(catalogId));
            nodeSnapshots.add(item);

            for (Map<String, Object> dep : dataPort.selectListById(
                    DevNodeConstants.ID_SELECT_TASK_DEP_BY_TASK_ID, "task_id", catalogId)) {
                deps.add(row("task_id", catalogId, "up_task_id", DevValues.str(dep.get("up_task_id")),
                        "up_node_name", DevValues.str(dep.get("up_node_name"))));
            }
        }
        snapshot.put("nodes", nodeSnapshots);
        snapshot.put("node_count", nodeSnapshots.size());
        snapshot.put("edges", dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_EDGES, "flow_id", bizId));
        snapshot.put("deps", deps);
        return snapshot;
    }

    /** 单节点任务配置快照 */
    private Map<String, Object> taskSnapshot(String catalogId) {
        Map<String, Object> task = dataPort.selectById(DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID, "catalog_id", catalogId);
        if (task.isEmpty()) {
            return DevValues.emptyMap();
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("task_id", DevValues.str(task.get("task_id")));
        item.put("node_type", DevValues.str(task.get("node_type")));
        item.put("code_content", DevValues.str(task.get("code_content")));
        item.put("cycle", DevValues.str(task.get("cycle")));
        item.put("cron", DevValues.str(task.get("cron")));
        item.put("retry_times", DevValues.intOrNull(task.get("retry_times")));
        item.put("retry_interval", DevValues.intOrNull(task.get("retry_interval")));
        item.put("timeout_value", DevValues.intOrNull(task.get("timeout_value")));
        item.put("timeout_unit", DevValues.str(task.get("timeout_unit")));
        item.put("resource_group", DevValues.str(task.get("resource_group")));
        item.put("target_connect_id", DevValues.str(task.get("target_connect_id")));
        item.put("release_state", DevValues.str(task.get("release_state")));
        return item;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
