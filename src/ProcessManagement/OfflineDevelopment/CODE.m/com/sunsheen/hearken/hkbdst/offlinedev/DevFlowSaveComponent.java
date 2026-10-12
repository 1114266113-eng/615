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
 * 离线开发 · 保存作业流程 DAG（设计 §2.2 #8）。
 *
 * <pre>
 * POST /data/DevFlowSave.json
 * {
 *   "flow_id": "...", "project_id": "...",
 *   "nodes": [
 *     { "catalog_id": "start",    "node_name": "开始",            "node_type": "start",   "pos_x": 350, "pos_y": 307 },
 *     { "id": "lf-node-3",        "node_name": "ODS 数据抽取",    "node_type": "hive",    "pos_x": 615, "pos_y": 307 },
 *     { "catalog_id": "1099...",  "node_name": "DWD 订单明细清洗", "node_type": "sparksql", "pos_x": 872, "pos_y": 174 }
 *   ],
 *   "edges": [ { "from_node_id": "start", "to_node_id": "lf-node-3" } ]
 * }
 * → { "flow_id": "...", "inserted": 1, "updated": 2, "deleted": 0, "edge_count": 6 }
 * </pre>
 *
 * <p>画布节点标识：已有节点回传 {@code catalog_id}；画布上新增的节点还没有真实ID，回传画布自己的
 * 节点标识（{@code id} / {@code node_key}，逻辑流图数据里的 node id），连线两端引用这套标识即可，
 * 构件建完节点后会把标识换成真实 {@code catalog_id} 再落连线。
 *
 * <p>校验：流程必须存在且为 flow；带 catalog_id 的节点必须属于该流程；连线两端都在本次 nodes 集合内；
 * 无自环；{@link DevFlowDag} 拓扑排序无环；{@code start} / {@code end} 各至多一个。
 *
 * <p>落库顺序（整段 {@code @Transactional}，失败不留半套 DAG）：
 * 新节点建目录+脚本 → 老节点按需改名/改坐标 → 本次未出现的原节点按 #7 的口径级联删除 →
 * 清空流程连线后批量重建。{@code start} / {@code end} 是画布保留节点（Q8），只参与校验与连线，不落库。
 */
