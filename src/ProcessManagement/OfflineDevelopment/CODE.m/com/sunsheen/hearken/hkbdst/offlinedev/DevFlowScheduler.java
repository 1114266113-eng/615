package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 离线开发定时调度（设计见 {@code docs/离线开发-秒级调度设计.md}）。
 *
 * <p>调度单位是「cron → 触发整条流程」：每 <b>1 秒</b> 扫一次内存中的调度快照，用
 * {@code expression.next(lastChecked) <= now} 的<b>区间判定</b>找出错过的命中时刻；
 * 只触发窗口内最后一次命中（不补跑），因此 tick 抖动、GC 停顿、短暂阻塞都不会漏触发。
 *
 * <p>关键约定：
 * <ul>
 *   <li><b>时次取 cron 命中秒</b>（{@code yyyyMMdd_HHmmss}），不是触发时刻——同一命中被扫到几次都得到同一个
 *       {@code run_batch}，靠进程内去重 + {@code uk_dev_flow_run(flow_id, run_batch)} 兜底为 1 次；
 *   <li><b>调度配置缓存 60 秒</b>：tick 只做内存比较，不查库、不发 HTTP，避免 1 秒级扫描把服务自己打满；
 *   <li><b>审核门禁结果缓存 30 秒</b>：流程级入口（流程行上配的 cron）只在流程级提交最近一次
 *       {@code audit_state='20'} 时触发；
 *   <li><b>触发异步</b>：命中后投递到单线程有界队列再调 {@code POST /json/DevFlowRun.json}，
 *       触发慢或失败不会拖慢下一轮扫描；
 *   <li><b>秒级开关</b> {@code dev.flow.second-level-enabled}（默认 false）：关闭时秒位非 0 的入口不触发，
 *       并在配置加载时打印一次 warn 列出受影响入口（不再静默失效）；
 *   <li><b>不补跑</b>：进程重启后每条件从启动后的首次配置加载时刻开始计时，停机期间错过的时次不补。
 * </ul>
 */
