package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 离线开发定时调度（设计 §5.5，Q5 方案 B）：每 60 秒扫描「已发布且配了 cron」的节点，
 * 到点触发它所属的<b>整个流程</b>。
 *
 * <p>调度单位是「节点 cron → 触发所属流程」：一个节点可同时被多个流程引用，节点 cron 到点时将逐一
 * 触发每条引用它的流程；同一流程同分钟多入口由时次去重兜底为 1 次触发。
 *
 * <p>去重三道关：① 扫描到的时次 {@code run_batch} 在库里已有实例则跳过（补历史时次请用手工运行或重跑）；
 * ② 进程内「flow_id + run_batch」触发去重，防扫描周期抖动；③ {@code uk_dev_flow_run(flow_id, run_batch)}
 * 唯一键兜底。定时器只看「当前分钟」，<b>重启不补跑历史时次</b>。
 *
 * <p>触发方式与既有 {@code QuickGatherScheduler} 一致：走本机 HTTP 调用自身接口，因为 HK6 构件依赖
 * web 请求上下文（{@code @EnableScheduling} 见 {@code Sunsheen_systemApplication}）。
 */
@Component("DevFlowScheduler")
public class DevFlowScheduler {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowScheduler.class);

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 每个「流程 + 时次」最近触发的分钟：同一分钟只触发一次 */
    private final Map<String, String> lastTriggerMinute = new ConcurrentHashMap<>();

    /**
     * 流程级定时调度的审核门禁开关（{@code dev.flow.flow-schedule-require-audit}，默认 true）：
     * 开启时，流程级调度只在「流程级提交最近一次审核通过」后才触发，待审核 / 已驳回 / 无提交均暂停；
     * 关闭时恢复「配置即调度」。门禁在调度器里判定（见 {@link #flowAuditPassed}），不依赖节点级发布态。
     */
    @Value("${dev.flow.flow-schedule-require-audit:true}")
    private boolean flowScheduleRequireAudit;

    @Value("${server.port:19385}")
    private int serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Autowired
    private Environment environment;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    /** 开发环境停用提示标记（避免每分钟打印日志刷屏） */
    private volatile boolean devNoticeLogged = false;

    private final RestTemplate restTemplate = createRestTemplate();

    /**
     * 判断当前是否为 dev 环境：离线开发定时调度任务仅在 dev 环境运行，prod 环境不允许运行。
     */
    private boolean isDev() {
        if (environment != null && environment.acceptsProfiles(Profiles.of("dev"))) {
            return true;
        }
        if (activeProfile != null) {
            for (String p : activeProfile.split("[,;\\s]+")) {
                if ("dev".equalsIgnoreCase(p.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 启动时打印环境判定结果：确认服务实际激活了哪些 Spring profile（它直接决定 {@link #isDev()} 的取值）。
     */
    @PostConstruct
    public void logActiveProfiles() {
        String[] activeProfiles = environment != null ? environment.getActiveProfiles() : new String[0];
        String[] defaultProfiles = environment != null ? environment.getDefaultProfiles() : new String[0];
        logger.info("离线开发环境判定：Spring 已激活的环境={}，默认环境={}，配置 spring.profiles.active={}，isDev={}（定时器启用条件）",
                Arrays.toString(activeProfiles), Arrays.toString(defaultProfiles), activeProfile, isDev());
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void scanAndTrigger() {
        // 定时调度仅在 dev 环境运行，prod 环境不允许
        if (!isDev()) {
            if (!devNoticeLogged) {
                logger.info("当前环境[{}]非 dev 环境，离线开发中的定时任务（DevFlowScheduler）已停用", activeProfile);
                devNoticeLogged = true;
            }
            return;
        }
        List<Map<String, Object>> tasks = queryScheduledTasks();
        if (tasks.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        String nowMinute = now.format(MINUTE_FORMAT);

        for (Map<String, Object> task : tasks) {
            String flowId = DevValues.str(task.get("flow_id"));
            if (flowId.isEmpty()) {
                continue;
            }
            try {
                // 流程级调度的审核门禁：流程级提交最近一次未通过（待审核 / 已驳回 / 无提交）则暂停触发
                if (flowScheduleRequireAudit && isFlowLevelEntry(task) && !flowAuditPassed(flowId)) {
                    logger.info("流程[{}]流程级定时调度暂停触发：流程审核未通过（以流程级提交最近一次为准）",
                            task.get("node_name"));
                    continue;
                }
                if (!isDue(DevValues.str(task.get("cron")), now)) {
                    continue;
                }
                String runBatch = DevValues.runBatch(now, DevValues.str(task.get("cycle")), false);
                String dedupeKey = flowId + "#" + runBatch;
                // put 返回旧值：同一分钟已触发过则跳过，避免扫描周期抖动造成重复触发（同一流程同分钟多入口由此时次去重挡为 1 次）
                if (nowMinute.equals(lastTriggerMinute.put(dedupeKey, nowMinute))) {
                    continue;
                }
                if (hasRunInstance(flowId, runBatch)) {
                    logger.info("流程[{}]时次[{}]已有实例，跳过本次定时触发",
                            task.get("node_name"), runBatch);
                    continue;
                }
                trigger(flowId, DevValues.str(task.get("node_name")), runBatch,
                        DevValues.bizDateOf(runBatch));
            } catch (Exception e) {
                logger.error("离线开发定时触发异常，流程 {}（调度节点 {}）", flowId, task.get("node_name"), e);
            }
        }
    }

    /** 判断当前分钟是否为 cron 的触发点（与 QuickGatherScheduler.isDue 完全一致） */
    private boolean isDue(String cronExpr, LocalDateTime now) {
        if (cronExpr == null || cronExpr.trim().isEmpty()) {
            return false;
        }
        try {
            // 兼容 Quartz 风格的 ?，Spring CronExpression 以 * 表达同一含义
            CronExpression expression = CronExpression.parse(cronExpr.replace('?', '*'));
            LocalDateTime next = expression.next(now.minusMinutes(1));
            return next != null && next.equals(now);
        } catch (RuntimeException e) {
            logger.warn("Cron 表达式无法解析，跳过该调度节点：{}", cronExpr);
            return false;
        }
    }

    /** 该流程该时次是否已有实例（第一道去重） */
    private boolean hasRunInstance(String flowId, String runBatch) {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_FLOW_RUN_BY_BATCH
                + "&flow_id=" + flowId + "&run_batch=" + runBatch;
        return !extractData(restTemplate.getForObject(url, Object.class)).isEmpty();
    }

    /** 触发流程运行：内部 HTTP 调构件（构件依赖 web 请求上下文） */
    private void trigger(String flowId, String flowName, String runBatch, String bizDate) {
        logger.info("离线开发定时触发：当前环境[{}]，流程[{}]（{}），时次 {}，业务日期 {}",
                activeProfile, flowName, flowId, runBatch, bizDate);
        Map<String, Object> body = new HashMap<>();
        body.put("flow_id", flowId);
        body.put("trigger_type", DevNodeConstants.TRIGGER_SCHEDULE);
        body.put("run_batch", runBatch);
        body.put("biz_date", bizDate);
        Map<?, ?> response = restTemplate.postForObject(baseUrl() + "/json/DevFlowRun.json", body, Map.class);
        if (!isTriggerSuccess(response)) {
            // 失败必须显式暴露：否则被 CAS 拦截（code=440）时会打假成功日志，监控里却查不到实例
            logger.error("离线开发定时运行失败：流程[{}]（{}），时次 {}，响应={}", flowName, flowId, runBatch, response);
            return;
        }
        logger.info("离线开发定时运行已提交：流程[{}]（{}），时次 {}", flowName, flowId, runBatch);
    }

    /**
     * 触发是否真正成功：平台统一响应体为 {@code {code,status,msg,data}}，成功时 {@code code=1}（个别入口 200）。
     *
     * <p>不能只判 {@code data != null}：接口未放行被 CAS 拦截时返回 {@code code=440} 且
     * {@code data={redirectUrl:...}}（非 null），构件内部异常时 {@code code=0} 且 {@code status=200}，
     * 仅判 data 非空会把这两类失败都误判为「已提交」，造成调度假成功、运行监控无记录。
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
        // 没有 code 字段的响应无法确认为成功，按失败处理（宁可显式报错也不隐身）
        return false;
    }

    /** 扫描可调度入口：流程级（审核通过后）与节点级（已发布 release_state='20'）配了 cron 的 */
    private List<Map<String, Object>> queryScheduledTasks() {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_SCHEDULABLE_TASKS;
        return extractData(restTemplate.getForObject(url, Object.class));
    }

    /**
     * 流程级入口与节点级入口的区分：{@code selectSchedulableTasks} 里流程级行的 {@code node_type='flow'}，
     * 节点级行是 hive / sparksql / … 这些真实节点类型。
     */
    private boolean isFlowLevelEntry(Map<String, Object> task) {
        return DevNodeConstants.KIND_FLOW.equals(DevValues.str(task.get("node_type")));
    }

    /**
     * 流程级调度是否已具备触发资格：流程级提交（biz_type='flow'）最近一次的审核结论为「已通过」。
     * 无任何流程级提交、或最近一次为待审核 / 已驳回，均返回 false（即暂停触发）。
     */
    private boolean flowAuditPassed(String flowId) {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=" + DevNodeConstants.ID_SELECT_SUBMIT_BY_BIZ
                + "&biz_type=" + DevNodeConstants.BIZ_FLOW + "&biz_id=" + flowId;
        List<Map<String, Object>> rows = extractData(restTemplate.getForObject(url, Object.class));
        if (rows.isEmpty()) {
            return false;
        }
        // selectSubmitByBiz 已按 submit_date DESC 排序，取最近一次
        return DevNodeConstants.AUDIT_PASS.equals(DevValues.str(rows.get(0).get("audit_state")));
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

    private String baseUrl() {
        return "http://127.0.0.1:" + serverPort + (contextPath == null ? "" : contextPath);
    }

    /** 触发接口异步返回，超时不宜过长，避免调度线程堆积 */
    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }
}
