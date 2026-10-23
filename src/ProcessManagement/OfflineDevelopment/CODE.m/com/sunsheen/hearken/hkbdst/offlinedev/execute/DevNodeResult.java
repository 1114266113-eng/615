package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import cn.hutool.json.JSONUtil;

/**
 * 节点执行结果：直接对应 {@code bdst_dev_node_run} 的落库字段（状态 / 行数 / 错误码 / 指标JSON / 输出列表）。
 *
 * <p>三种形态：
 * <ul>
 *   <li>{@link #ok} 成功（读 / 写 / 失败行数 + 指标 JSON + 节点输出）；</li>
 *   <li>{@link #fail} 失败（错误码 + 可读错误信息）；</li>
 *   <li>{@link #abandon} 放弃本轮（重跑把节点置回 waiting、或别的执行体接管）：<b>不写终态</b>，
 *       由新执行体接管（设计 §5.8 B2 的落地方式）。</li>
 * </ul>
 */
public final class DevNodeResult {

    private final boolean success;
    private final boolean abandoned;
    private final long readRows;
    private final long writeRows;
    private final long failRows;
    private final String errorCode;
    private final String errorMsg;
    private final String resultJson;
    private final List<DevNodeOutput> outputs;

    private DevNodeResult(boolean success, boolean abandoned, long readRows, long writeRows, long failRows,
                          String errorCode, String errorMsg, String resultJson, List<DevNodeOutput> outputs) {
        this.success = success;
        this.abandoned = abandoned;
        this.readRows = readRows;
        this.writeRows = writeRows;
        this.failRows = failRows;
        this.errorCode = errorCode;
        this.errorMsg = errorMsg;
        this.resultJson = resultJson;
        this.outputs = outputs == null ? Collections.emptyList() : new ArrayList<>(outputs);
    }

    public static DevNodeResult ok(long readRows, long writeRows, long failRows, Map<String, Object> metrics, List<DevNodeOutput> outputs) {
        return new DevNodeResult(true, false, readRows, writeRows, failRows, null, null,
                metrics == null ? null : JSONUtil.toJsonStr(metrics), outputs);
    }

    public static DevNodeResult ok(long readRows, long writeRows, long failRows, Map<String, Object> metrics) {
        return ok(readRows, writeRows, failRows, metrics, Collections.emptyList());
    }

    public static DevNodeResult ok(long readRows, long writeRows, Map<String, Object> metrics, List<DevNodeOutput> outputs) {
        return ok(readRows, writeRows, 0, metrics, outputs);
    }

    public static DevNodeResult ok(long readRows, long writeRows, Map<String, Object> metrics) {
        return ok(readRows, writeRows, 0, metrics, Collections.emptyList());
    }

    public static DevNodeResult fail(String errorCode, String errorMsg) {
        return new DevNodeResult(false, false, 0, 0, 0, errorCode, errorMsg, null, Collections.emptyList());
    }

    /** 放弃本轮执行：不算成功也不算失败，调用方不写节点终态 */
    public static DevNodeResult abandon(String reason) {
        return new DevNodeResult(false, true, 0, 0, 0, null, reason, null, Collections.emptyList());
    }

    /** 指标 JSON（成功时落 {@code result_json}） */
    public static Map<String, Object> metrics(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public long getReadRows() {
        return readRows;
    }

    public long getWriteRows() {
        return writeRows;
    }

    public long getFailRows() {
        return failRows;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public String getResultJson() {
        return resultJson;
    }

    public List<DevNodeOutput> getOutputs() {
        return outputs;
    }
}
