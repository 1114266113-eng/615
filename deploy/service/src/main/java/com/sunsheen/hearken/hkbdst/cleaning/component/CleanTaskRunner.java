package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.hkbdst.cleaning.component.CleanTaskExecutorComponent.CleanStats;
import com.sunsheen.hearken.hkbdst.cleaning.exec.CleanProgressListener;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 清洗任务运行器：负责异步执行、进度上报、停止控制、僵尸清理。
 *
 * 与执行器的分工：{@link CleanTaskExecutorComponent} 只管「跑规则链」，不认识实例表、
 * 不认识 HTTP 请求；本类管「调度与可观测」，不认识规则引擎。二者通过
 * {@link CleanProgressListener} 通信。
 *
 * 为什么需要异步：原实现是同步阻塞的，HTTP 请求会一直挂到清洗跑完。
 * 那样无法停止、也无法查询进度 —— 提交后必须立即返回，执行转交后台线程。
 *
 * 停止是协作式的：仅在每页循环边界检查标志。若线程正阻塞在 JDBC 调用上
 * （例如网络故障）不会立刻响应，需等该次调用返回或超时；库里的心跳时间会停止更新，
 * 超时后该实例被归入「异常」，用户能看到它没有进展。
 */
@Service("CleanTaskRunner")
@Slf4j
public class CleanTaskRunner {

    // ---------------- 实例状态 ----------------
    /** 等待中（已入队，线程未开始） */
    public static final String STATUS_WAITING = "0";
    /** 运行中 */
    public static final String STATUS_RUNNING = "1";
    /** 成功 */
    public static final String STATUS_SUCCESS = "2";
    /** 失败 */
    public static final String STATUS_FAILED = "3";
    /** 已停止（用户主动停止，优雅收尾，已写入数据保留） */
    public static final String STATUS_STOPPED = "4";

    /** 触发方式：手动 */
    private static final String TRIGGER_MANUAL = "1";

    /**
     * 进度落库的最小间隔（毫秒）。
     *
     * 小 batch_size + 大表时，每页写一次会产生海量 UPDATE。做时间节流后
     * 进度精度损失约 1 秒，IO 降到常数级。末页与结束态由 {@link #finishInstance} 强制写一次。
     */
    private static final long PROGRESS_FLUSH_INTERVAL_MS = 1000L;

    /** error_msg 列宽 varchar(2000)，写库前截断，避免整条 UPDATE 失败 */
    private static final int MAX_ERROR_MSG_LEN = 1900;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    CleanTaskExecutorComponent executor;

    /**
     * 已请求停止的实例（内存态）。
     *
     * 零 IO、执行器下一页边界即可读到，停止响应即时。与库里 {@code stop_flag} 双写：
     * 内存态仅存活于本次 JVM，重启失效；库态可审计、可追溯。
     */
    private final ConcurrentMap<String, AtomicBoolean> stopFlags = new ConcurrentHashMap<String, AtomicBoolean>();

    private ThreadPoolTaskExecutor pool;

    @PostConstruct
    public void init() {
        ThreadPoolTaskExecutor p = new ThreadPoolTaskExecutor();
        p.setCorePoolSize(2);
        p.setMaxPoolSize(4);
        p.setQueueCapacity(200);
        p.setThreadNamePrefix("clean-task-");
        // 停机时先等正在跑的任务收尾，避免写到一半被中断
        p.setWaitForTasksToCompleteOnShutdown(true);
        p.setAwaitTerminationSeconds(30);
        p.initialize();
        this.pool = p;

        // 进程被 kill / 重启后残留的 status='0'/'1' 实例已无人推进，
        // 不清理会永久停留在「正在执行」分类里
        resetStaleInstances();
    }

    @PreDestroy
    public void destroy() {
        if (null != pool) {
            pool.shutdown();
        }
    }

    // ---------------- 对外能力 ----------------

