package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 流程上游依赖门禁：运行流程前检查「任务属性 → 上游依赖」里绑定的数据集，最近一次采集是否都已成功。
 *
 * <p>上游依赖存在 {@code bdst_dev_task_dep}：流程级依赖以流程 {@code catalog_id} 作为 {@code task_id}，
 * {@code up_task_id} 是资料集ID（{@code bdst_rescatalog_record.rescatalog_record_id}），
 * 与任务属性弹窗里保存的「上游依赖」一致。流程级依赖与节点级依赖（{@code task_id} 是节点ID）共用一张表，
 * 这里只按 {@code task_id = flow_id} 取流程级依赖，不会把画布节点之间的依赖也算进来。
 *
 * <p>采集状态复用现有构件 {@code GatherLatestStatusComponent}（即 {@code /data/GatherLatestStatus.json}）：
 * 入参 {@code rescatalog_ids}，返回「资料集ID → 最近一次采集是否成功」，{@code false} 代表
 * 采集失败 / 采集中 / 尚未执行采集任务。只有全部为 {@code true} 才允许流程开始执行；
 * 否则流程不执行任何节点，由 {@code DevFlowExecutor} 把原因写进流程运行的节点日志。
 *
 * <p>查询本身失败（依赖读不到 / 状态接口异常）按「未就绪」处理：上游是否就绪无法确认时宁可先不跑，
 * 避免下游在上游数据不完整的情况下产出结果。
 */
@Service("DevFlowUpstreamCheck")
public class DevFlowUpstreamCheck {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowUpstreamCheck.class);

    @Autowired
    private DevDataPort dataPort;

    /** 采集最近一次状态（GatherLatestStatusComponent：rescatalog_ids → Map<资料集ID, 是否成功>） */
    @Autowired
    @Qualifier("GatherLatestStatusComponent")
    private IDataPort gatherLatestStatus;

    /**
     * 校验流程的上游依赖是否都已采集成功。
     *
     * @param flowId 作业流程 catalog_id
     * @return 通过 / 未通过（未通过时 {@link Result#getMessage()} 是写进运行日志的原因）
     */
    public Result check(String flowId) {
        List<Map<String, Object>> deps;
        try {
            deps = dataPort.selectListById(DevNodeConstants.ID_SELECT_TASK_DEP_BY_TASK_ID, "task_id", flowId);
        } catch (RuntimeException e) {
            String message = "读取上游依赖失败：" + rootMessage(e) + "；本次流程未开始执行，请稍后重试";
            logger.warn("流程[{}]上游依赖读取失败，本次运行不执行：{}", flowId, rootMessage(e));
            return Result.blocked(message, new ArrayList<>());
        }

        Map<String, String> labels = new LinkedHashMap<>();
        List<String> ids = new ArrayList<>();
        for (Map<String, Object> dep : deps) {
            String id = DevValues.str(dep.get("up_task_id"));
            if (id.isEmpty() || labels.containsKey(id)) {
                continue;
            }
            ids.add(id);
            labels.put(id, dependencyLabel(dep, id));
        }
        if (ids.isEmpty()) {
            return Result.passed(0);
        }

        Map<String, Boolean> statuses;
        try {
            Map<String, Object> param = new HashMap<>();
            param.put("rescatalog_ids", ids);
            statuses = readStatuses(gatherLatestStatus.run(param));
        } catch (RuntimeException e) {
            String message = "查询上游依赖采集状态失败：" + rootMessage(e) + "；本次流程未开始执行，请稍后重试";
            logger.warn("流程[{}]上游依赖采集状态查询失败，本次运行不执行：{}", flowId, rootMessage(e));
            return Result.blocked(message, ids);
        }

        List<String> notReady = new ArrayList<>();
        List<String> notReadyLabels = new ArrayList<>();
        for (String id : ids) {
            if (Boolean.TRUE.equals(statuses.get(id))) {
                continue;
            }
            notReady.add(id);
            notReadyLabels.add(labels.get(id));
        }
        if (notReady.isEmpty()) {
            logger.info("流程[{}]上游依赖采集状态校验通过：共 {} 个数据集均已采集成功", flowId, ids.size());
            return Result.passed(ids.size());
        }

        String message = "上游依赖数据集最近一次采集未成功：" + String.join("、", notReadyLabels)
                + "；本次流程未开始执行，请等待上游采集成功后再运行";
        logger.warn("流程[{}]上游依赖未就绪，本次运行不执行：{}", flowId, message);
        return Result.blocked(message, notReady);
    }

    /** 依赖展示名：优先资料集名称，其次 catalog 名称，最后回退 ID；带物理表名便于定位 */
    private String dependencyLabel(Map<String, Object> dep, String id) {
        String name = DevValues.str(dep.get("up_rescatalog_name"));
        if (name.isEmpty()) {
            name = DevValues.str(dep.get("up_node_name"));
        }
        if (name.isEmpty()) {
            name = id;
        }
        String tableCode = DevValues.str(dep.get("up_rescatalog_table_code"));
        return tableCode.isEmpty() ? name : name + "(" + tableCode + ")";
    }

    /**
     * 状态结果归一：构件直接返回 {@code Map<ID, Boolean>}；若被平台包成 {@code {data: ...}} 则先解包。
     * 布尔值兼容 Boolean / Number / 字符串三种形态。
     */
    private Map<String, Boolean> readStatuses(Object raw) {
        Object value = raw;
        if (raw instanceof Map<?, ?> wrapper && wrapper.get("data") instanceof Map<?, ?>) {
            value = wrapper.get("data");
        }
        Map<String, Boolean> statuses = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                statuses.put(String.valueOf(entry.getKey()).trim(), isTrue(entry.getValue()));
            }
        }
        return statuses;
    }

    private boolean isTrue(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        return value != null && "true".equalsIgnoreCase(String.valueOf(value).trim());
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    /** 校验结果：passed=false 时 message 直接作为运行日志 / 节点跳过原因 */
    public static final class Result {

        private final boolean passed;
        private final String message;
        private final List<String> notReadyIds;

        private Result(boolean passed, String message, List<String> notReadyIds) {
            this.passed = passed;
            this.message = message;
            this.notReadyIds = notReadyIds == null ? new ArrayList<>() : notReadyIds;
        }

        static Result passed(int dependencyCount) {
            return new Result(true, dependencyCount == 0 ? "无上游依赖" : "上游依赖采集状态校验通过", new ArrayList<>());
        }

        static Result blocked(String message, List<String> notReadyIds) {
            return new Result(false, message, new ArrayList<>(new LinkedHashSet<>(notReadyIds)));
        }

        public boolean isPassed() {
            return passed;
        }

        public String getMessage() {
            return message;
        }

        /** 未就绪的资料集ID（全部成功时为空） */
        public List<String> getNotReadyIds() {
            return notReadyIds;
        }
    }
}
