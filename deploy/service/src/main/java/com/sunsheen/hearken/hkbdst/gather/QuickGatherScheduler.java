package com.sunsheen.hearken.hkbdst.gather;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import lombok.extern.slf4j.Slf4j;

/**
 * 采集任务定时执行：每 60 秒扫描「已上线且已配 cron」的任务，到点触发一次采集。
 * 走本机 HTTP 调用自身接口，因为 HK6 构件与 DM 引擎依赖 web 请求上下文（@EnableScheduling 见 Sunsheen_systemApplication）。
 */
@Component("QuickGatherScheduler")
@Slf4j
public class QuickGatherScheduler {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 每个任务最近触发的分钟：采集是异步的，按触发分钟去重，保证每个触发点只命中一次 */
    private final Map<String, String> lastTriggerMinute = new ConcurrentHashMap<>();

    @Value("${server.port:19385}")
    private int serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    private final RestTemplate restTemplate = createRestTemplate();

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void scanAndGather() {
        List<Map<String, Object>> tasks = queryScheduledTasks();
        if (tasks.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        String nowMinute = now.format(MINUTE_FORMAT);

        for (Map<String, Object> task : tasks) {
            String inDbConfigId = str(task.get("in_db_config_id"));
            try {
                if (!isDue(str(task.get("cron_expr")), now)) {
                    continue;
                }
                // put 返回旧值：同一分钟已触发过则跳过，避免扫描周期抖动造成重复触发
                if (nowMinute.equals(lastTriggerMinute.put(inDbConfigId, nowMinute))) {
                    continue;
                }
                // 任务正在采集：跳过本次定时触发（静默）
                if (GatherRunningRegistry.isRunning(inDbConfigId)) {
                    continue;
                }
                trigger(inDbConfigId, str(task.get("in_db_config_name")));
            } catch (Exception e) {
                log.error("定时采集任务触发异常，任务 {}（{}）", inDbConfigId, str(task.get("in_db_config_name")), e);
            }
        }
    }

    /** 判断当前分钟是否为 cron 的触发点 */
    private boolean isDue(String cronExpr, LocalDateTime now) {
        if (cronExpr.isEmpty()) {
            return false;
        }
        // 兼容 Quartz 风格的 ?，Spring CronExpression 以 * 表达同一含义
        CronExpression expression = CronExpression.parse(cronExpr.replace('?', '*'));
        LocalDateTime next = expression.next(now.minusMinutes(1));
        return next != null && next.equals(now);
    }

    /** 触发采集：平台把构件异常包成 status=200 + msg，故须显式判定 data 是否为空并记日志 */
    private void trigger(String inDbConfigId, String taskName) {
        log.info("定时采集任务触发：任务 {}（{}）", inDbConfigId, taskName);
        Map<String, Object> body = new HashMap<>();
        body.put("in_db_config_id", inDbConfigId);
        Map<String, Object> response =
                restTemplate.postForObject(baseUrl() + "/json/QuickGatherExecute.json", body, Map.class);
        if (response == null || response.get("data") == null) {
            log.error("定时采集任务执行失败：任务 {}（{}），响应={}", inDbConfigId, taskName, response);
            return;
        }
        log.info("定时采集任务已提交：任务 {}（{}）", inDbConfigId, taskName);
    }

    /** 扫描可调度任务：已上线且已配 cron 的采集任务 */
    private List<Map<String, Object>> queryScheduledTasks() {
        String url = baseUrl() + "/data/QueryDataForList.json?dataId=QuickGather.selectScheduledTasks";
        return extractData(restTemplate.getForObject(url, Object.class));
    }

    /** 取平台统一响应体 {code,status,data} 中的 data 列表 */
    private List<Map<String, Object>> extractData(Object result) {
        Object data = result;
        if (result instanceof Map<?, ?> wrapper) {
            data = wrapper.get("data");
        }
        if (data instanceof List<?> list) {
            return (List<Map<String, Object>>) data;
        }
        return Collections.emptyList();
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + serverPort + (contextPath == null ? "" : contextPath);
    }

    /** 采集接口异步返回，超时不宜过长，避免调度线程堆积 */
    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
