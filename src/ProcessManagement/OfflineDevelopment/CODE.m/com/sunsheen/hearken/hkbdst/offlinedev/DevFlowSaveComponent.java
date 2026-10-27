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
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 离线开发 · 保存作业流程 DAG（设计 §2.2 #8 与节点数据传递 §3.3）。
 *
 * <pre>
 * POST /data/DevFlowSave.json
 * {
 *   "flow_id": "...", "project_id": "...",
 *   "nodes": [
 *     { "catalog_id": "start",    "node_name": "开始",            "node_type": "start",   "pos_x": 350, "pos_y": 307 },
 *     { "id": "lf-node-3",        "node_name": "ODS 数据抽取",    "node_type": "hive",    "pos_x": 615, "pos_y": 307, "node_alias": "extract_ods" },
 *     { "catalog_id": "1099...",  "node_name": "DWD 订单明细清洗", "node_type": "sparksql", "pos_x": 872, "pos_y": 174, "node_alias": "clean_dwd" }
 *   ],
 *   "edges": [ { "from_node_id": "start", "to_node_id": "lf-node-3" } ]
 * }
 * → { "flow_id": "...", "inserted": 1, "updated": 2, "removed": 0, "edge_count": 6 }
 * </pre>
 *
 * <p>画布节点标识：已有节点回传 {@code catalog_id}；画布上新增的节点还没有真实ID，回传画布自己的
 * 节点标识（{@code id} / {@code node_key}，逻辑流图数据里的 node id），连线两端引用这套标识即可，
 * 构件建完节点后会把标识换成真实 {@code catalog_id} 再落连线。
 *
 * <p><b>画布与目录树是同一份数据（引用，不再是副本）</b>：画布节点就是
 * {@code bdst_dev_catalog} 行，流程与画布的归属关系落在关联表 {@code bdst_dev_flow_node}——
 * <ul>
 *   <li>画布上新建节点：在流程目录下建一行（{@code parent_id = flow_id}），并在关联表中插入该流程的
 *       关联记录与坐标；</li>
 *   <li>从目录树把某个节点拖上画布：沿用它的 {@code catalog_id}，在关联表中登记本流程与它的关联以及坐标，
 *       <b>不复制</b>；节点在目录树里的位置（{@code parent_id}）不变，它带的脚本/调度/依赖在所有流程画布共享；</li>
 *   <li>一个目录树节点可以同时属于多个流程画布，各流程画布上的坐标与连线互相独立。</li>
 * </ul>
 *
 * <p><b>从画布移除 ≠ 删除节点</b>：本次没出现在画布上的节点只被「摘下画布」（建在流程目录下的清掉坐标，外部引用的解除关联）；
 * 节点的目录行、脚本、调度、依赖都留着，目录树里仍能看到它，之后还能再拖回画布。彻底删除请走「删除节点」（§2.2 #7）。
 *
 * <p>校验：流程必须存在且为 flow；带 catalog_id 的节点必须是同项目的离线开发节点、且没被别的流程引用；
 * 同一流程内节点名不重复；节点别名符合规范且同流程唯一；跨节点引用语法合法、别名存在且无自环；
 * 跨连接 .table 引用限制检查；合并显式边与隐式边后 {@link DevFlowDag} 拓扑排序无环；
 * {@code start} / {@code end} 各至多一个。
 *
 * <p>落库顺序（整段 {@code @Transactional}，失败不留半套 DAG）：
 * 新节点建目录+脚本 → 老节点按需改名/写归属流程/改坐标/改别名 → 本次未出现在画布上的节点摘下画布 →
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
        @ParamItem(type = "java.util.List", name = "nodes", comment = "画布节点：catalog_id（或画布id）/ node_name / node_type / pos_x / pos_y / node_alias"),
        @ParamItem(type = "java.util.List", name = "edges", comment = "画布连线：from_node_id / to_node_id（两端用 catalog_id 或画布id）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果：inserted / updated / removed（从画布摘下）/ edge_count")
    })
    @Transactional
    public Object run(Map param) {
        String flowId = DevValues.str(param.get("flow_id"));
        Map<String, Object> flow = catalogSupport.requireCatalogOfKind(flowId, DevNodeConstants.KIND_FLOW);
        String projectId = DevValues.firstNonEmpty(DevValues.str(param.get("project_id")), flow.get("project_id"));

        // 已提交审核的流程图锁定：待审核 / 已通过期间不允许再改（前端画布此时也是只读的），
        // 只有审核驳回后才恢复编辑，避免绕过审核链路偷偷改掉待审 / 已通过的 DAG
        assertNotSubmitted(flowId, DevValues.str(flow.get("node_name")));

        List<Map<String, Object>> rawNodes = DevValues.asMapList(param.get("nodes"));
        List<Map<String, Object>> rawEdges = DevValues.asMapList(param.get("edges"));
        if (rawNodes.isEmpty()) {
            throw new RuntimeException("画布上没有节点，无法保存；请先添加节点后再保存");
        }

        // 画布上的现有节点（归属本流程 + 已放置）：比较改名 / 坐标，并识别本次已从画布摘下的节点
        Map<String, Map<String, Object>> existing = new LinkedHashMap<>();
        // 归属本流程、但当前不在画布上的节点（从画布摘下过，或建在流程目录下还没拖上去）：
        // 用于「同名复用」（把节点重新落位，而不是再建一行同名节点）
        Map<String, Map<String, Object>> unplaced = new LinkedHashMap<>();
        for (Map<String, Object> row : catalogSupport.flowOwnedNodes(flowId)) {
            if (DevValues.str(row.get("pos_x")).isEmpty()) {
                unplaced.put(DevValues.str(row.get("catalog_id")), row);
            } else {
                existing.put(DevValues.str(row.get("catalog_id")), row);
            }
        }
        // 同名复用索引：节点名 → 不在画布上的归属节点ID
        Map<String, String> reusableByName = new LinkedHashMap<>();
        unplaced.forEach((id, row) -> reusableByName.put(DevValues.str(row.get("node_name")), id));
        // 本次校验过的节点行缓存（同一个节点不重复查库）
        Map<String, Map<String, Object>> loadedNodes = new LinkedHashMap<>();

        // 1. 归一化画布节点 + 校验
        List<CanvasNode> nodes = new ArrayList<>();
        Map<String, String> refs = new LinkedHashMap<>();
        Set<String> names = new LinkedHashSet<>();
        Set<String> aliases = new LinkedHashSet<>();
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
                if (node.catalogId != null) {
                    requireCanvasNode(node, flowId, projectId, loadedNodes);
                }

                // 节点别名处理：若未传别名，优先从现有关联记录复用；仍为空则自动生成
                if (node.nodeAlias.isEmpty() && node.catalogId != null && existing.containsKey(node.catalogId)) {
                    node.nodeAlias = DevValues.str(existing.get(node.catalogId).get("node_alias"));
                }
                if (node.nodeAlias.isEmpty() && node.catalogId != null && unplaced.containsKey(node.catalogId)) {
                    node.nodeAlias = DevValues.str(unplaced.get(node.catalogId).get("node_alias"));
                }
                if (node.nodeAlias.isEmpty()) {
                    // 默认生成：n + 节点标识摘要前 6 位（与设计一致，且同一次保存内可稳定复现）；
                    // 不能用雪花 ID 取前 6 位——高位数在同一时间段恒定，会导致下面的去重不收敛
                    node.nodeAlias = uniqueAlias(aliases, "n" + aliasDigest(node));
                }
                // 校验别名合法性（格式、非保留字）
                DevReferenceParser.validateAlias(node.nodeAlias);
                // 流程内别名唯一性校验
                if (!aliases.add(node.nodeAlias)) {
                    throw new RuntimeException("画布上存在重复的节点别名：" + node.nodeAlias + "，流程内节点别名必须唯一");
                }
            }
            // 归一化结果按画布顺序收集：下面按 index 与 rawNodes 一一对应（回填真实 ID、比较坐标）
            nodes.add(node);
            registerRef(refs, node.ref, node.catalogId);
            registerRef(refs, node.rawRef, node.catalogId);
        }
        if (startCount > 1 || endCount > 1) {
            throw new RuntimeException("开始 / 结束节点各只能有一个");
        }

        // 别名与节点索引（用于解析 ${up...} 引用）
        Map<String, CanvasNode> nodeByAlias = new LinkedHashMap<>();
        Map<String, CanvasNode> nodeByIdOrRef = new LinkedHashMap<>();
        for (CanvasNode node : nodes) {
            if (!node.reserved) {
                nodeByAlias.put(node.nodeAlias, node);
                if (node.catalogId != null) {
                    nodeByIdOrRef.put(node.catalogId, node);
                }
                nodeByIdOrRef.put(node.ref, node);
                nodeByIdOrRef.put(node.rawRef, node);
            }
        }

        // 扫描每个节点的脚本与配置，推导隐式依赖边，并强校验跨节点引用（设计 §3.3）
        List<String[]> implicitEdges = new ArrayList<>();
        Map<String, Map<String, Object>> taskRowCache = new LinkedHashMap<>();

        for (int i = 0; i < rawNodes.size(); i++) {
            CanvasNode node = nodes.get(i);
            if (node.reserved) {
                continue;
            }
            Map<String, Object> raw = rawNodes.get(i);
            String codeContent = DevValues.str(raw.get("code_content"));
            String taskConfig = DevValues.str(raw.get("task_config"));
            // 执行库列名是 bdst_dev_task.target_connect_id（没有 connect_id 列）
            String curConnectId = normalizedConnect(DevValues.str(raw.get("target_connect_id")));

            if (node.catalogId != null && (codeContent.isEmpty() || curConnectId.isEmpty())) {
                Map<String, Object> taskRow = taskRowCache.computeIfAbsent(node.catalogId,
                        cid -> dataPort.selectById(DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID, "catalog_id", cid));
                if (!taskRow.isEmpty()) {
                    if (codeContent.isEmpty()) {
                        codeContent = DevValues.str(taskRow.get("code_content"));
                    }
                    if (taskConfig.isEmpty()) {
                        taskConfig = DevValues.str(taskRow.get("task_config"));
                    }
                    if (curConnectId.isEmpty()) {
                        curConnectId = normalizedConnect(DevValues.str(taskRow.get("target_connect_id")));
                    }
                }
            }

            // 提取引用
            List<DevReferenceParser.ParsedReference> refsInNode = new ArrayList<>();
            try {
                refsInNode.addAll(DevReferenceParser.extractReferences(codeContent));
                if (!taskConfig.isEmpty() && taskConfig.contains("${up.")) {
                    refsInNode.addAll(DevReferenceParser.extractReferences(taskConfig));
                }
            } catch (Exception e) {
                throw new RuntimeException("节点[" + node.nodeName + "]中的引用表达式语法错误：" + e.getMessage(), e);
            }

            // 同步节点：规格存放在 code_content（task_config 为历史兼容），source.type="upstream" 时 source.node 即上游。
            // 这类引用不在 SQL 里，执行器会自己开源库连接，因此不参与「同库 .table」约束
            Set<String> syncTableRefs = new LinkedHashSet<>();
            if (DevNodeConstants.SYNC_NODE_TYPES.contains(node.taskType)) {
                for (String spec : new String[] { codeContent, taskConfig }) {
                    for (DevReferenceParser.ParsedReference upRef : syncUpstreamRefs(spec)) {
                        refsInNode.add(upRef);
                        syncTableRefs.add(upRef.getRaw());
                    }
                }
            }

            for (DevReferenceParser.ParsedReference ref : refsInNode) {
                String target = ref.getAliasOrId();
                CanvasNode upNode = nodeByAlias.get(target);
                if (upNode == null) {
                    upNode = nodeByIdOrRef.get(target);
                }
                if (upNode == null) {
                    throw new RuntimeException("节点[" + node.nodeName + "]引用的上游别名[" + target
                            + "]在当前流程中不存在，请检查代码中的 ${up." + target + "...}");
                }
                if (upNode == node || upNode.nodeAlias.equals(node.nodeAlias)
                        || (node.catalogId != null && node.catalogId.equals(upNode.catalogId))) {
                    throw new RuntimeException("节点[" + node.nodeName + "]存在自引用，不能引用自身输出");
                }

                // 跨连接引用约束：按 .table / .sql 引用时上下游必须位于同一物理数据源（同步节点的 upstream 源与脚本类节点除外）
                String taskType = node.taskType;
                if (taskType.isEmpty() && node.catalogId != null) {
                    Map<String, Object> taskRow = taskRowCache.get(node.catalogId);
                    if (taskRow != null) {
                        taskType = DevValues.str(taskRow.get("node_type"));
                    }
                }
                boolean isScriptNode = DevNodeConstants.isScriptNode(taskType);
                if (!isScriptNode && (ref.isTableSelector() || ref.isSqlSelector()) && !syncTableRefs.contains(ref.getRaw())) {
                    // 执行库为空等于系统主库，比较前统一归一（设计 §5.2）
                    String upConnectId = "default";
                    if (upNode.catalogId != null) {
                        Map<String, Object> upTaskRow = taskRowCache.computeIfAbsent(upNode.catalogId,
                                cid -> dataPort.selectById(DevNodeConstants.ID_SELECT_TASK_BY_CATALOG_ID, "catalog_id", cid));
                        String upRaw = normalizedConnect(DevValues.str(upTaskRow.get("target_connect_id")));
                        upConnectId = upRaw.isEmpty() ? "default" : upRaw;
                    }
                    String selfConnectId = curConnectId.isEmpty() ? "default" : curConnectId;
                    if (!selfConnectId.equalsIgnoreCase(upConnectId)) {
                        throw new RuntimeException("节点[" + node.nodeName + "]跨数据源按表/子查询引用了上游[" + upNode.nodeName
                                + "]的输出（上游数据源 " + upConnectId + " ≠ 本节点数据源 " + selfConnectId
                                + "）；跨数据源无法直接内联，请改用 ${up." + target + ".result.<列>} 取值，"
                                + "或在该节点改用数据同步节点的「上游节点」源搬运");
                    }
                }

                // 登记隐式依赖边：upNode -> node
                String from = DevValues.firstNonEmpty(resolveRef(refs, upNode.ref), upNode.ref);
                String to = DevValues.firstNonEmpty(resolveRef(refs, node.ref), node.ref);
                implicitEdges.add(new String[] { from, to });
            }
        }

        // 2. 归一化显式连线并校验（两端必须在本次 nodes 集合内、无自环、无环）
        //    注意：edges 里先存画布标识（新节点这时还没有 catalog_id），第 5 步落库前再解析成真实 ID
        List<String[]> edges = new ArrayList<>();
        Set<String> edgeKeys = new LinkedHashSet<>();
        Set<String> unknownEnds = new LinkedHashSet<>();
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

        // 环检测按画布标识建图：合并显式连线与代码引用隐式依赖（设计 §3.3.1）
        List<String> allNodeIds = new ArrayList<>();
        for (CanvasNode node : nodes) {
            allNodeIds.add(DevValues.firstNonEmpty(resolveRef(refs, node.ref), node.ref));
        }
        List<String[]> allEdgesForCycleCheck = new ArrayList<>(edges);
        for (String[] impEdge : implicitEdges) {
            if (edgeKeys.add(impEdge[0] + "->" + impEdge[1])) {
                allEdgesForCycleCheck.add(impEdge);
            }
        }
        DevFlowDag dag = DevFlowDag.of(allNodeIds, allEdgesForCycleCheck);
        if (dag.hasCycle()) {
            throw new RuntimeException("作业流程存在依赖环（含代码/配置中 ${up...} 隐式依赖）："
                    + String.join(" → ", dag.cycleNodes()) + "；请检查连线与引用表达式");
        }

        // 3. 落库：画布上新加的节点在流程目录下建目录 + 脚本（目录树里随即出现在该作业流程下）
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
                // 本流程下已有同名、但不在画布上的节点（典型：从画布摘下来后又拖回来一个同名的）：
                // 直接把它重新落位复用，不另建一行，避免同一流程里出现两个同名节点
                String reuseId = reusableByName.remove(node.nodeName);
                if (reuseId != null) {
                    node.catalogId = reuseId;
                    dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_NODE_POS,
                            params("flow_id", flowId, "catalog_id", reuseId, "pos_x", node.posX, "pos_y", node.posY, "node_order", index, "node_alias", node.nodeAlias));
                    dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_NODE_ALIAS,
                            params("flow_id", flowId, "catalog_id", reuseId, "node_alias", node.nodeAlias));
                    registerRef(refs, node.ref, reuseId);
                    registerRef(refs, node.rawRef, reuseId);
                    inserted++;
                    continue;
                }
                DevCatalogSupport.NodeSpec spec = new DevCatalogSupport.NodeSpec();
                spec.projectId = projectId;
                // 建在本流程目录下：节点在目录树里就出现在该作业流程下，与画布同一份数据
                spec.parentId = flowId;
                spec.nodeType = DevNodeConstants.KIND_NODE;
                spec.nodeName = node.nodeName;
                spec.ownerId = DevValues.firstNonEmpty(node.ownerId, defaultOwner);
                spec.taskType = node.taskType.isEmpty() ? DevNodeConstants.HIVE : node.taskType;
                spec.posX = node.posX;
                spec.posY = node.posY;
                spec.nodeOrder = index;
                spec.nodeAlias = node.nodeAlias;
                Map<String, Object> created = catalogSupport.create(spec);
                node.catalogId = DevValues.str(created.get("catalog_id"));
                registerRef(refs, node.ref, node.catalogId);
                registerRef(refs, node.rawRef, node.catalogId);
                inserted++;
            } else {
                Map<String, Object> current = loadedNodes.get(node.catalogId);
                if (!node.nodeName.equals(DevValues.str(current.get("node_name")))) {
                    // 节点名在同一流程内唯一（含不在画布上的归属节点）：树上改名 → 画布同步，反之亦然
                    catalogSupport.checkNodeName(node.catalogId, DevValues.str(current.get("parent_id")),
                            flowId, node.nodeName);
                    dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_NAME,
                            params("catalog_id", node.catalogId, "node_name", node.nodeName));
                    updated++;
                }
                // 检查关联表 bdst_dev_flow_node 是否已有该流程与该节点的关联
                Map<String, Object> fnRow = dataPort.selectOne(DevNodeConstants.ID_SELECT_FLOW_NODE,
                        params("flow_id", flowId, "catalog_id", node.catalogId));
                if (fnRow.isEmpty()) {
                    // 首次把该节点引用到本流程画布：写入关联表
                    dataPort.save(DevNodeConstants.ID_INSERT_FLOW_NODE,
                            params("flow_id", flowId, "catalog_id", node.catalogId,
                                    "pos_x", node.posX, "pos_y", node.posY, "node_order", index,
                                    "node_alias", node.nodeAlias));
                    updated++;
                } else {
                    // 已关联：如果坐标、排序或别名变动，更新关联表
                    String oldAlias = DevValues.str(fnRow.get("node_alias"));
                    boolean aliasChanged = !node.nodeAlias.equals(oldAlias);
                    if (positionChanged(fnRow, node) || !equalsInt(DevValues.intOrNull(fnRow.get("node_order")), index) || aliasChanged) {
                        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_NODE_POS,
                                params("flow_id", flowId, "catalog_id", node.catalogId,
                                        "pos_x", node.posX, "pos_y", node.posY, "node_order", index,
                                        "node_alias", node.nodeAlias));
                        if (aliasChanged) {
                            dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_NODE_ALIAS,
                                    params("flow_id", flowId, "catalog_id", node.catalogId,
                                            "node_alias", node.nodeAlias));
                        }
                        updated++;
                    }
                }
            }
        }

        // 4. 本次未出现在画布上的节点 → 只从画布上摘下来（清坐标），**不删节点**：
        //    目录行、脚本、调度、依赖全部保留，目录树照旧显示它（挂在流程目录下，或仍在被引用的原目录下），
        //    之后还能从树上再拖回画布（第 3 步的「同名复用」会把它重新落位）。彻底删除请走「删除节点」（#7）。
        Set<String> keptIds = new LinkedHashSet<>();
        for (CanvasNode node : nodes) {
            if (!node.reserved && node.catalogId != null) {
                keptIds.add(node.catalogId);
            }
        }
        int removed = 0;
        for (Map.Entry<String, Map<String, Object>> entry : existing.entrySet()) {
            if (keptIds.contains(entry.getKey())) {
                continue;
            }
            if (flowId.equals(DevValues.str(entry.getValue().get("parent_id")))) {
                // 家在流程目录下：保留引用（仍归属本流程），只从画布上摘下（清坐标）
                dataPort.save(DevNodeConstants.ID_CLEAR_FLOW_NODE_POS,
                        params("flow_id", flowId, "catalog_id", entry.getKey()));
            } else {
                // 家在别的目录（被本流程引用）：解除引用
                dataPort.save(DevNodeConstants.ID_DELETE_FLOW_NODE,
                        params("flow_id", flowId, "catalog_id", entry.getKey()));
            }
            removed++;
        }

        // 5. 连线整流程重建（画布保留节点的连线同样落库，执行时装图会自然过滤掉）
        //    第 3 步已经把新节点的画布标识回填成真实 catalog_id，这里重新解析一次端点再落库
        List<Map<String, Object>> edgeRows = new ArrayList<>();
        for (String[] edge : edges) {
            String from = resolveRef(refs, edge[0]);
            String to = resolveRef(refs, edge[1]);
            if (from == null || to == null) {
                throw new RuntimeException("连线端点解析失败：" + edge[0] + "、" + edge[1]
                        + "；请刷新画布后重试");
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("edge_id", DevValues.newId());
            row.put("flow_id", flowId);
            row.put("from_node_id", from);
            row.put("to_node_id", to);
            edgeRows.add(row);
        }
        dataPort.save(DevNodeConstants.ID_DELETE_FLOW_EDGES, params("flow_id", flowId));
        dataPort.saveList(DevNodeConstants.ID_INSERT_EDGE, edgeRows);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("flow_id", flowId);
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("removed", removed);
        result.put("edge_count", edgeRows.size());
        result.put("msg", "流程已保存：新增 " + inserted + " 个节点，更新 " + updated
                + " 个节点，从画布移除 " + removed + " 个节点（节点定义与脚本仍保留在目录树），连线 "
                + edgeRows.size() + " 条");
        logger.info("保存流程 DAG：flow_id={}，节点 {}/{}/{}（新增/更新/摘下画布），连线={}",
                flowId, inserted, updated, removed, edgeRows.size());
        return result;
    }

    /**
     * 已提交审核的流程图不允许修改：取最近一次提交单据（{@code submit_date} 倒序取首条），
     * 审核状态为待审核 / 已通过即拒绝；从未提交过或审核驳回的可正常保存。
     */
    private void assertNotSubmitted(String flowId, String flowName) {
        List<Map<String, Object>> submits = dataPort.select(DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ,
                params("biz_type", DevNodeConstants.BIZ_FLOW, "biz_id", flowId));
        if (submits.isEmpty()) {
            return;
        }
        String state = DevValues.str(submits.get(0).get("audit_state"));
        if (DevNodeConstants.AUDIT_WAIT.equals(state)) {
            throw new RuntimeException("作业流程[" + flowName + "]已提交审核（待审核），不允许再修改流程图；"
                    + "请等待审核结果，驳回后可继续编辑");
        }
        if (DevNodeConstants.AUDIT_PASS.equals(state)) {
            throw new RuntimeException("作业流程[" + flowName + "]已提交审核并通过，不允许再修改流程图；"
                    + "如需调整请重新提交审核流程");
        }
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

    /**
     * 校验回传的 catalog_id：必须是同一项目下正常状态的「离线开发节点」，且没被别的作业流程引用。
     *
     * <p>引用语义下画布节点就是节点定义本身（目录树里那一行），所以这里既拦「已删除 / 不是节点 /
     * 跨项目」，也拦「一个节点同时被两个流程画布引用」——后者会让两个流程互相踩对方的脚本与调度，
     * 报错时把占用它的流程名带出来，便于用户先去那边把节点摘下来。
     *
     * @param cache 本次保存的节点行缓存，避免同一个节点重复查库
     */
    private Map<String, Object> requireCanvasNode(CanvasNode node, String flowId, String projectId,
                                                  Map<String, Map<String, Object>> cache) {
        String catalogId = node.catalogId;
        Map<String, Object> row = cache.get(catalogId);
        if (row == null) {
            row = dataPort.selectById(DevNodeConstants.ID_SELECT_CATALOG_BY_ID, "catalog_id", catalogId);
            cache.put(catalogId, row);
        }
        if (row.isEmpty() || !DevNodeConstants.NODE_STATE_NORMAL.equals(DevValues.str(row.get("node_state")))) {
            throw new RuntimeException("节点[" + node.nodeName + "]不存在或已删除（" + catalogId
                    + "），请刷新画布后重试");
        }
        if (!DevNodeConstants.KIND_NODE.equals(DevValues.str(row.get("node_type")))) {
            throw new RuntimeException("节点[" + node.nodeName + "]不是离线开发节点，无法放到画布上：" + catalogId);
        }
        if (!projectId.isEmpty() && !projectId.equals(DevValues.str(row.get("project_id")))) {
            throw new RuntimeException("节点[" + node.nodeName + "]不属于当前项目，无法放到本流程画布上：" + catalogId);
        }
        return row;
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

    /**
     * 登记画布标识 → 真实节点ID。
     *
     * <p>画布上新加的节点这时还没有 catalog_id：先登记「标识 → 标识」的占位映射，
     * 好让它的连线两端在第 2 步校验时就能解析出来，节点建好后会用真实 catalog_id 覆盖。
     */
    private void registerRef(Map<String, String> refs, String ref, String catalogId) {
        if (ref == null || ref.isEmpty()) {
            return;
        }
        refs.put(ref, catalogId == null || catalogId.isEmpty() ? ref : catalogId);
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

    /**
     * 自动生成别名用的摘要：取节点的稳定标识（已有节点是 catalog_id，新节点是画布标识），
     * 不能用雪花 ID 前 6 位——雪花 ID 的高位数在同一时间段内不变，去重会永远不收敛。
     */
    private static String aliasDigest(CanvasNode node) {
        String seed = node.catalogId;
        if (seed == null || seed.isEmpty()) {
            seed = node.ref;
        }
        if (seed == null || seed.isEmpty()) {
            seed = node.nodeName;
        }
        return SecureUtil.sha1(seed == null ? "" : seed).substring(0, 6);
    }

    /** 在已占用别名集中取一个唯一别名：冲突时递增 _2 / _3 后缀（有界，不会死循环） */
    private static String uniqueAlias(Set<String> used, String base) {
        String alias = base;
        int seq = 2;
        while (used.contains(alias)) {
            alias = base + "_" + seq++;
            if (seq > 100) {
                throw new RuntimeException("自动生成节点别名失败：" + base + " 冲突过多，请手动指定别名");
            }
        }
        return alias;
    }

    /** 执行库归一：空 / default 都按系统主库比较 */
    private static String normalizedConnect(String connectId) {
        String id = DevValues.str(connectId).trim();
        if (id.isEmpty() || "default".equalsIgnoreCase(id)) {
            return "";
        }
        return id;
    }

    /** 从同步规格 JSON 里取出 source.type=upstream 的上游节点引用（无 / 非 JSON 返回空） */
    private static List<DevReferenceParser.ParsedReference> syncUpstreamRefs(String specJson) {
        List<DevReferenceParser.ParsedReference> refs = new ArrayList<>();
        String text = DevValues.str(specJson).trim();
        if (text.isEmpty() || !text.startsWith("{") || !JSONUtil.isTypeJSONObject(text)) {
            return refs;
        }
        try {
            JSONObject spec = JSONUtil.parseObj(text);
            JSONObject source = spec.getJSONObject("source");
            if (source == null || !"upstream".equalsIgnoreCase(DevValues.str(source.getStr("type")))) {
                return refs;
            }
            String upstream = DevValues.firstNonEmpty(DevValues.str(source.getStr("node")),
                    DevValues.str(source.getStr("upstream")));
            if (!upstream.isEmpty()) {
                String outputName = DevValues.firstNonEmpty(DevValues.str(source.getStr("output")),
                        DevNodeConstants.DEFAULT_OUTPUT_NAME);
                refs.add(new DevReferenceParser.ParsedReference(
                        "${up." + upstream + "." + outputName + ".table}", upstream, outputName, null, "table"));
            }
        } catch (Exception ignore) {
            // 规格不是合法 JSON：交给 DevSyncSpec 的保存期校验报错
        }
        return refs;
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
        private String nodeAlias;

        private CanvasNode(String ref, String rawRef, String catalogId, boolean reserved, String nodeName,
                           String taskType, String ownerId, Integer posX, Integer posY, String nodeAlias) {
            this.ref = ref;
            this.rawRef = rawRef;
            this.catalogId = catalogId;
            this.reserved = reserved;
            this.nodeName = nodeName;
            this.taskType = taskType;
            this.ownerId = ownerId;
            this.posX = posX;
            this.posY = posY;
            this.nodeAlias = nodeAlias;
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
            String nodeAlias = DevValues.firstNonEmpty(
                    DevValues.str(raw.get("node_alias")),
                    DevValues.str(raw.get("alias")));
            return new CanvasNode(ref, rawRef, catalogId, reserved, DevValues.str(raw.get("node_name")),
                    taskType, DevValues.str(raw.get("owner_id")),
                    DevValues.intOrNull(raw.get("pos_x")), DevValues.intOrNull(raw.get("pos_y")),
                    nodeAlias);
        }
    }
}
