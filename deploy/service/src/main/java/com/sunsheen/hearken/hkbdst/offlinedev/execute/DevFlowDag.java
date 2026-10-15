package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 作业流程 DAG：Kahn 拓扑排序 + 分层 + 环检测。
 *
 * <p>「保存 DAG」（#8）用它拦住带环的图，「执行引擎」用它算分层并行（同层无依赖，可并发执行）。
 * 纯内存计算，不碰数据库，两个调用方口径完全一致。
 *
 * <p>约定：{@code edges} 的元素是长度为 2 的数组 {@code {from, to}}；端点不在 {@code nodeIds} 里的连线
 * 直接忽略（画布保留节点 start / end 不落库，执行时装图时会自然把它们过滤掉），自环由调用方校验后
 * 才进来，这里按「忽略」处理以免把 {} 的自环误判成环。
 */
public final class DevFlowDag {

    private final List<String> nodeIds;
    private final List<List<String>> levels;
    private final List<String> order;
    private final List<String> unresolved;

    private DevFlowDag(List<String> nodeIds, List<List<String>> levels, List<String> order,
                       List<String> unresolved) {
        this.nodeIds = nodeIds;
        this.levels = levels;
        this.order = order;
        this.unresolved = unresolved;
    }

    /** 构建 DAG */
    public static DevFlowDag of(Collection<String> nodeIds, Collection<String[]> edges) {
        Map<String, Set<String>> next = new LinkedHashMap<>();
        Map<String, Integer> inDegree = new LinkedHashMap<>();
        List<String> ids = new ArrayList<>();
        for (String id : nodeIds) {
            if (id == null || id.isEmpty() || next.containsKey(id)) {
                continue;
            }
            ids.add(id);
            next.put(id, new LinkedHashSet<>());
            inDegree.put(id, 0);
        }
        if (edges != null) {
            for (String[] edge : edges) {
                if (edge == null || edge.length < 2) {
                    continue;
                }
                String from = edge[0];
                String to = edge[1];
                if (from == null || to == null || from.equals(to)) {
                    continue;
                }
                if (!next.containsKey(from) || !next.containsKey(to)) {
                    continue;
                }
                if (next.get(from).add(to)) {
                    inDegree.put(to, inDegree.get(to) + 1);
                }
            }
        }

        List<List<String>> levels = new ArrayList<>();
        List<String> order = new ArrayList<>();
        Set<String> processed = new HashSet<>();
        List<String> current = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                current.add(entry.getKey());
            }
        }
        while (!current.isEmpty()) {
            List<String> level = new ArrayList<>(current);
            levels.add(level);
            order.addAll(level);
            processed.addAll(level);
            List<String> nextLevel = new ArrayList<>();
            for (String id : level) {
                for (String downstream : next.get(id)) {
                    int degree = inDegree.get(downstream) - 1;
                    inDegree.put(downstream, degree);
                    if (degree == 0) {
                        nextLevel.add(downstream);
                    }
                }
            }
            current = nextLevel;
        }

        List<String> unresolved = new ArrayList<>();
        for (String id : ids) {
            if (!processed.contains(id)) {
                unresolved.add(id);
            }
        }
        return new DevFlowDag(ids, levels, order, unresolved);
    }

    /** 是否存在环（存在未进入拓扑序的节点） */
    public boolean hasCycle() {
        return !unresolved.isEmpty();
    }

    /** 处在环上（或依赖环）的节点ID */
    public List<String> cycleNodes() {
        return unresolved;
    }

    /** 拓扑分层：层内无依赖，可并发执行 */
    public List<List<String>> getLevels() {
        return levels;
    }

    /** 拓扑序（已展开为一维） */
    public List<String> getOrder() {
        return order;
    }

    /** 全部参与计算的节点ID */
    public List<String> getNodeIds() {
        return nodeIds;
    }
}
