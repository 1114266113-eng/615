package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 节点输出实体：对应 {@code bdst_dev_node_output} 表。
 *
 * <p>每次节点成功执行（每个 execution_token）产出一条记录，供下游节点或重跑时使用。
 */
public class DevNodeOutput implements Serializable {

    private static final long serialVersionUID = 1L;

    private String outputId;
    private String runId;
    private String flowId;
    private String nodeId;
    private String nodeAlias;
    private String outputName;
    private String outputKind;
    private String provider;
    private String managed;
    private String status;
    private String executionToken;
    private int attemptNo;
    private String connectId;
    private String tableName;
    private long rowCount;
    private String columnJson;
    private String inlineJson;
    /** engine 输出所对应的原始查询 SQL（三期：${up.a.result.sql} 子查询内联优化用） */
    private String sourceSql;
    private String errorMsg;
    private LocalDateTime creationDate;
    private LocalDateTime expireDate;

    public DevNodeOutput() {
    }

    public static DevNodeOutput of(Map<String, Object> row) {
        if (row == null || row.isEmpty()) {
            return null;
        }
        DevNodeOutput o = new DevNodeOutput();
        o.setOutputId(DevValues.str(row.get("output_id")));
        o.setRunId(DevValues.str(row.get("run_id")));
        o.setFlowId(DevValues.str(row.get("flow_id")));
        o.setNodeId(DevValues.str(row.get("node_id")));
        o.setNodeAlias(DevValues.str(row.get("node_alias")));
        o.setOutputName(DevValues.str(row.get("output_name")));
        o.setOutputKind(DevValues.str(row.get("output_kind")));
        o.setProvider(DevValues.str(row.get("provider")));
        o.setManaged(DevValues.firstNonEmpty(DevValues.str(row.get("managed")), DevNodeConstants.OUTPUT_MANAGED_STAGING));
        o.setStatus(DevValues.str(row.get("status")));
        o.setExecutionToken(DevValues.str(row.get("execution_token")));
        o.setAttemptNo(DevValues.intValue(row.get("attempt_no"), 0));
        o.setConnectId(DevValues.str(row.get("connect_id")));
        o.setTableName(DevValues.str(row.get("table_name")));
        o.setRowCount(DevValues.longValue(row.get("row_count"), 0L));
        o.setColumnJson(DevValues.str(row.get("column_json")));
        o.setInlineJson(DevValues.str(row.get("inline_json")));
        o.setSourceSql(DevValues.str(row.get("source_sql")));
        o.setErrorMsg(DevValues.str(row.get("error_msg")));
        o.setCreationDate(DevValues.toLocalDateTime(row.get("creation_date")));
        o.setExpireDate(DevValues.toLocalDateTime(row.get("expire_date")));
        return o;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("output_id", outputId);
        map.put("run_id", runId);
        map.put("flow_id", flowId);
        map.put("node_id", nodeId);
        map.put("node_alias", nodeAlias);
        map.put("output_name", outputName);
        map.put("output_kind", outputKind);
        map.put("provider", provider);
        map.put("managed", managed);
        map.put("status", status);
        map.put("execution_token", executionToken);
        map.put("attempt_no", attemptNo);
        map.put("connect_id", connectId);
        map.put("table_name", tableName);
        map.put("row_count", rowCount);
        map.put("column_json", columnJson);
        map.put("inline_json", inlineJson);
        map.put("source_sql", sourceSql);
        map.put("error_msg", errorMsg);
        map.put("expire_date", expireDate);
        return map;
    }

    public boolean isTable() {
        return DevNodeConstants.OUTPUT_KIND_TABLE.equalsIgnoreCase(outputKind);
    }

    public boolean isInline() {
        return DevNodeConstants.OUTPUT_KIND_INLINE.equalsIgnoreCase(outputKind);
    }

    public boolean isActive() {
        return DevNodeConstants.OUTPUT_STATUS_ACTIVE.equalsIgnoreCase(status);
    }

    public String getOutputId() {
        return outputId;
    }

    public void setOutputId(String outputId) {
        this.outputId = outputId;
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public String getFlowId() {
        return flowId;
    }

    public void setFlowId(String flowId) {
        this.flowId = flowId;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeAlias() {
        return nodeAlias;
    }

    public void setNodeAlias(String nodeAlias) {
        this.nodeAlias = nodeAlias;
    }

    public String getOutputName() {
        return outputName;
    }

    public void setOutputName(String outputName) {
        this.outputName = outputName;
    }

    public String getOutputKind() {
        return outputKind;
    }

    public void setOutputKind(String outputKind) {
        this.outputKind = outputKind;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getManaged() {
        return managed;
    }

    public void setManaged(String managed) {
        this.managed = managed;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getExecutionToken() {
        return executionToken;
    }

    public void setExecutionToken(String executionToken) {
        this.executionToken = executionToken;
    }

    public int getAttemptNo() {
        return attemptNo;
    }

    public void setAttemptNo(int attemptNo) {
        this.attemptNo = attemptNo;
    }

    public String getConnectId() {
        return connectId;
    }

    public void setConnectId(String connectId) {
        this.connectId = connectId;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public long getRowCount() {
        return rowCount;
    }

    public void setRowCount(long rowCount) {
        this.rowCount = rowCount;
    }

    public String getColumnJson() {
        return columnJson;
    }

    public void setColumnJson(String columnJson) {
        this.columnJson = columnJson;
    }

    public String getSourceSql() {
        return sourceSql;
    }

    public void setSourceSql(String sourceSql) {
        this.sourceSql = sourceSql;
    }

    public String getInlineJson() {
        return inlineJson;
    }

    public void setInlineJson(String inlineJson) {
        this.inlineJson = inlineJson;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public LocalDateTime getExpireDate() {
        return expireDate;
    }

    public void setExpireDate(LocalDateTime expireDate) {
        this.expireDate = expireDate;
    }
}