@Service("DevFlowSaveComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevFlowSaveComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowSaveComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevFlowSaveComponent", memo = "离线开发：保存作业流程 DAG（节点增删改 + 连线重建）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "flow_id", comment = "作业流程ID"),
        @ParamItem(type = "java.lang.String", name = "project_id", comment = "所属项目ID，选填（默认取流程所属项目）"),
        @ParamItem(type = "java.util.List", name = "nodes", comment = "画布节点：catalog_id（或画布id）/ node_name / node_type / pos_x / pos_y"),
        @ParamItem(type = "java.util.List", name = "edges", comment = "画布连线：from_node_id / to_node_id（两端用 catalog_id 或画布id）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果：inserted / updated / deleted / edge_count")
    })
    @Transactional
    public Object run(Map param) {
        String flowId = DevValues.str(param.get("flow_id"));
        Map<String, Object> flow = catalogSupport.requireCatalogOfKind(flowId, DevNodeConstants.KIND_FLOW);
        String projectId = DevValues.firstNonEmpty(DevValues.str(param.get("project_id")), flow.get("project_id"));

        List<Map<String, Object>> rawNodes = DevValues.asMapList(param.get("nodes"));
        List<Map<String, Object>> rawEdges = DevValues.asMapList(param.get("edges"));
        if (rawNodes.isEmpty()) {
            throw new RuntimeException("画布上没有节点，无法保存；请先添加节点后再保存");
        }

        // 现有节点：判定归属、比较改名/坐标、识别被删节点
        Map<String, Map<String, Object>> existing = new LinkedHashMap<>();
        for (Map<String, Object> row : dataPort.selectListById(
                DevNodeConstants.ID_SELECT_FLOW_NODES, "flow_id", flowId)) {
            existing.put(DevValues.str(row.get("catalog_id")), row);
        }

        // 1. 归一化画布节点 + 校验
        List<CanvasNode> nodes = new ArrayList<>();
        Map<String, String> refs = new LinkedHashMap<>();
        Set<String> names = new LinkedHashSet<>();
        Set<String> reservedIds = new LinkedHashSet<>();
        int startCount = 0;
        int endCount = 0;
        for (int index = 0; index < rawNodes.size(); index++) {
            CanvasNode node = CanvasNode.of(rawNodes.get(index), index);
            if (node.reserved) {
                if (DevNodeConstants.NODE_ID_START.equals(node.catalogId)) {
                    startCount++;
                } else {
                    endCount++;
                }
                reservedIds.add(node.catalogId);
            } else {
                if (node.nodeName.isEmpty()) {
                    throw new RuntimeException("画布上存在未命名节点，保存前请先完善节点名称");
                }
                if (!names.add(node.nodeName)) {
                    throw new RuntimeException("画布上存在同名节点：" + node.nodeName + "，同一流程内节点名称不能重复");
                }
                if (!node.taskType.isEmpty() && !DevNodeConstants.TASK_NODE_TYPES.contains(node.taskType)) {
                    throw new RuntimeException("节点[" + node.nodeName + "]的类型不合法：" + node.taskType
                            + "，仅支持 " + String.join(" / ", DevNodeConstants.TASK_NODE_TYPES));
                }
                if (node.catalogId != null && !existing.containsKey(node.catalogId)) {
                    throw new RuntimeException("节点[" + node.nodeName + "]不属于当前流程，无法保存："
                            + node.catalogId);
                }
            }
            registerRef(refs, node.ref, node.catalogId);
            registerRef(refs, node.rawRef, node.catalogId);
        }
        if (startCount > 1 || endCount > 1) {
            throw new RuntimeException("开始 / 结束节点各只能有一个");
        }

        // 2. 归一化连线并校验（两端必须在本次 nodes 集合内、无自环、无环）
        List<String[]> edges = new ArrayList<>();
        Set<String> edgeKeys = new LinkedHashSet<>();
        List<String> unknownEnds = new ArrayList<>();
        for (Map<String, Object> raw : rawEdges) {
            String fromRef = firstOf(raw, "from_node_id", "from", "source", "sourceNodeId");
            String toRef = firstOf(raw, "to_node_id", "to", "target", "targetNodeId");
            String from = resolveRef(refs, fromRef);
            String to = resolveRef(refs, toRef);
            if (from == null) {
                unknownEnds.add(fromRef);
                continue;
            }
            if (to == null) {
                unknownEnds.add(toRef);
                continue;
            }
            if (from.equals(to)) {
                throw new RuntimeException("存在自环连线（节点连到自己）：" + from);
            }
            if (edgeKeys.add(from + "->" + to)) {
                edges.add(new String[] { from, to });
            }
        }
        if (!unknownEnds.isEmpty()) {
            throw new RuntimeException("以下连线端点不在本次保存的节点集合内：" + String.join("、", unknownEnds)
                    + "；请刷新画布后重试");
        }
        if (!reservedIds.isEmpty() && !hasReservedBoundary(edges, reservedIds)) {
            logger.debug("流程[{}]的连线未使用开始/结束节点，按普通 DAG 处理", flowId);
        }

        List<String> allNodeIds = new ArrayList<>(reservedIds);
        for (CanvasNode node : nodes) {
            if (!node.reserved) {
                allNodeIds.add(node.catalogId);
            }
        }
        DevFlowDag dag = DevFlowDag.of(allNodeIds, edges);
        if (dag.hasCycle()) {
            throw new RuntimeException("作业流程存在环，无法保存："
                    + String.join(" → ", dag.cycleNodes()) + "；请检查连线");
        }

        // 3. 落库：新节点（建目录 + 脚本），并回填画布标识 → 真实ID
        int inserted = 0;
        int updated = 0;
        String defaultOwner = DevValues.firstNonEmpty(DevValues.str(flow.get("owner_id")),
                catalogSupport.currentAccount());
        for (int index = 0; index < rawNodes.size(); index++) {
            CanvasNode node = nodes.get(index);
            if (node.reserved) {
                continue;
            }
            if (node.catalogId == null) {
                DevCatalogSupport.NodeSpec spec = new DevCatalogSupport.NodeSpec();
                spec.projectId = projectId;
                spec.parentId = flowId;
                spec.nodeType = DevNodeConstants.KIND_NODE;
                spec.nodeName = node.nodeName;
                spec.ownerId = DevValues.firstNonEmpty(node.ownerId, defaultOwner);
                spec.taskType = node.taskType.isEmpty() ? DevNodeConstants.HIVE : node.taskType;
                spec.posX = node.posX;
                spec.posY = node.posY;
                Map<String, Object> created = catalogSupport.create(spec);
                node.catalogId = DevValues.str(created.get("catalog_id"));
                registerRef(refs, node.ref, node.catalogId);
                registerRef(refs, node.rawRef, node.catalogId);
                inserted++;
            } else {
                Map<String, Object> current = existing.get(node.catalogId);
                if (!node.nodeName.equals(DevValues.str(current.get("node_name")))) {
                    catalogSupport.checkSiblingName(flowId, node.nodeName, node.catalogId);
                    dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_NAME,
                            params("catalog_id", node.catalogId, "node_name", node.nodeName));
                    updated++;
                }
                if (positionChanged(current, node)) {
                    dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_POS,
                            params("catalog_id", node.catalogId, "pos_x", node.posX, "pos_y", node.posY));
                    updated++;
                }
            }
        }

        // 4. 本次未出现的原节点 → 与 #7 相同的级联删除口径
        Set<String> keptIds = new LinkedHashSet<>();
        for (CanvasNode node : nodes) {
            if (!node.reserved && node.catalogId != null) {
                keptIds.add(node.catalogId);
            }
        }
        int deleted = 0;
        int deletedTask = 0;
        int deletedEdge = 0;
        for (String catalogId : existing.keySet()) {
            if (keptIds.contains(catalogId)) {
                continue;
            }
            List<Map<String, Object>> subtree = catalogSupport.subtree(catalogId);
            catalogSupport.assertDeletable(subtree, false);
            Map<String, Object> counts = catalogSupport.cascadeDelete(subtree);
            deleted += DevValues.intValue(counts.get("deleted_catalog"), 0);
            deletedTask += DevValues.intValue(counts.get("deleted_task"), 0);
            deletedEdge += DevValues.intValue(counts.get("deleted_edge"), 0);
        }

        // 5. 连线整流程重建（画布保留节点的连线同样落库，执行时装图会自然过滤掉）
        List<Map<String, Object>> edgeRows = new ArrayList<>();
        for (String[] edge : edges) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("edge_id", DevValues.newId());
            row.put("flow_id", flowId);
            row.put("from_node_id", edge[0]);
            row.put("to_node_id", edge[1]);
            edgeRows.add(row);
        }
        dataPort.save(DevNodeConstants.ID_DELETE_FLOW_EDGES, params("flow_id", flowId));
        dataPort.saveList(DevNodeConstants.ID_INSERT_EDGE, edgeRows);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("flow_id", flowId);
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("deleted", deleted);
        result.put("deleted_task", deletedTask);
        result.put("deleted_edge", deletedEdge);
        result.put("edge_count", edgeRows.size());
        result.put("msg", "流程已保存：新增 " + inserted + " 个节点，更新 " + updated
                + " 个节点，删除 " + deleted + " 个节点，连线 " + edgeRows.size() + " 条");
        logger.info("保存流程 DAG：flow_id={}，节点 {}/{}/{}（新增/更新/删除），连线={}",
                flowId, inserted, updated, deleted, edgeRows.size());
        return result;
    }

    /** 画布节点是否使用了开始/结束锚点 */
    private boolean hasReservedBoundary(List<String[]> edges, Set<String> reservedIds) {
        for (String[] edge : edges) {
            if (reservedIds.contains(edge[0]) || reservedIds.contains(edge[1])) {
                return true;
            }
        }
        return false;
    }

    private boolean positionChanged(Map<String, Object> current, CanvasNode node) {
        Integer oldX = DevValues.intOrNull(current.get("pos_x"));
        Integer oldY = DevValues.intOrNull(current.get("pos_y"));
        return !equalsInt(oldX, node.posX) || !equalsInt(oldY, node.posY);
    }

    private boolean equalsInt(Integer left, Integer right) {
        if (left == null) {
            return right == null;
        }
        return left.equals(right);
    }

    private void registerRef(Map<String, String> refs, String ref, String catalogId) {
        if (ref == null || ref.isEmpty() || catalogId == null || catalogId.isEmpty()) {
            return;
        }
        refs.put(ref, catalogId);
    }

    private String resolveRef(Map<String, String> refs, String ref) {
        if (ref == null || ref.isEmpty()) {
            return null;
        }
        return refs.get(ref);
    }

    private String firstOf(Map<String, Object> raw, String... keys) {
        for (String key : keys) {
            String value = DevValues.str(raw.get(key));
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    private Map<String, Object> params(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    /** 画布节点（归一化后） */
    private static final class CanvasNode {
        /** 画布侧标识（已有节点即 catalog_id，新节点是画布自己的 id） */
        private final String ref;
        /** 原始标识（与 ref 相同或为空，用于双向登记） */
        private final String rawRef;
        /** 真实节点ID：已有节点直接取回传值，新节点建完后回填 */
        private String catalogId;
        private final boolean reserved;
        private final String nodeName;
        private final String taskType;
        private final String ownerId;
        private final Integer posX;
        private final Integer posY;

        private CanvasNode(String ref, String rawRef, String catalogId, boolean reserved, String nodeName,
                           String taskType, String ownerId, Integer posX, Integer posY) {
            this.ref = ref;
            this.rawRef = rawRef;
            this.catalogId = catalogId;
            this.reserved = reserved;
            this.nodeName = nodeName;
            this.taskType = taskType;
            this.ownerId = ownerId;
            this.posX = posX;
            this.posY = posY;
        }

        private static CanvasNode of(Map<String, Object> raw, int index) {
            String catalogRef = DevValues.str(raw.get("catalog_id"));
            String canvasRef = DevValues.str(raw.get("node_key"));
            if (canvasRef.isEmpty()) {
                canvasRef = DevValues.str(raw.get("id"));
            }
            String rawRef = catalogRef.isEmpty() ? canvasRef : catalogRef;
            String ref = rawRef.isEmpty() ? ("__new_node_" + index) : rawRef;
            String nodeType = DevValues.str(raw.get("node_type"));
            String taskType = DevValues.str(raw.get("task_type"));
            if (taskType.isEmpty()) {
                taskType = DevValues.str(raw.get("taskType"));
            }
            boolean reserved = DevNodeConstants.NODE_ID_START.equals(ref)
                    || DevNodeConstants.NODE_ID_END.equals(ref)
                    || DevNodeConstants.NODE_ID_START.equals(nodeType)
                    || DevNodeConstants.NODE_ID_END.equals(nodeType);
            String catalogId;
            if (reserved) {
                catalogId = (DevNodeConstants.NODE_ID_END.equals(ref) || DevNodeConstants.NODE_ID_END.equals(nodeType))
                        ? DevNodeConstants.NODE_ID_END : DevNodeConstants.NODE_ID_START;
            } else {
                catalogId = catalogRef.isEmpty() ? null : catalogRef;
            }
            if (!reserved && taskType.isEmpty()) {
                taskType = nodeType;
            }
            return new CanvasNode(ref, rawRef, catalogId, reserved, DevValues.str(raw.get("node_name")),
                    taskType, DevValues.str(raw.get("owner_id")),
                    DevValues.intOrNull(raw.get("pos_x")), DevValues.intOrNull(raw.get("pos_y")));
        }
    }
}
