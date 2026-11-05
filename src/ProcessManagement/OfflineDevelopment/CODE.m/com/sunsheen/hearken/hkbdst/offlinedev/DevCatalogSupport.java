package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;

/**
 * 离线开发目录树公共支撑：新增节点（含节点配置）、同级重名校验、上级校验、责任人校验、递归级联删除。
 *
 * <p>「新建节点」（#5）与「保存 DAG」（#8，画布上新增的节点）都要建目录行 + 节点配置行，
 * 「删除节点」（#7）与「保存 DAG」（画布上被删掉的节点）都要级联清理，两处口径必须一致，
 * 所以收敛到这里，避免两个构件各写一套导致树与脚本表对不上。
 *
 * <p>级联删除为<b>软删目录 + 物理删脚本/连线</b>（设计 §2.2 #7）：目录行保留（运行历史可追溯），
 * 脚本与连线不保留。
 */
@Service("DevCatalogSupport")
public class DevCatalogSupport {

    private static final Logger logger = LoggerFactory.getLogger(DevCatalogSupport.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevHiveDdlProperties hiveDdlProperties;

    /** 新建节点入参（字段名与页面弹窗、接口契约一致） */
    public static class NodeSpec {
        public String projectId;
        public String parentId;
        public String nodeType;
        public String nodeName;
        public String ownerId;
        public String memo;
        /** node_type=node 时的 8 种节点类型（hive / sparksql / ... / shell） */
        public String taskType;
        public Integer nodeOrder;
        public Integer posX;
        public Integer posY;
        public String codeContent;
    }

    // ==================== 校验 ====================

    /** 项目必须存在且为正常状态 */
    public Map<String, Object> requireProject(String projectId) {
        String id = DevValues.str(projectId);
        if (id.isEmpty()) {
            throw new RuntimeException("参数 project_id 必传");
        }
        Map<String, Object> project = dataPort.selectById(DevNodeConstants.ID_SELECT_PROJECT, "project_id", id);
        // selectProject 是列表映射，带上分页参数时也取得到；查不到说明项目不存在或已停用
        if (project.isEmpty()) {
            throw new RuntimeException("项目不存在或已停用：" + id);
        }
        return project;
    }

    /**
     * 上级节点校验：{@code parent_id} 为空或 {@code 0} 表示挂在项目根下；
     * 其余情况上级必须是<b>同项目内的目录（folder）或作业流程（flow）</b>——目录与作业流程下均可再挂目录 / 离线开发节点。
     */
    public Map<String, Object> requireParent(String projectId, String parentId) {
        String parent = DevValues.str(parentId);
        if (parent.isEmpty() || "0".equals(parent)) {
            return DevValues.emptyMap();
        }
        Map<String, Object> row = dataPort.selectById(DevNodeConstants.ID_SELECT_CATALOG_BY_ID, "catalog_id", parent);
        if (row.isEmpty() || !DevNodeConstants.NODE_STATE_NORMAL.equals(DevValues.str(row.get("node_state")))) {
            throw new RuntimeException("上级节点不存在或已删除：" + parent);
        }
        String parentKind = DevValues.str(row.get("node_type"));
        if (!DevNodeConstants.KIND_FOLDER.equals(parentKind)
                && !DevNodeConstants.KIND_FLOW.equals(parentKind)) {
            throw new RuntimeException("上级节点只能是项目根、目录或作业流程，当前上级是["
                    + row.get("node_name") + "]（" + parentKind + "）");
        }
        String rowProject = DevValues.str(row.get("project_id"));
        if (!DevValues.str(projectId).isEmpty() && !rowProject.isEmpty()
                && !rowProject.equals(DevValues.str(projectId))) {
            throw new RuntimeException("上级节点不属于当前项目，无法挂接：" + parent);
        }
        return row;
    }

    /** 同级重名校验（重命名时用 catalogId 排除自身） */
    public void checkSiblingName(String parentId, String nodeName, String excludeCatalogId) {
        String parent = DevValues.str(parentId);
        if (parent.isEmpty()) {
            parent = "0";
        }
        Map<String, Object> param = new HashMap<>();
        param.put("parent_id", parent);
        param.put("node_name", DevValues.str(nodeName));
        param.put("catalog_id", DevValues.str(excludeCatalogId));
        int count = dataPort.count(DevNodeConstants.ID_SELECT_CATALOG_NAME_COUNT, param, "name_count");
        if (count > 0) {
            throw new RuntimeException("同一目录下已存在同名节点：" + DevValues.str(nodeName));
        }
    }

    /** 节点名称校验 */
    public String requireNodeName(String nodeName) {
        String name = DevValues.str(nodeName);
        if (name.isEmpty()) {
            throw new RuntimeException("参数 node_name 必传");
        }
        if (name.length() > 200) {
            throw new RuntimeException("节点名称过长（最多 200 个字符）：" + name);
        }
        return name;
    }

    /** 责任人校验（Q9：只收 account，姓名一律 join 展示） */
    public String requireOwner(String ownerId) {
        String account = DevValues.str(ownerId);
        if (account.isEmpty()) {
            throw new RuntimeException("参数 owner_id 必传（存用户 account）");
        }
        Map<String, Object> user = dataPort.selectById(DevNodeConstants.ID_SELECT_USER_BY_ACCOUNT, "account", account);
        if (user.isEmpty()) {
            throw new RuntimeException("责任人不存在或已停用：" + account);
        }
        return account;
    }

    /** 节点类型校验（bdst_dev_task.node_type 的 8 种） */
    public String requireTaskType(String taskType) {
        String type = DevValues.str(taskType);
        if (type.isEmpty()) {
            throw new RuntimeException("参数 task_type 必传（hive / sparksql / pyspark / python / hiveddl / sync / unstructured / shell）");
        }
        if (!DevNodeConstants.TASK_NODE_TYPES.contains(type)) {
            throw new RuntimeException("节点类型不合法：" + type + "，仅支持 "
                    + String.join(" / ", DevNodeConstants.TASK_NODE_TYPES));
        }
        return type;
    }

    /** 目录树节点类型校验（folder / flow / node） */
    public String requireKind(String nodeType) {
        String kind = DevValues.str(nodeType);
        if (!DevNodeConstants.KIND_FOLDER.equals(kind) && !DevNodeConstants.KIND_FLOW.equals(kind)
                && !DevNodeConstants.KIND_NODE.equals(kind)) {
            throw new RuntimeException("节点类型不合法：" + kind + "，仅支持 folder / flow / node");
        }
        return kind;
    }

    /** 取节点详情（不存在或已删除时报错） */
    public Map<String, Object> requireCatalog(String catalogId) {
        String id = DevValues.str(catalogId);
        if (id.isEmpty()) {
            throw new RuntimeException("参数 catalog_id 必传");
        }
        Map<String, Object> row = dataPort.selectById(DevNodeConstants.ID_SELECT_CATALOG_BY_ID, "catalog_id", id);
        if (row.isEmpty() || !DevNodeConstants.NODE_STATE_NORMAL.equals(DevValues.str(row.get("node_state")))) {
            throw new RuntimeException("节点不存在或已删除：" + id);
        }
        return row;
    }

    /** 取节点详情，并要求是指定类型（如 flow） */
    public Map<String, Object> requireCatalogOfKind(String catalogId, String kind) {
        Map<String, Object> row = requireCatalog(catalogId);
        if (!DevValues.str(kind).equals(DevValues.str(row.get("node_type")))) {
            throw new RuntimeException("[" + row.get("node_name") + "]不是" + kind + "节点，无法执行该操作");
        }
        return row;
    }

    /**
     * 当前登录用户 account（构件跑在请求线程里时可用）。
     *
     * <p>定时调度 / 异步执行线程没有请求上下文，这里返回空串，由调用方回落到其它责任人来源。
     */
    public String currentAccount() {
        try {
            SysUser user = ServiceContexts.getSystemAdapter().getCurrentUser();
            return user == null ? "" : DevValues.str(user.getAccount());
        } catch (Exception e) {
            logger.debug("当前上下文没有登录用户：{}", e.getMessage());
            return "";
        }
    }

    // ==================== 新增 ====================

    /**
     * 新增目录 / 流程 / 节点：先建 {@code bdst_dev_catalog} 一行，节点类型为 node 时再建
     * {@code bdst_dev_task} 一行（{@code release_state='10'} 未发布，脚本内容留空由脚本编辑器补）。
     *
     * <p>{@code task_id} 与 {@code catalog_id} 同值（表设计里 {@code bdst_dev_task.task_id} =
     * {@code bdst_dev_catalog.catalog_id}），由构件生成后传参，避免同一次请求里两次生成不一致。
     */
    public Map<String, Object> create(NodeSpec spec) {
        Map<String, Object> project = requireProject(spec.projectId);
        Map<String, Object> parentRow = requireParent(spec.projectId, spec.parentId);
        String nodeName = requireNodeName(spec.nodeName);
        String kind = requireKind(spec.nodeType);
        String parent = DevValues.str(spec.parentId);
        if (parent.isEmpty()) {
            parent = "0";
        }
        checkSiblingName(parent, nodeName, null);

        boolean withTask = DevNodeConstants.KIND_NODE.equals(kind);
        String taskType = withTask ? requireTaskType(spec.taskType) : null;
        String owner = DevValues.str(spec.ownerId).isEmpty() ? DevValues.str(project.get("owner_id")) : spec.ownerId;
        owner = requireOwner(owner);

        String catalogId = DevValues.newId();
        Map<String, Object> catalogRow = new LinkedHashMap<>();
        catalogRow.put("catalog_id", catalogId);
        catalogRow.put("project_id", DevValues.str(spec.projectId));
        catalogRow.put("parent_id", parent);
        catalogRow.put("node_type", kind);
        catalogRow.put("node_name", nodeName);
        catalogRow.put("node_order", spec.nodeOrder == null ? nextOrder(parent) : spec.nodeOrder);
        catalogRow.put("owner_id", owner);
        catalogRow.put("memo", DevValues.trimToNull(spec.memo));
        dataPort.save(DevNodeConstants.ID_INSERT_CATALOG, catalogRow);

        // 如果建在流程目录下，自动在 bdst_dev_flow_node 中创建关联记录
        if (DevNodeConstants.KIND_FLOW.equals(parentRow.get("node_type"))) {
            Map<String, Object> fnRow = new LinkedHashMap<>();
            fnRow.put("flow_id", parent);
            fnRow.put("catalog_id", catalogId);
            fnRow.put("pos_x", spec.posX);
            fnRow.put("pos_y", spec.posY);
            fnRow.put("node_order", catalogRow.get("node_order"));
            dataPort.save(DevNodeConstants.ID_INSERT_FLOW_NODE, fnRow);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("catalog_id", catalogId);
        if (withTask) {
            createTask(catalogId, DevValues.str(spec.projectId), taskType, spec.codeContent);
            result.put("task_id", catalogId);
        }
        logger.info("新建离线开发对象：catalog_id={}，类型={}，名称={}，上级={}，项目={}",
                catalogId, kind, nodeName, parent, spec.projectId);
        return result;
    }

    /** 新增节点配置（task_id = catalog_id，未发布状态；脚本留空，由脚本编辑器补） */
    public void createTask(String catalogId, String projectId, String taskType, String codeContent) {
        Map<String, Object> taskRow = new LinkedHashMap<>();
        taskRow.put("task_id", catalogId);
        taskRow.put("catalog_id", catalogId);
        taskRow.put("project_id", projectId);
        taskRow.put("node_type", taskType);
        taskRow.put("code_content", DevValues.trimToNull(codeContent));
        // Hive / HiveDDL 节点新建时就带上系统配置里的固定执行库
        if (DevNodeConstants.FIXED_CONNECT_NODE_TYPES.contains(taskType)) {
            taskRow.put("target_connect_id", hiveDdlProperties.getConnectId());
        }
        dataPort.save(DevNodeConstants.ID_INSERT_TASK, taskRow);
    }

    /** 同级排序号：取当前兄弟节点数（保证新节点排在最后） */
    private int nextOrder(String parentId) {
        return dataPort.selectListById(DevNodeConstants.ID_SELECT_CATALOG_CHILDREN, "parent_id", parentId).size();
    }

    // ==================== 流程归属（画布引用） ====================

    /**
     * 作业流程归属的全部节点：画布上的 + 已从画布摘下但仍在流程里的。
     *
     * <p><b>「流程的节点」口径 = {@code bdst_dev_catalog.flow_id = flowId}</b>：引用语义下节点在目录树里的
     * 位置由 {@code parent_id} 决定（可能仍挂在原目录下、被本流程引用），所以不能再按 {@code parent_id}
     * 找流程成员——那样会漏掉被引用的节点，又会把流程目录下不归属本流程的行算进来。
     */
    public List<Map<String, Object>> flowOwnedNodes(String flowId) {
        return dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_OWNED_NODES, "flow_id",
                DevValues.str(flowId));
    }

    /** 取目录行（不存在或已删除时返回空 Map：给「只做提示」的场景用，不报错） */
    public Map<String, Object> findCatalog(String catalogId) {
        String id = DevValues.str(catalogId);
        if (id.isEmpty()) {
            return DevValues.emptyMap();
        }
        return dataPort.selectById(DevNodeConstants.ID_SELECT_CATALOG_BY_ID, "catalog_id", id);
    }

    /** 流程名（拿到空名或查不到时退回ID，仅用于报错 / 提示文案） */
    public String flowName(String flowId) {
        String name = DevValues.str(findCatalog(flowId).get("node_name"));
        return name.isEmpty() ? DevValues.str(flowId) : name;
    }

    /**
     * 节点重名校验：同一上级目录下不能重名，同一作业流程内也不能重名。
     *
     * <p>引用语义下这是两件事：节点可能挂在目录 A 下却被流程 Y 的画布引用，画布上看到的是
     * 「同一流程内的节点」，所以流程内必须唯一，否则画布上会出现两个同名节点。
     *
     * @param catalogId 重命名时排除自身（新建时传空）
     * @param parentId  节点所在的上级（目录 / 流程）
     * @param flowId    节点归属的流程（可为空：独立节点定义只看上级目录）
     */
    public void checkNodeName(String catalogId, String parentId, String flowId, String nodeName) {
        checkSiblingName(parentId, nodeName, catalogId);
        String flow = DevValues.str(flowId);
        if (flow.isEmpty()) {
            return;
        }
        for (Map<String, Object> row : flowOwnedNodes(flow)) {
            if (DevValues.str(catalogId).equals(DevValues.str(row.get("catalog_id")))) {
                continue;
            }
            if (DevValues.str(nodeName).equals(DevValues.str(row.get("node_name")))) {
                throw new RuntimeException("作业流程[" + flowName(flow) + "]下已存在同名节点："
                        + DevValues.str(nodeName) + "；同一流程内节点名称不能重复");
            }
        }
    }

    /**
     * 节点使用情况：某个「离线开发节点」被哪个作业流程引用（删除前的提示用）。
     *
     * <p>引用语义：画布节点就是节点定义本身（{@code bdst_dev_catalog.flow_id} = 归属流程），
     * 所以「被谁使用」= 它归属的流程；返回空列表表示它没有上任何流程画布（普通目录下的独立定义）。
     *
     * @param catalogId 被查的节点定义ID
     * @param projectId 限定项目（空则不限定）
     */
    public List<Map<String, Object>> nodeUsage(String catalogId, String projectId) {
        Map<String, Object> param = new HashMap<>();
        param.put("catalog_id", DevValues.str(catalogId));
        param.put("project_id", DevValues.str(projectId));
        return dataPort.select(DevNodeConstants.ID_SELECT_NODE_USAGE, param);
    }

    // ==================== 级联删除 ====================

    /** 子树（含自身），按父→子顺序返回，只含未删除节点 */
    public List<Map<String, Object>> subtree(String rootCatalogId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> root = dataPort.selectById(DevNodeConstants.ID_SELECT_CATALOG_BY_ID,
                "catalog_id", DevValues.str(rootCatalogId));
        if (root.isEmpty()) {
            return rows;
        }
        rows.add(root);
        Deque<String> queue = new ArrayDeque<>();
        queue.add(DevValues.str(root.get("catalog_id")));
        while (!queue.isEmpty()) {
            String parentId = queue.poll();
            for (Map<String, Object> child : dataPort.selectListById(
                    DevNodeConstants.ID_SELECT_CATALOG_CHILDREN, "parent_id", parentId)) {
                rows.add(child);
                queue.add(DevValues.str(child.get("catalog_id")));
            }
        }
        return rows;
    }

    /**
     * 删除保护：{@code force=false} 时
     * <ol>
     *   <li>子树内任一流存在 waiting / running 的执行实例 → 拒绝（「流程正在运行，无法删除」）；</li>
     *   <li>子树内任务已发布（{@code release_state='20'}）→ 拒绝（需先下线；本期不做下线，只能先在审核链路外收回发布状态）。</li>
     * </ol>
     */
    public void assertDeletable(List<Map<String, Object>> subtree, boolean force) {
        if (force) {
            return;
        }
        List<String> runningNames = new ArrayList<>();
        List<String> publishedNames = new ArrayList<>();
        List<String> submittedNames = new ArrayList<>();
        for (Map<String, Object> row : subtree) {
            String kind = DevValues.str(row.get("node_type"));
            String name = DevValues.str(row.get("node_name"));
            if (DevNodeConstants.KIND_FLOW.equals(kind)) {
                List<Map<String, Object>> running = dataPort.selectListById(
                        DevNodeConstants.ID_SELECT_RUNNING_FLOW_RUN_BY_FLOW, "flow_id", DevValues.str(row.get("catalog_id")));
                if (!running.isEmpty()) {
                    runningNames.add(name);
                }
                if (!publishedTaskNames(row).isEmpty()) {
                    publishedNames.add(name);
                }
                // 已提交审核的作业流程不允许删除
                List<Map<String, Object>> submits = dataPort.select(DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ,
                        java.util.Map.of("biz_type", DevNodeConstants.BIZ_FLOW, "biz_id", DevValues.str(row.get("catalog_id"))));
                if (!submits.isEmpty()) {
                    String auditState = DevValues.str(submits.get(0).get("audit_state"));
                    if (DevNodeConstants.AUDIT_WAIT.equals(auditState) || DevNodeConstants.AUDIT_PASS.equals(auditState)) {
                        submittedNames.add(name);
                    }
                }
            } else if (DevNodeConstants.KIND_NODE.equals(kind)
                    && DevNodeConstants.RELEASE_PUBLISHED.equals(DevValues.str(row.get("release_state")))) {
                publishedNames.add(name);
            }
        }
        if (!runningNames.isEmpty()) {
            throw new RuntimeException("流程[" + String.join("、", runningNames) + "]正在运行，无法删除；请等待执行结束或终止后再删");
        }
        if (!submittedNames.isEmpty()) {
            throw new RuntimeException("作业流程[" + String.join("、", submittedNames) + "]已提交审核，无法删除");
        }
        if (!publishedNames.isEmpty()) {
            throw new RuntimeException("[" + String.join("、", publishedNames)
                    + "]已发布，无法删除；请先收回发布状态（本期不提供下线功能）");
        }
    }

    /** 流程下已发布的任务名称（流程级删除保护用） */
    private List<String> publishedTaskNames(Map<String, Object> flowRow) {
        List<String> names = new ArrayList<>();
        // 口径同画布：本流程归属的节点（含已从画布摘下的），有已发布的就挡下流程级删除
        for (Map<String, Object> node : flowOwnedNodes(DevValues.str(flowRow.get("catalog_id")))) {
            if (DevNodeConstants.RELEASE_PUBLISHED.equals(DevValues.str(node.get("release_state")))) {
                names.add(DevValues.str(node.get("node_name")));
            }
        }
        return names;
    }

    /**
     * 级联删除：目录软删、节点配置与连线物理删，并清理 bdst_dev_flow_node 关联。
     *
     * @return {deleted_catalog, deleted_task, deleted_edge}
     */
    public Map<String, Object> cascadeDelete(List<Map<String, Object>> subtree) {
        int catalogCount = 0;
        int taskCount = 0;
        int edgeCount = 0;
        for (Map<String, Object> row : subtree) {
            String catalogId = DevValues.str(row.get("catalog_id"));
            String kind = DevValues.str(row.get("node_type"));
            dataPort.save(DevNodeConstants.ID_DELETE_CATALOG, single("catalog_id", catalogId));
            catalogCount++;
            if (!DevValues.str(row.get("task_id")).isEmpty()) {
                dataPort.save(DevNodeConstants.ID_DELETE_TASK, single("catalog_id", catalogId));
                taskCount++;
            }
            if (DevNodeConstants.KIND_FLOW.equals(kind)) {
                edgeCount += dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_EDGES, "flow_id", catalogId).size();
                dataPort.save(DevNodeConstants.ID_DELETE_FLOW_EDGES, single("flow_id", catalogId));
                dataPort.save(DevNodeConstants.ID_DELETE_FLOW_NODES_BY_FLOW, single("flow_id", catalogId));
                // 流程画布上的出入口坐标随流程删除，避免布局表留下孤儿行
                dataPort.save(DevNodeConstants.ID_DELETE_FLOW_LAYOUT, single("flow_id", catalogId));
            } else {
                edgeCount += dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_EDGES_BY_NODE, "catalog_id", catalogId).size();
                dataPort.save(DevNodeConstants.ID_DELETE_EDGES_BY_NODE_ID, single("node_id", catalogId));
                dataPort.save(DevNodeConstants.ID_DELETE_FLOW_NODES_BY_CATALOG, single("catalog_id", catalogId));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted_catalog", catalogCount);
        result.put("deleted_task", taskCount);
        result.put("deleted_edge", edgeCount);
        logger.info("级联删除离线开发对象：目录={}，脚本={}，连线={}", catalogCount, taskCount, edgeCount);
        return result;
    }



    /** 单键参数 Map */
    public static Map<String, Object> single(String key, Object value) {
        Map<String, Object> map = new HashMap<>();
        map.put(key, value);
        return map;
    }
}