@Component("DevFlowScheduler")
public class DevFlowScheduler {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowScheduler.class);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 进程内「已触发时次」的保留条数（1 秒级入口一天上万条，必须限容） */
    private static final int MAX_RECENT_FIRES = 2000;

    /** 触发队列长度：满了就丢弃并 warn，宁可少跑一次也不把 tick 拖垮 */
    private static final int TRIGGER_QUEUE_SIZE = 200;

    /** 单次窗口判定最多回溯的命中个数（防系统时钟大幅前跳时死循环） */
    private static final int MAX_CATCH_UP_STEPS = 1000;

    /** 「重叠跳过」「审核未通过」等非事件类日志的最小间隔 */
    private static final long SKIP_LOG_INTERVAL_MS = 60 * 1000L;
    private static final long AUDIT_LOG_INTERVAL_MS = 5 * 60 * 1000L;

    /**
     * 流程级定时调度的审核门禁开关（{@code dev.flow.flow-schedule-require-audit}，默认 true）：
     * 开启时，流程级调度只在「流程级提交最近一次审核通过」后才触发，待审核 / 已驳回 / 无提交均暂停；
     * 关闭时恢复「配置即调度」。
     */
    @Value("${dev.flow.flow-schedule-require-audit:true}")
    private boolean flowScheduleRequireAudit;

    /** 秒级调度开关：关闭时秒位非 0 的 cron 不触发（默认关闭，灰度用） */
    @Value("${dev.flow.second-level-enabled:false}")
    private boolean secondLevelEnabled;

    /** 调度配置（可调度入口 + CronExpression）缓存刷新周期 */
    @Value("${dev.flow.schedule-refresh-sec:60}")
    private long scheduleRefreshSec;

    /** 审核门禁结果缓存 TTL */
    @Value("${dev.flow.schedule-audit-cache-sec:30}")
    private long scheduleAuditCacheSec;

    @Value("${server.port:19385}")
    private int serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    private final RestTemplate restTemplate = createRestTemplate();

    /** 调度快照：每次刷新整体替换，tick 只读 */
    private volatile List<ScheduleEntry> entries = Collections.emptyList();

    /** 进程内时次去重：key = flowId#runBatch，有上限的 LRU */
    private final Map<String, Boolean> recentFires = new LinkedHashMap<String, Boolean>(256, 0.75f, false) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > MAX_RECENT_FIRES;
        }
    };

    /** 审核门禁结果缓存：flowId → 结论 + 过期时刻 */
    private final Map<String, AuditCache> auditCache = new ConcurrentHashMap<>();

    /** 日志限频：key → 上次打印时间 */
    private final Map<String, Long> lastAuditLogAt = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSkipLogAt = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSkippedFlowLogAt = new ConcurrentHashMap<>();

    /** 已被 warn 过的非法 cron（避免每次刷新重复刷屏） */
    private final Set<String> invalidCronWarned = ConcurrentHashMap.newKeySet();

    /** 上次被秒级开关拦下、已 warn 过的入口集合（集合变化时才重新 warn） */
    private volatile Set<String> blockedSubMinuteWarned = Collections.emptySet();

    private ScheduledExecutorService tickExecutor;
    private ScheduledExecutorService refreshExecutor;
    private ThreadPoolExecutor triggerExecutor;

    @PostConstruct
    public void start() {
        tickExecutor = Executors.newSingleThreadScheduledExecutor(namedDaemon("dev-flow-tick"));
        refreshExecutor = Executors.newSingleThreadScheduledExecutor(namedDaemon("dev-flow-refresh"));
        triggerExecutor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<Runnable>(TRIGGER_QUEUE_SIZE), namedDaemon("dev-flow-trigger"));
        // 首次刷新留 15 秒：@PostConstruct 早于 web 服务器就绪，立即调用本机 HTTP 会连接失败
        refreshExecutor.scheduleWithFixedDelay(this::refreshSchedules, 15, Math.max(5, scheduleRefreshSec),
                TimeUnit.SECONDS);
        tickExecutor.scheduleWithFixedDelay(this::tick, 16, 1, TimeUnit.SECONDS);
        logger.info("离线开发定时调度已启动：tick=1s，配置刷新={}s，审核缓存={}s，秒级调度={}",
                scheduleRefreshSec, scheduleAuditCacheSec, secondLevelEnabled ? "开启" : "关闭");
    }

    @PreDestroy
    public void stop() {
        shutdown("dev-flow-tick", tickExecutor);
        shutdown("dev-flow-refresh", refreshExecutor);
        shutdown("dev-flow-trigger", triggerExecutor);
    }

    private void shutdown(String name, java.util.concurrent.ExecutorService executor) {
        if (executor == null) {
            return;
        }
        executor.shutdownNow();
        logger.info("离线开发定时调度线程已停止：{}", name);
    }

    // ==================== 配置快照 ====================

    /**
     * 刷新调度快照：拉一次 {@code selectSchedulableTasks}，解析 cron，保留各入口上次判定到的时刻，
     * 新入口从「现在」开始计时（重启/新配置都不补跑）。
     */
    private void refreshSchedules() {
        try {
            List<Map<String, Object>> tasks = queryScheduledTasks();
            LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
            Map<String, ScheduleEntry> previous = new HashMap<>();
            for (ScheduleEntry entry : entries) {
                previous.put(entry.key, entry);
            }
            List<ScheduleEntry> next = new ArrayList<>();
            List<String> blocked = new ArrayList<>();
            Set<String> blockedKeys = new HashSet<>();
            for (Map<String, Object> task : tasks) {
                String flowId = DevValues.str(task.get("flow_id"));
                String cron = DevValues.str(task.get("cron"));
                if (flowId.isEmpty() || cron.isEmpty()) {
                    continue;
                }
                String flowName = DevValues.str(task.get("node_name"));
                boolean subMinute = isSubMinute(cron);
                if (subMinute && !secondLevelEnabled) {
                    blocked.add(flowName + "（" + cron + "）");
                    blockedKeys.add(flowId + "|" + cron);
                    continue;
                }
                CronExpression expression;
                try {
                    expression = DevValues.parseScheduleCron(cron);
                } catch (RuntimeException e) {
                    if (invalidCronWarned.add(flowId + "|" + cron)) {
                        logger.warn("流程[{}]的 cron 无法解析，本次调度跳过：{}（{}）", flowName, cron, e.getMessage());
                    }
                    continue;
                }
                String key = entryKey(task);
                ScheduleEntry previousEntry = previous.get(key);
                next.add(new ScheduleEntry(key, flowId, flowName, cron,
                        DevNodeConstants.KIND_FLOW.equals(DevValues.str(task.get("node_type"))),
                        expression, subMinute,
                        previousEntry == null ? now : previousEntry.lastChecked));
            }
            entries = next;
            warnBlockedSubMinute(blocked, blockedKeys);
            logger.info("离线开发调度配置已刷新：{} 个入口（其中秒级 {} 个）",
                    next.size(), next.stream().filter(entry -> entry.subMinute).count());
        } catch (Exception e) {
            // 刷新失败保留上一版快照，避免一次网络抖动导致全部调度停摆
            logger.error("刷新离线开发调度配置失败，继续使用上一版快照（{} 个入口）", entries.size(), e);
        }
    }

    private void warnBlockedSubMinute(List<String> blocked, Set<String> blockedKeys) {
        if (blockedKeys.equals(blockedSubMinuteWarned)) {
            return;
        }
        blockedSubMinuteWarned = blockedKeys;
        if (!blocked.isEmpty()) {
            logger.warn("检测到 {} 个秒级调度入口，但 dev.flow.second-level-enabled=false，秒位非 0 的 cron 暂不触发：{}",
                    blocked.size(), String.join("、", blocked));
        }
    }

    // ==================== 扫描与命中判定 ====================

    /** 每秒一次：纯内存判定，命中则投递触发任务 */
    private void tick() {
        List<ScheduleEntry> snapshot = entries;
        if (snapshot.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        for (ScheduleEntry entry : snapshot) {
            try {
                check(entry, now);
            } catch (Exception e) {
                // 单个入口异常不影响其它入口
                logger.error("离线开发调度判定异常：流程[{}] cron={}", entry.flowName, entry.cron, e);
            }
        }
    }

    private void check(ScheduleEntry entry, LocalDateTime now) {
        LocalDateTime lastChecked = entry.lastChecked;
        if (now.isBefore(lastChecked)) {
            logger.warn("检测到系统时钟回拨，重置调度基准：流程[{}] {} → {}",
                    entry.flowName, lastChecked.format(TIME_FORMAT), now.format(TIME_FORMAT));
            entry.lastChecked = now;
            return;
        }
        if (lastChecked.equals(now)) {
            return;
        }
        LocalDateTime fire = entry.expression.next(lastChecked);
        LocalDateTime lastFire = null;
        int missed = 0;
        int steps = 0;
        while (fire != null && !fire.isAfter(now) && steps < MAX_CATCH_UP_STEPS) {
            if (lastFire != null) {
                missed++;
            }
            lastFire = fire;
            fire = entry.expression.next(fire);
            steps++;
        }
        entry.lastChecked = now;
        if (lastFire == null) {
            return;
        }
        if (missed > 0) {
            logger.warn("流程[{}]错过 {} 个调度时次（进程暂停或调度线程阻塞），按约定不补跑，只触发最近一次 {}（cron={}）",
                    entry.flowName, missed, lastFire.format(TIME_FORMAT), entry.cron);
        }
        if (flowScheduleRequireAudit && entry.flowLevel && !flowAuditPassed(entry)) {
            if (shouldLog(lastAuditLogAt, entry.flowId, AUDIT_LOG_INTERVAL_MS)) {
                logger.info("流程[{}]流程级定时调度暂停触发：流程审核未通过（以流程级提交最近一次为准，cron={}）",
                        entry.flowName, entry.cron);
            }
            return;
        }
        String runBatch = DevValues.scheduledBatch(lastFire);
        if (markFired(entry.flowId, runBatch)) {
            return;
        }
        if (hasRunInstance(entry.flowId, runBatch)) {
            logger.info("流程[{}]时次[{}]已有实例，跳过本次定时触发", entry.flowName, runBatch);
            return;
        }
        enqueue(entry, runBatch);
    }

    private void enqueue(ScheduleEntry entry, String runBatch) {
        String bizDate = DevValues.bizDateOf(runBatch);
        try {
            triggerExecutor.execute(() -> trigger(entry, runBatch, bizDate));
        } catch (RejectedExecutionException e) {
            logger.warn("离线开发定时触发队列已满（{}），丢弃本次触发：流程[{}]，时次 {}",
                    TRIGGER_QUEUE_SIZE, entry.flowName, runBatch);
        }
    }

    // ==================== 触发 ====================

    /** 内部 HTTP 调构件（构件依赖 web 请求上下文），由触发线程执行 */
    private void trigger(ScheduleEntry entry, String runBatch, String bizDate) {
        logger.info("离线开发定时触发：流程[{}]（{}），时次 {}，业务日期 {}，cron={}",
                entry.flowName, entry.flowId, runBatch, bizDate, entry.cron);
        Map<String, Object> body = new HashMap<>();
        body.put("flow_id", entry.flowId);
        body.put("trigger_type", DevNodeConstants.TRIGGER_SCHEDULE);
        body.put("run_batch", runBatch);
        body.put("biz_date", bizDate);
        Map<?, ?> response;
        try {
            response = restTemplate.postForObject(baseUrl() + "/json/DevFlowRun.json", body, Map.class);
        } catch (Exception e) {
            logger.error("离线开发定时运行失败（调用异常）：流程[{}]（{}），时次 {}", entry.flowName, entry.flowId, runBatch, e);
            return;
        }
        if (isSkipped(response)) {
            // 重叠（上一时次仍在跑）或同时次已落库：属于预期，按分钟汇总，避免秒级下刷屏
            if (shouldLog(lastSkippedFlowLogAt, entry.flowId, SKIP_LOG_INTERVAL_MS)) {
                logger.info("流程[{}]本次定时触发被跳过（{}），时次 {}", entry.flowName, skippedReason(response), runBatch);
            }
            return;
        }
        if (!isTriggerSuccess(response)) {
            // 失败必须显式暴露：被 CAS 拦截（code=440）、构件异常（code=0）都不能记成「已提交」
            logger.error("离线开发定时运行失败：流程[{}]（{}），时次 {}，响应={}",
                    entry.flowName, entry.flowId, runBatch, response);
            return;
        }
        logger.info("离线开发定时运行已提交：流程[{}]（{}），时次 {}", entry.flowName, entry.flowId, runBatch);
    }

    /** 构件返回 {skipped:true} 表示「重叠/同时次已存在」，不是失败 */
    private boolean isSkipped(Map<?, ?> response) {
        if (response == null) {
            return false;
        }
        Object data = response.get("data");
        return data instanceof Map<?, ?> map && Boolean.TRUE.equals(map.get("skipped"));
    }

    private String skippedReason(Map<?, ?> response) {
        Object data = response.get("data");
        if (data instanceof Map<?, ?> map) {
            Object reason = map.get("reason");
            if (reason != null && !reason.toString().trim().isEmpty()) {
                return reason.toString();
            }
            Object msg = map.get("msg");
            if (msg != null) {
                return msg.toString();
            }
        }
        return "跳过";
    }

    /**
     * 触发是否真正成功：平台统一响应体为 {@code {code,status,msg,data}}，成功时 {@code code=1}（个别入口 200）。
     *
     * <p>不能只判 {@code data != null}：接口被 CAS 拦截时返回 {@code code=440} 且
     * {@code data={redirectUrl:...}}（非 null），构件内部异常时 {@code code=0}，都会被误判为成功。
     */
    private boolean isTriggerSuccess(Map<?, ?> response) {
        if (response == null) {
            return false;
        }
        Object code = response.get("code");
        if (code instanceof Number number) {
            int value = number.intValue();
            return value == 1 || value == 200;
        }
        return false;
    }

    // ==================== 去重 / 查询 ====================

    /** 进程内时次去重：返回 true 表示该「流程 + 时次」已经触发过 */
    private boolean markFired(String flowId, String runBatch) {
        synchronized (recentFires) {
            return recentFires.put(flowId + "#" + runBatch, Boolean.TRUE) != null;
        }
    }

    /** 命中外置判定：该流程该时次是否已有实例（第一道去重） */
    private boolean hasRunInstance(String flowId, String runBatch) {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_FLOW_RUN_BY_BATCH
                + "&flow_id=" + flowId + "&run_batch=" + runBatch;
        return !extractData(restTemplate.getForObject(url, Object.class)).isEmpty();
    }

    /** 扫描可调度入口：流程级（审核通过后）与节点级（已发布 release_state='20'）配了 cron 的 */
    private List<Map<String, Object>> queryScheduledTasks() {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_SCHEDULABLE_TASKS;
        return extractData(restTemplate.getForObject(url, Object.class));
    }

    /**
     * 流程级调度是否已具备触发资格：流程级提交（biz_type='flow'）最近一次的审核结论为「已通过」。
     * 结果按 {@code dev.flow.schedule-audit-cache-sec} 缓存，避免 1 秒级 tick 反复发 HTTP。
     */
    private boolean flowAuditPassed(ScheduleEntry entry) {
        long now = System.currentTimeMillis();
        AuditCache cached = auditCache.get(entry.flowId);
        if (cached != null && cached.expireAt > now) {
            return cached.passed;
        }
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ
                + "&biz_type=" + DevNodeConstants.BIZ_FLOW + "&biz_id=" + entry.flowId;
        List<Map<String, Object>> rows = extractData(restTemplate.getForObject(url, Object.class));
        // selectSubmitByBiz 已按 submit_date DESC 排序，取最近一次
        boolean passed = !rows.isEmpty()
                && DevNodeConstants.AUDIT_PASS.equals(DevValues.str(rows.get(0).get("audit_state")));
        auditCache.put(entry.flowId, new AuditCache(passed, now + Math.max(1, scheduleAuditCacheSec) * 1000L));
        return passed;
    }

    /** 取平台统一响应体 {code,status,data} 中的 data 列表 */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractData(Object result) {
        Object data = result;
        if (result instanceof Map<?, ?> wrapper) {
            data = wrapper.get("data");
        }
        if (data instanceof List<?>) {
            return (List<Map<String, Object>>) data;
        }
        return Collections.emptyList();
    }

    // ==================== 工具 ====================

    /** 秒位是否非 0（秒级表达式）：第一段不是全 0 即视为秒级 */
    private boolean isSubMinute(String cron) {
        String[] fields = cron.trim().split("\\s+");
        return fields.length > 0 && !fields[0].matches("0+");
    }

    /** 入口身份：节点级入口可能同属多个流程，必须把 catalog / flow 都带上 */
    private String entryKey(Map<String, Object> task) {
        return DevValues.str(task.get("node_type")) + "|" + DevValues.str(task.get("task_id")) + "|"
                + DevValues.str(task.get("catalog_id")) + "|" + DevValues.str(task.get("flow_id"));
    }

    private boolean shouldLog(Map<String, Long> marks, String key, long intervalMs) {
        long now = System.currentTimeMillis();
        Long last = marks.get(key);
        if (last != null && now - last < intervalMs) {
            return false;
        }
        marks.put(key, now);
        return true;
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + serverPort + (contextPath == null ? "" : contextPath);
    }

    /** 触发接口异步返回，超时不宜过长，避免触发线程堆积 */
    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }

    private static ThreadFactory namedDaemon(String name) {
        return runnable -> {
            Thread thread = new Thread(runnable, name);
            thread.setDaemon(true);
            return thread;
        };
    }

    /** 一条调度入口（内存快照） */
    private static final class ScheduleEntry {
        private final String key;
        private final String flowId;
        private final String flowName;
        private final String cron;
        private final boolean flowLevel;
        private final CronExpression expression;
        private final boolean subMinute;
        /** 上次判定到的时刻：tick 内推进，重启/新增入口从加载时刻开始（不补跑） */
        private volatile LocalDateTime lastChecked;

        private ScheduleEntry(String key, String flowId, String flowName, String cron, boolean flowLevel,
                              CronExpression expression, boolean subMinute, LocalDateTime lastChecked) {
            this.key = key;
            this.flowId = flowId;
            this.flowName = flowName;
            this.cron = cron;
            this.flowLevel = flowLevel;
            this.expression = expression;
            this.subMinute = subMinute;
            this.lastChecked = lastChecked;
        }
    }

    /** 审核门禁缓存项 */
    private static final class AuditCache {
        private final boolean passed;
        private final long expireAt;

        private AuditCache(boolean passed, long expireAt) {
            this.passed = passed;
            this.expireAt = expireAt;
        }
    }
}
