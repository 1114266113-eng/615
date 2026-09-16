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
 * 快速采集任务定时执行。
 * 每 60 秒扫描一次「已发布且已配 cron」的快速采集任务，到达 cron 触发点时触发一次采集。
 * 扫描与触发均通过本机 HTTP 调用自身接口完成：HK6 构件与 DM 引擎依赖 web 请求上下文
 * （取当前用户、session 缓存），调度线程直接调用会因无 request/session 失败，
 * 走 HTTP 则由 Tomcat 创建真实上下文。
 * 任务下架（publish_state=0）或清空 cron 后自动退出调度。
 * 通过 @EnableScheduling 启用（见 Sunsheen_systemApplication）。
 */
@Component("QuickGatherScheduler")
@Slf4j
public class QuickGatherScheduler {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * 每个任务最近触发的分钟。采集执行是异步的（提交线程池后立即返回），
     * 无法用「执行中」状态去重，故按触发分钟去重，配合 cron 分钟级判定保证每个触发点只命中一次。
     */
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
                trigger(inDbConfigId, str(task.get("in_db_config_name")));
            } catch (Exception e) {
                log.error("快速采集定时任务触发异常，任务 {}（{}）", inDbConfigId, str(task.get("in_db_config_name")), e);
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

    /**
     * 调用自身接口触发采集，接口内部完成字段映射校验并异步执行。
     * 平台会把构件异常包装成 status=200 + msg（data 为空），此时 postForObject 不抛异常；
     * 若只看调用成功与否，定时执行失败会完全静默，故此处显式判定 data 是否为空并记日志。
     */
    private void trigger(String inDbConfigId, String taskName) {
        log.info("快速采集定时任务触发：任务 {}（{}）", inDbConfigId, taskName);
        Map<String, Object> body = new HashMap<>();
        body.put("in_db_config_id", inDbConfigId);
        Map<String, Object> response =
                restTemplate.postForObject(baseUrl() + "/json/QuickGatherExecute.json", body, Map.class);
        if (response == null || response.get("data") == null) {
            log.error("快速采集定时任务执行失败：任务 {}（{}），响应={}", inDbConfigId, taskName, response);
            return;
        }
        log.info("快速采集定时任务已提交：任务 {}（{}）", inDbConfigId, taskName);
    }

    /** 扫描可调度任务：已发布且已配 cron 的快速采集任务 */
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
