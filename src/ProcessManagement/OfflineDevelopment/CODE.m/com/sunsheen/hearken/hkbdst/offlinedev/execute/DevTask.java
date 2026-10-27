package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.Map;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 执行器视角的节点配置：{@code bdst_dev_task} 一行的只读视图
 * （节点类型 / 脚本 / 重试 / 超时 / 资源组 / 执行目标库 / 输出契约）。
 *
 * <p>超时按 {@code timeout_value + timeout_unit}（minute / hour）换算成秒，既用于
 * {@code Statement.setQueryTimeout(...)}（JDBC 唯一能真正打断语句的手段），也用于层内
 * {@code Future.get(timeout)} 兜底（设计 §5.3、§5.8 B1）。
 */
public final class DevTask {

    private final String taskId;
    private final String catalogId;
    private final String nodeType;
    private final String codeContent;
    private final Integer retryTimes;
    private final Integer retryInterval;
    private final Integer timeoutValue;
    private final String timeoutUnit;
    private final String resourceGroup;
    private final String targetConnectId;
    private final String outputMode;
    private final String outputProvider;
    private final Integer outputStatement;
    private final String outputTable;
    private final String outputEmptyPolicy;
    /** 输出 schema 契约（JSON 数组，空表示不校验） */
    private final String outputSchema;

    public DevTask(String taskId, String catalogId, String nodeType, String codeContent, Integer retryTimes,
                   Integer retryInterval, Integer timeoutValue, String timeoutUnit, String resourceGroup,
                   String targetConnectId) {
        this(taskId, catalogId, nodeType, codeContent, retryTimes, retryInterval, timeoutValue, timeoutUnit,
                resourceGroup, targetConnectId, DevNodeConstants.OUTPUT_MODE_AUTO, DevNodeConstants.OUTPUT_PROVIDER_ENGINE,
                0, null, DevNodeConstants.EMPTY_POLICY_EMPTY, null);
    }

    public DevTask(String taskId, String catalogId, String nodeType, String codeContent, Integer retryTimes,
                   Integer retryInterval, Integer timeoutValue, String timeoutUnit, String resourceGroup,
                   String targetConnectId, String outputMode, String outputProvider, Integer outputStatement,
                   String outputTable, String outputEmptyPolicy) {
        this(taskId, catalogId, nodeType, codeContent, retryTimes, retryInterval, timeoutValue, timeoutUnit,
                resourceGroup, targetConnectId, outputMode, outputProvider, outputStatement, outputTable,
                outputEmptyPolicy, null);
    }

    public DevTask(String taskId, String catalogId, String nodeType, String codeContent, Integer retryTimes,
                   Integer retryInterval, Integer timeoutValue, String timeoutUnit, String resourceGroup,
                   String targetConnectId, String outputMode, String outputProvider, Integer outputStatement,
                   String outputTable, String outputEmptyPolicy, String outputSchema) {
        this.taskId = taskId;
        this.catalogId = catalogId;
        this.nodeType = nodeType;
        this.codeContent = codeContent;
        this.retryTimes = retryTimes;
        this.retryInterval = retryInterval;
        this.timeoutValue = timeoutValue;
        this.timeoutUnit = timeoutUnit;
        this.resourceGroup = resourceGroup;
        this.targetConnectId = targetConnectId;
        this.outputMode = DevValues.firstNonEmpty(outputMode, DevNodeConstants.OUTPUT_MODE_AUTO);
        this.outputProvider = DevValues.firstNonEmpty(outputProvider, DevNodeConstants.OUTPUT_PROVIDER_ENGINE);
        this.outputStatement = outputStatement == null ? 0 : outputStatement;
        this.outputTable = outputTable;
        this.outputEmptyPolicy = DevValues.firstNonEmpty(outputEmptyPolicy, DevNodeConstants.EMPTY_POLICY_EMPTY);
        this.outputSchema = outputSchema == null ? "" : outputSchema.trim();
    }

    /** 由装图查询的一行构造（该查询里 catalog_id / node_type 来自 bdst_dev_task） */
    public static DevTask of(Map<String, Object> row) {
        return new DevTask(
                DevValues.str(row.get("task_id")),
                DevValues.str(row.get("catalog_id")),
                DevValues.str(row.get("node_type")),
                DevValues.str(row.get("code_content")),
                DevValues.intOrNull(row.get("retry_times")),
                DevValues.intOrNull(row.get("retry_interval")),
                DevValues.intOrNull(row.get("timeout_value")),
                DevValues.str(row.get("timeout_unit")),
                DevValues.str(row.get("resource_group")),
                DevValues.str(row.get("target_connect_id")),
                DevValues.str(row.get("output_mode")),
                DevValues.str(row.get("output_provider")),
                DevValues.intOrNull(row.get("output_statement")),
                DevValues.str(row.get("output_table")),
                DevValues.str(row.get("output_empty_policy")),
                DevValues.str(row.get("output_schema")));
    }

    /**
     * 换掉脚本内容，其余配置原样保留（#21 试跑时用编辑器里的草稿执行，不落库）。
     */
    public DevTask withCodeContent(String code) {
        return new DevTask(taskId, catalogId, nodeType, code == null ? "" : code,
                retryTimes, retryInterval, timeoutValue, timeoutUnit, resourceGroup, targetConnectId,
                outputMode, outputProvider, outputStatement, outputTable, outputEmptyPolicy, outputSchema);
    }

    /**
     * 换掉执行库，其余配置原样保留（试跑时用编辑器里刚选的库执行，不落库）。
     */
    public DevTask withTargetConnectId(String connectId) {
        return new DevTask(taskId, catalogId, nodeType, codeContent,
                retryTimes, retryInterval, timeoutValue, timeoutUnit, resourceGroup,
                connectId == null ? "" : connectId, outputMode, outputProvider, outputStatement, outputTable,
                outputEmptyPolicy, outputSchema);
    }

    /** 超时秒数：未配置返回 0（表示不限时） */
    public int timeoutSeconds() {
        if (timeoutValue == null || timeoutValue <= 0) {
            return 0;
        }
        if ("hour".equalsIgnoreCase(timeoutUnit)) {
            return timeoutValue * 3600;
        }
        return timeoutValue * 60;
    }

    /** 失败重试次数（默认 0） */
    public int retryTimesValue() {
        return retryTimes == null || retryTimes < 0 ? 0 : retryTimes;
    }

    /** 失败重试间隔（分钟，默认 5） */
    public int retryIntervalValue() {
        return retryInterval == null || retryInterval < 0 ? 5 : retryInterval;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getCatalogId() {
        return catalogId;
    }

    public String getNodeType() {
        return nodeType;
    }

    public String getCodeContent() {
        return codeContent;
    }

    public Integer getRetryTimes() {
        return retryTimes;
    }

    public Integer getRetryInterval() {
        return retryInterval;
    }

    public Integer getTimeoutValue() {
        return timeoutValue;
    }

    public String getTimeoutUnit() {
        return timeoutUnit;
    }

    public String getResourceGroup() {
        return resourceGroup;
    }

    public String getTargetConnectId() {
        return targetConnectId;
    }

    public String getOutputMode() {
        return outputMode;
    }

    public String getOutputProvider() {
        return outputProvider;
    }

    public Integer getOutputStatement() {
        return outputStatement;
    }

    public String getOutputTable() {
        return outputTable;
    }

    public String getOutputEmptyPolicy() {
        return outputEmptyPolicy;
    }

    public String getOutputSchema() {
        return outputSchema;
    }
}
