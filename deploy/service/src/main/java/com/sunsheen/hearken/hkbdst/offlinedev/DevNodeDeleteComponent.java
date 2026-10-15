package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

/**
 * 离线开发 · 删除节点（设计 §2.2 #7）。
 *
 * <pre>
 * POST /data/DevNodeDelete.json
 * { "catalog_id": "...", "cascade": true, "force": false }
 * → { "deleted_catalog": 3, "deleted_task": 2, "deleted_edge": 4,
 *     "deleted_usage": 1, "usage_flows": "订单清洗流程", "flow_ids": ["..."] }
 * </pre>
 *
 * <p>删除语义（与设计一致）：{@code bdst_dev_catalog} 软删（{@code node_state='00'}，运行历史仍可追溯）、
 * {@code bdst_dev_task} 与 {@code bdst_dev_flow_edge} 物理删；删目录 / 流程时递归收集子孙一并处理。
 *
 * <p><b>被流程引用</b>：流程画布用的是节点的「引用」（画布节点就是 {@code bdst_dev_catalog} 行，
 * {@code flow_id} 是归属流程），所以删除节点定义时它自然从引用它的流程画布上消失，<b>没有副本需要额外清理</b>。
 * 前端在弹确认框前先调 {@code DevNodeUsage}（构件 {@code DevNodeUsageComponent}）反查「归属哪条流程」写进提示；
 * 删除后用返回的 {@code flow_ids} 决定要不要重载当前画布。
 *
 * <p><b>删除流程 / 目录时解除引用</b>：被删流程引用的节点若家在别的目录下（{@code flow_id} 指向被删的流程），
 * 删除后要把它们的归属与坐标一并清掉，否则会留下指向已删流程的悬空归属（流程都没了，节点还标着「在本流程画布上」）。
 *
 * <p>删除保护：{@code force=false} 时若子树内任一流有 waiting / running 实例，或任一节点已发布
 * （{@code release_state='20'}），直接拒绝并说明原因。强制删除（{@code force=true}）会跳过保护，
 * 只建议在处理脏数据时使用——运行中的实例不会被终止，但画布上的定义会消失。
 */
@Service("DevNodeDeleteComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevNodeDeleteComponent extends ABaseComponent {

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevNodeDeleteComponent", memo = "离线开发：删除节点（级联软删目录 + 物理删脚本/连线）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "catalog_id", comment = "待删除节点ID（目录 / 流程 / 节点）"),
        @ParamItem(type = "java.lang.Boolean", name = "cascade", comment = "是否级联删除子孙，默认 true"),
        @ParamItem(type = "java.lang.Boolean", name = "force", comment = "是否跳过运行中/已发布保护，默认 false")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "删除计数：deleted_catalog / deleted_task / deleted_edge，以及 deleted_usage（画布上被一并移除的节点数）/ usage_flows（涉及的流程名）/ flow_ids")
    })
    @Transactional
    public Object run(Map param) {
        String catalogId = DevValues.str(param.get("catalog_id"));
        boolean force = DevValues.boolValue(param.get("force"), false);
        boolean cascade = DevValues.boolValue(param.get("cascade"), true);

        Map<String, Object> target = catalogSupport.requireCatalog(catalogId);
        List<Map<String, Object>> subtree = cascade
                ? catalogSupport.subtree(catalogId)
                : java.util.Collections.singletonList(target);

        catalogSupport.assertDeletable(subtree, force);

        // 删除前先记下：子树里有哪些节点在流程画布上（flow_id 非空 + 有坐标）——用于提示语与前端刷新画布
        Map<String, String> flowNames = new LinkedHashMap<>();
        int onCanvas = 0;
        for (Map<String, Object> row : subtree) {
            if (!DevNodeConstants.KIND_NODE.equals(DevValues.str(row.get("node_type")))) {
                continue;
            }
            String owningFlow = owningFlow(row);
            if (owningFlow.isEmpty()) {
                continue;
            }
            flowNames.putIfAbsent(owningFlow, catalogSupport.flowName(owningFlow));
            if (!DevValues.str(row.get("pos_x")).isEmpty()) {
                onCanvas++;
            }
        }

        // 被删流程引用的「外部节点」（家在别的目录下）：删除后要解除引用，避免悬空归属
        Set<String> deletedIds = new LinkedHashSet<>();
        for (Map<String, Object> row : subtree) {
            deletedIds.add(DevValues.str(row.get("catalog_id")));
        }
        List<String> releasedIds = new ArrayList<>();
        for (Map<String, Object> row : subtree) {
            if (!DevNodeConstants.KIND_FLOW.equals(DevValues.str(row.get("node_type")))) {
                continue;
            }
            for (Map<String, Object> owned : catalogSupport.flowOwnedNodes(DevValues.str(row.get("catalog_id")))) {
                String ownedId = DevValues.str(owned.get("catalog_id"));
                if (!ownedId.isEmpty() && !deletedIds.contains(ownedId)) {
                    releasedIds.add(ownedId);
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>(catalogSupport.cascadeDelete(subtree));
        for (String releasedId : releasedIds) {
            Map<String, Object> key = new LinkedHashMap<>();
            key.put("catalog_id", releasedId);
            dataPort.save(DevNodeConstants.ID_CLEAR_CATALOG_POS, key);
            Map<String, Object> release = new LinkedHashMap<>(key);
            release.put("flow_id", "");
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_FLOW, release);
        }

        StringBuilder msg = new StringBuilder("已删除[").append(target.get("node_name")).append("]");
        if (subtree.size() > 1) {
            msg.append("及其 ").append(subtree.size() - 1).append(" 个子节点");
        }
        if (onCanvas > 0) {
            msg.append("；它原本在作业流程[").append(String.join("、", flowNames.values()))
                    .append("]的画布上，已同时从画布移除");
        }

        result.put("catalog_id", catalogId);
        result.put("node_name", target.get("node_name"));
        result.put("deleted_usage", onCanvas);
        result.put("usage_flows", String.join("、", flowNames.values()));
        result.put("flow_ids", new ArrayList<>(flowNames.keySet()));
        result.put("msg", msg.toString());
        return result;
    }

    /**
     * 节点归属的流程：{@code flow_id} 优先；历史数据（{@code flow_id} 为空、上级就是流程）退回上级。
     * 上级是普通目录时返回空串（该节点没有上任何流程画布）。
     */
    private String owningFlow(Map<String, Object> nodeRow) {
        String flowId = DevValues.str(nodeRow.get("flow_id"));
        if (!flowId.isEmpty()) {
            return flowId;
        }
        String parentId = DevValues.str(nodeRow.get("parent_id"));
        Map<String, Object> parent = catalogSupport.findCatalog(parentId);
        return DevNodeConstants.KIND_FLOW.equals(DevValues.str(parent.get("node_type"))) ? parentId : "";
    }
}