    /**
     * 提交一次执行，立即返回实例 ID（不等待执行完成）。
     *
     * 必须在请求线程内调用 —— 实例表的执行人字段由 DM 的 {@code $S.account} 写入，
     * 异步线程取不到请求上下文。
     *
     * @return 执行实例 ID，后续用它查进度 / 请求停止
     */
    public String submit(String cleanTaskId) {
        if (null == cleanTaskId || cleanTaskId.trim().isEmpty()) {
            throw new RuntimeException("参数 clean_task_id 必传");
        }
        Map<String, Object> task = queryTask(cleanTaskId);

        // 并发校验必须在插入实例之前，否则被拒时会留下孤儿实例
        Map<String, Object> running = queryRunningInstance(cleanTaskId);
        if (null != running) {
            throw new RuntimeException("清洗任务正在执行中（实例 " + str(running.get("instance_id"))
                    + "），请先停止或等待执行完成");
        }

        final String instanceId = UUID.randomUUID().toString().replace("-", "");

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("instance_id", instanceId);
        data.put("clean_task_id", cleanTaskId);
        data.put("task_code", str(task.get("task_code")));
        data.put("task_name", str(task.get("task_name")));
        data.put("source_rescatalog_id", str(task.get("source_rescatalog_id")));
        data.put("target_rescatalog_id", str(task.get("target_rescatalog_id")));
        data.put("trigger_type", TRIGGER_MANUAL);
        data.put("estimate_total", Long.valueOf(0));
        runSave("CleanTask.insertInstance", data);

        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    executeAsync(instanceId, cleanTaskId);
                } catch (Throwable t) {
                    // 兜底：异步线程里的异常不会传到调用方，必须在此记录，否则静默丢失
                    log.error("清洗异步执行异常 instanceId={} taskId={}", instanceId, cleanTaskId, t);
                }
            }
        });
        return instanceId;
    }

    /**
     * 请求停止。置位内存标志（即时生效）与库标志（可审计）。
     *
     * 本方法只是发出请求，不保证实例已停下 —— 执行器在下一个页边界才会响应。
     * 调用方应随后轮询 {@link #queryProgress} 确认状态变为「已停止」。
     */
    public void requestStop(String instanceId) {
        if (null == instanceId || instanceId.trim().isEmpty()) {
            throw new RuntimeException("参数 instance_id 必传");
        }
        Map<String, Object> instance = queryInstance(instanceId);
        if (null == instance) {
            throw new RuntimeException("未找到执行实例 " + instanceId);
        }
        String status = str(instance.get("status"));
        if (!STATUS_WAITING.equals(status) && !STATUS_RUNNING.equals(status)) {
            throw new RuntimeException("实例已结束（状态 " + status + "），无需停止");
        }
        AtomicBoolean flag = stopFlags.get(instanceId);
        if (null == flag) {
            flag = new AtomicBoolean(false);
            AtomicBoolean existed = stopFlags.putIfAbsent(instanceId, flag);
            if (null != existed) {
                flag = existed;
            }
        }
        flag.set(true);

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("instance_id", instanceId);
        runSave("CleanTask.updateInstanceStopFlag", data);
    }

    /**
     * 查询单个实例的实时进度。
     *
     * {@code progress} 由「已处理行数 / 估算总行数」现算，不读库里的 progress 列
     * （该列受 1 秒节流影响，可能略滞后）。
     */
    public Map<String, Object> queryProgress(String instanceId) {
        if (null == instanceId || instanceId.trim().isEmpty()) {
            throw new RuntimeException("参数 instance_id 必传");
        }
        Map<String, Object> instance = queryInstance(instanceId);
        if (null == instance) {
            throw new RuntimeException("未找到执行实例 " + instanceId);
        }
        long processed = toLong(instance.get("processed_count"));
        long estimate = toLong(instance.get("estimate_total"));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("instance_id", instanceId);
        result.put("clean_task_id", instance.get("clean_task_id"));
        result.put("task_code", instance.get("task_code"));
        result.put("task_name", instance.get("task_name"));
        result.put("status", instance.get("status"));
        result.put("status_label", statusLabel(str(instance.get("status")), str(instance.get("stale_flag"))));
        result.put("stale_flag", instance.get("stale_flag"));
        result.put("stop_flag", instance.get("stop_flag"));
        result.put("source_table", instance.get("source_table"));
        result.put("target_table", instance.get("target_table"));
        result.put("estimate_total", Long.valueOf(estimate));
        result.put("processed_count", Long.valueOf(processed));
        result.put("passed_count", Long.valueOf(toLong(instance.get("passed_count"))));
        result.put("filtered_count", Long.valueOf(toLong(instance.get("filtered_count"))));
        result.put("failed_count", Long.valueOf(toLong(instance.get("failed_count"))));
        result.put("progress", Integer.valueOf(calcProgress(processed, estimate)));
        // 分母取不到时百分比恒为 0，前端据此只展示已处理行数
        result.put("progress_is_estimate", Boolean.valueOf(estimate > 0));
        result.put("start_time", instance.get("start_time"));
        result.put("end_time", instance.get("end_time"));
        result.put("duration_ms", Long.valueOf(toLong(instance.get("duration_ms"))));
        result.put("heartbeat_time", instance.get("heartbeat_time"));
        result.put("error_msg", instance.get("error_msg"));
        result.put("created_user_name", instance.get("created_user_name"));
        result.put("creation_date", instance.get("creation_date"));
        return result;
    }

    // ---------------- 内部：异步执行 ----------------

    private void executeAsync(String instanceId, String cleanTaskId) {
        final InstanceListener listener = new InstanceListener(instanceId);
        CleanStats stats = null;
        try {
            stats = executor.execute(cleanTaskId, listener);
        } catch (Throwable t) {
            // execute 内部已捕获常规异常并填 errorMsg，走到这里说明是 Error 级问题
            log.error("清洗执行异常外泄 instanceId={} taskId={}", instanceId, cleanTaskId, t);
            stats = new CleanStats();
            stats.success = false;
            stats.errorMsg = String.valueOf(t.getMessage());
        }
        finishInstance(instanceId, stats);
        stopFlags.remove(instanceId);
    }

    /**
     * 回写实例结束态，并把执行日志与实例关联。
     *
     * 状态判定顺序：已停止 &gt; 成功 &gt; 失败。被停止时 {@code success=false}
     * 但 {@code stopped=true}，必须优先判 stopped，否则会被误记成失败。
     */
    private void finishInstance(String instanceId, CleanStats stats) {
        String status;
        if (stats.stopped) {
            status = STATUS_STOPPED;
        } else if (stats.success) {
            status = STATUS_SUCCESS;
        } else {
            status = STATUS_FAILED;
        }

        long estimate = 0L;
        Map<String, Object> instance = queryInstance(instanceId);
        if (null != instance) {
            estimate = toLong(instance.get("estimate_total"));
        }
        // 成功时直接补满 100；其余情形按已处理/估算现算
        int progress = STATUS_SUCCESS.equals(status) ? 100 : calcProgress(stats.totalCount, estimate);

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("instance_id", instanceId);
        data.put("status", status);
        data.put("duration_ms", Long.valueOf(stats.durationMs));
        data.put("processed_count", Long.valueOf(stats.totalCount));
        data.put("passed_count", Long.valueOf(stats.passedCount));
        data.put("filtered_count", Long.valueOf(stats.filteredCount));
        data.put("failed_count", Long.valueOf(stats.failedCount));
        data.put("progress", Integer.valueOf(progress));
        data.put("error_msg", abbreviate(stats.errorMsg, MAX_ERROR_MSG_LEN));
        runSave("CleanTask.updateInstanceFinish", data);

        if (null != stats.logId && !stats.logId.isEmpty()) {
            Map<String, Object> logData = new HashMap<String, Object>();
            logData.put("log_id", stats.logId);
            logData.put("instance_id", instanceId);
            runSave("CleanTask.updateLogInstanceId", logData);
        }
    }

    // ---------------- 内部：进度监听 ----------------

    /**
     * 每个实例一个监听器：节流落库 + 取消判定。
     */
    private final class InstanceListener implements CleanProgressListener {

        private final String instanceId;
        private volatile long estimateTotal;
        private volatile long lastFlushAt;

        InstanceListener(String instanceId) {
            this.instanceId = instanceId;
        }

        @Override
        public void onStart(String sourceTable, String targetTable, long estimateTotal) {
            this.estimateTotal = estimateTotal;
            Map<String, Object> data = new HashMap<String, Object>();
            data.put("instance_id", instanceId);
            data.put("source_table", sourceTable);
            data.put("target_table", targetTable);
            data.put("estimate_total", Long.valueOf(estimateTotal));
            runSave("CleanTask.updateInstanceRunning", data);
        }

        @Override
        public void onProgress(long processed, long passed, long filtered, long failed) {
            long now = System.currentTimeMillis();
            if (now - lastFlushAt < PROGRESS_FLUSH_INTERVAL_MS) {
                return;
            }
            lastFlushAt = now;
            Map<String, Object> data = new HashMap<String, Object>();
            data.put("instance_id", instanceId);
            data.put("processed_count", Long.valueOf(processed));
            data.put("passed_count", Long.valueOf(passed));
            data.put("filtered_count", Long.valueOf(filtered));
            data.put("failed_count", Long.valueOf(failed));
            data.put("progress", Integer.valueOf(calcProgress(processed, estimateTotal)));
            runSave("CleanTask.updateInstanceProgress", data);
        }

        @Override
        public boolean isStopRequested() {
            AtomicBoolean flag = stopFlags.get(instanceId);
            return null != flag && flag.get();
        }
    }

    // ---------------- 内部：数据访问 ----------------

    private void resetStaleInstances() {
        try {
            runSave("CleanTask.resetStaleInstance", new HashMap<String, Object>());
        } catch (Exception e) {
            // 清理失败不应阻断应用启动
            log.warn("清理僵尸执行实例失败（不影响启动）：{}", e.getMessage());
        }
    }

    private Map<String, Object> queryTask(String cleanTaskId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("clean_task_id", cleanTaskId);
        param.put("dataId", "CleanTask.selectTask");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException("未找到清洗任务 " + cleanTaskId);
        }
        return list.get(0);
    }

    private Map<String, Object> queryInstance(String instanceId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("instance_id", instanceId);
        param.put("dataId", "CleanTask.selectInstance");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private Map<String, Object> queryRunningInstance(String cleanTaskId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("clean_task_id", cleanTaskId);
        param.put("dataId", "CleanTask.selectRunningInstance");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private void runSave(String dataId, Map<String, Object> data) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("dataId", dataId);
        param.put("data", data);
        saveData.run(param);
    }

    // ---------------- 内部：工具 ----------------

    /**
     * 计算进度百分比。分母（估算总行数）取不到时返回 0，由调用方改为只展示已处理行数。
     */
    private int calcProgress(long processed, long estimateTotal) {
        if (estimateTotal <= 0) {
            return 0;
        }
        long pct = processed * 100L / estimateTotal;
        if (pct < 0) {
            pct = 0;
        }
        if (pct > 100) {
            pct = 100;
        }
        return (int) pct;
    }

    private String statusLabel(String status, String staleFlag) {
        if (STATUS_WAITING.equals(status)) {
            return "等待中";
        }
        if (STATUS_RUNNING.equals(status)) {
            return "1".equals(staleFlag) ? "无响应（心跳超时）" : "运行中";
        }
        if (STATUS_SUCCESS.equals(status)) {
            return "成功";
        }
        if (STATUS_STOPPED.equals(status)) {
            return "已停止";
        }
        return "失败";
    }

    private String abbreviate(String text, int maxLen) {
        if (null == text || text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen) + "...";
    }

    private long toLong(Object value) {
        if (null == value) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception e) {
            return 0L;
        }
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
