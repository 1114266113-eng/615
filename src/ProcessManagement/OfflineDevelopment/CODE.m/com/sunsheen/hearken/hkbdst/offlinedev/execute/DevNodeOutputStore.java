package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevDataPort;
import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 节点输出持久化存储服务：负责 {@code bdst_dev_node_output} 的增删查改。
 */
@Service("DevNodeOutputStore")
public class DevNodeOutputStore {

    private static final Logger logger = LoggerFactory.getLogger(DevNodeOutputStore.class);

    @Autowired
    private DevDataPort dataPort;

    /**
     * 新增输出登记（初始状态通常为 creating）
     */
    public void insert(DevNodeOutput output) {
        if (output.getOutputId() == null || output.getOutputId().isEmpty()) {
            output.setOutputId(DevValues.newId());
        }
        dataPort.save(DevNodeConstants.ID_INSERT_NODE_OUTPUT, output.toMap());
        logger.debug("已登记节点输出：output_id={}，node_id={}，status={}",
                output.getOutputId(), output.getNodeId(), output.getStatus());
    }

    /**
     * 将输出置为 active
     */
    public void markActive(String outputId, long rowCount, String columnJson, String inlineJson,
                           String sourceSql, LocalDateTime expireDate) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("output_id", outputId);
        param.put("status", DevNodeConstants.OUTPUT_STATUS_ACTIVE);
        param.put("row_count", rowCount);
        if (columnJson != null) param.put("column_json", columnJson);
        if (inlineJson != null) param.put("inline_json", inlineJson);
        if (sourceSql != null) param.put("source_sql", sourceSql);
        if (expireDate != null) param.put("expire_date", expireDate);
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_OUTPUT_STATUS, param);
        logger.info("节点输出已发布为 active：output_id={}，行数={}", outputId, rowCount);
    }

    /**
     * 将输出置为 failed
     */
    public void markFailed(String outputId, String errorMsg) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("output_id", outputId);
        param.put("status", DevNodeConstants.OUTPUT_STATUS_FAILED);
        param.put("error_msg", errorMsg);
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_OUTPUT_STATUS, param);
        logger.warn("节点输出置为 failed：output_id={}，原因={}", outputId, errorMsg);
    }

    /**
     * 查询某次运行中指定节点的可用输出（重跑时沿用历史最近一次 active 记录）
     */
    public DevNodeOutput findActive(String runId, String nodeId, String outputName) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("run_id", runId);
        param.put("node_id", nodeId);
        param.put("output_name", outputName == null || outputName.isEmpty() ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName);
        Map<String, Object> row = dataPort.selectOne(DevNodeConstants.ID_SELECT_ACTIVE_NODE_OUTPUT, param);
        return DevNodeOutput.of(row);
    }

    /**
     * 按指定执行令牌查询输出记录
     */
    public DevNodeOutput findByToken(String runId, String nodeId, String outputName, String executionToken) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("run_id", runId);
        param.put("node_id", nodeId);
        param.put("output_name", outputName == null || outputName.isEmpty() ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName);
        param.put("execution_token", executionToken);
        Map<String, Object> row = dataPort.selectOne(DevNodeConstants.ID_SELECT_NODE_OUTPUT_BY_TOKEN, param);
        return DevNodeOutput.of(row);
    }

    /**
     * 前端上游数据面板用：查询节点最近一次成功运行的输出（取列结构与统计行数）
     */
    public DevNodeOutput findLatest(String nodeId, String outputName) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("node_id", nodeId);
        param.put("output_name", outputName == null || outputName.isEmpty() ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName);
        Map<String, Object> row = dataPort.selectOne(DevNodeConstants.ID_SELECT_LATEST_NODE_OUTPUT, param);
        return DevNodeOutput.of(row);
    }

    /**
     * 监控面板用：查询一次流程执行下的全部输出记录
     */
    public List<DevNodeOutput> findByFlowRun(String runId) {
        List<Map<String, Object>> rows = dataPort.selectListById(
                DevNodeConstants.ID_SELECT_NODE_OUTPUT_BY_FLOW_RUN, "run_id", runId);
        List<DevNodeOutput> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            list.add(DevNodeOutput.of(row));
        }
        return list;
    }

    /**
     * 清理任务用：查询已过期或长期处于 creating 的代管输出（只含 managed='10'）
     */
    public List<DevNodeOutput> findExpired(LocalDateTime expiredBefore, LocalDateTime creatingBefore) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("expired_before", expiredBefore);
        param.put("creating_before", creatingBefore);
        List<Map<String, Object>> rows = dataPort.select(DevNodeConstants.ID_SELECT_EXPIRED_NODE_OUTPUT, param);
        List<DevNodeOutput> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            list.add(DevNodeOutput.of(row));
        }
        return list;
    }

    /**
     * 删除输出记录
     */
    public void delete(String outputId) {
        dataPort.save(DevNodeConstants.ID_DELETE_NODE_OUTPUT, Map.of("output_id", outputId));
    }
}
