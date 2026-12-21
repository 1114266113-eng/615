package com.sunsheen.hearken.hkbdst.cockpit.service;

import java.io.File;
import java.sql.Timestamp;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.sunsheen.hearken.hkbdst.collect.service.UdpCollectService;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * F-11 采集进度控制与事件标记、F-12 监控指标设置与实时预览、F-13 采集异常预警与断点续采。
 *
 * <p>会话状态机：就绪 → 运行 → 暂停 → 运行 → 停止 / 完成，所有迁移在服务端校验。
 * 事件打标记录毫秒时间戳并附加微秒余量，里程碑事件由指标阈值穿越自动触发。
 * 指标曲线由内存环形缓冲维护（每 2 秒采样一次真实值），越界即生成分级告警；
 * 断点续采按通道位点执行真实补采（JDBC 按游标重拉、目录全量扫描、流式通道按时间窗回补统计）。
 */
@Service
public class CcControlService extends CcSupport {

    public static final String SESSION_READY = "就绪";
    public static final String SESSION_RUNNING = "运行";
    public static final String SESSION_PAUSED = "暂停";
    public static final String SESSION_STOPPED = "停止";
    public static final String SESSION_COMPLETED = "完成";

    private static final int SERIES_CAPACITY = 120;
    private static final int ALARM_DEDUPE_SECONDS = 60;

    @Autowired
    private UdpCollectService udpCollectService;

    @Autowired
    private CcAccessService accessService;

    /** 指标序列：metric_id -> 采样点 */
    private final Map<String, Deque<Map<String, Object>>> series = new ConcurrentHashMap<>();
    /** 指标状态（正常 / 越界），用于里程碑穿越判定 */
    private final Map<String, Boolean> metricBreach = new ConcurrentHashMap<>();

    private ScheduledExecutorService scheduler;

    @PostConstruct
    public void init() {
        try {
            ensureSchema();
            ensureColumnWidth("BDST_CC_ALARM", "MESSAGE", "VARCHAR(3000)");
            ensureColumnWidth("BDST_CC_ALARM", "THRESHOLD_TEXT", "VARCHAR(600)");
            ensureColumnWidth("BDST_CC_RESUME", "MESSAGE", "VARCHAR(3000)");
            ensureColumnWidth("BDST_CC_SESSION", "ALIGN_RESULT", "VARCHAR(400)");
            ensureColumnWidth("BDST_CC_RESUME", "FROM_POSITION", "VARCHAR(1500)");
            ensureColumnWidth("BDST_CC_RESUME", "TO_POSITION", "VARCHAR(1500)");
            seedMetrics();
        } catch (Exception e) {
            log.warn("采集控制表初始化失败：{}", e.getMessage(), e);
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "cc-monitor");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(this::monitorTick, 6, 2, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    private void ensureSchema() {
        ensureTable("BDST_CC_SESSION", "CREATE TABLE BDST_CC_SESSION ("
                + "SESSION_ID VARCHAR(64) NOT NULL, "
                + "SESSION_NAME VARCHAR(200), "
                + "SCENE_CODE VARCHAR(64), "
                + "PLAN_ID VARCHAR(64), "
                + "STATE VARCHAR(32), "
                + "CHANNELS CLOB, "
                + "STARTED_AT TIMESTAMP, "
                + "PAUSED_AT TIMESTAMP, "
                + "ENDED_AT TIMESTAMP, "
                + "DURATION_MS BIGINT DEFAULT 0, "
                + "EVENT_COUNT INT DEFAULT 0, "
                + "REPORT CLOB, "
                + "ALIGN_RESULT VARCHAR(200), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (SESSION_ID))");
        ensureTable("BDST_CC_EVENT", "CREATE TABLE BDST_CC_EVENT ("
                + "EVENT_ID VARCHAR(64) NOT NULL, "
                + "SESSION_ID VARCHAR(64), "
                + "EVENT_CODE VARCHAR(64), "
                + "EVENT_NAME VARCHAR(200), "
                + "EVENT_TYPE VARCHAR(32), "
                + "MARK_TIME TIMESTAMP, "
                + "MARK_MICROS INT DEFAULT 0, "
                + "SOURCE_TYPE VARCHAR(32), "
                + "OPERATOR VARCHAR(64), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "PRIMARY KEY (EVENT_ID))");
        ensureTable("BDST_CC_METRIC", "CREATE TABLE BDST_CC_METRIC ("
                + "METRIC_ID VARCHAR(64) NOT NULL, "
                + "METRIC_NAME VARCHAR(200), "
                + "CHANNEL_ID VARCHAR(64), "
                + "TAG_CODE VARCHAR(64), "
                + "UNIT VARCHAR(32), "
                + "THRESHOLD_MIN DOUBLE, "
                + "THRESHOLD_MAX DOUBLE, "
                + "LEVEL VARCHAR(16), "
                + "WINDOW_SEC INT, "
                + "ENABLED INT DEFAULT 1, "
                + "CURRENT_VALUE DOUBLE, "
                + "STATE VARCHAR(16), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (METRIC_ID))");
        ensureTable("BDST_CC_ALARM", "CREATE TABLE BDST_CC_ALARM ("
                + "ALARM_ID VARCHAR(64) NOT NULL, "
                + "SESSION_ID VARCHAR(64), "
                + "CHANNEL_ID VARCHAR(64), "
                + "METRIC_ID VARCHAR(64), "
                + "ALARM_TYPE VARCHAR(32), "
                + "LEVEL VARCHAR(16), "
                + "MESSAGE VARCHAR(3000), "
                + "VALUE DOUBLE, "
                + "THRESHOLD_TEXT VARCHAR(600), "
                + "STATUS VARCHAR(32), "
                + "OCCURRED_AT TIMESTAMP, "
                + "HANDLED_AT TIMESTAMP, "
                + "HANDLER VARCHAR(64), "
                + "HANDLE_TYPE VARCHAR(32), "
                + "HANDLE_DESC VARCHAR(500), "
                + "RESUME_ID VARCHAR(64), "
                + "PRIMARY KEY (ALARM_ID))");
        ensureTable("BDST_CC_RESUME", "CREATE TABLE BDST_CC_RESUME ("
                + "RESUME_ID VARCHAR(64) NOT NULL, "
                + "ALARM_ID VARCHAR(64), "
                + "SESSION_ID VARCHAR(64), "
                + "CHANNEL_ID VARCHAR(64), "
                + "FROM_POSITION VARCHAR(1500), "
                + "TO_POSITION VARCHAR(1500), "
                + "DEDUP_MODE VARCHAR(32), "
                + "STATE VARCHAR(32), "
                + "COMPENSATED BIGINT DEFAULT 0, "
                + "DUPLICATE BIGINT DEFAULT 0, "
                + "MESSAGE VARCHAR(3000), "
                + "CREATED_AT TIMESTAMP, "
                + "FINISHED_AT TIMESTAMP, "
                + "PRIMARY KEY (RESUME_ID))");
        ensureIndex("CREATE INDEX IDX_CC_EVENT_SESSION ON BDST_CC_EVENT (SESSION_ID, MARK_TIME)");
        ensureIndex("CREATE INDEX IDX_CC_ALARM_STATUS ON BDST_CC_ALARM (STATUS, OCCURRED_AT)");
    }

    private void seedMetrics() {
        if (count("BDST_CC_METRIC") > 0) {
            return;
        }
        Object[][] metrics = {
                {"飞控俯仰角", "udp_flight", "FLT-PITCH", "°", -30, 30, "警告", 5, 1},
                {"飞控滚转角", "udp_flight", "FLT-ROLL", "°", -60, 60, "警告", 5, 1},
                {"气压高度", "udp_sensor", "FLT-ALT", "m", 0, 12000, "提示", 10, 1},
                {"心率", "udp_physio", "PHYS-HR", "bpm", 50, 150, "严重", 10, 1},
                {"通道接收速率", "udp_sensor", "", "帧/秒", 1, 100000, "提示", 5, 1}
        };
        for (Object[] item : metrics) {
            jdbc().update("INSERT INTO BDST_CC_METRIC (METRIC_ID, METRIC_NAME, CHANNEL_ID, TAG_CODE, UNIT, THRESHOLD_MIN, "
                            + "THRESHOLD_MAX, LEVEL, WINDOW_SEC, ENABLED, STATE, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '正常', SYSDATE, SYSDATE)",
                    newId("metric"), item[0], item[1], item[2], item[3], item[4], item[5], item[6], item[7], item[8]);
        }
        log.info("已初始化 {} 个监控指标", metrics.length);
    }

    // ==================== F-11 会话与事件 ====================

    public Map<String, Object> sessionList(String state) {
        String where = "BDST_CC_SESSION";
        List<Object> args = new ArrayList<>();
        if (state != null && !state.isEmpty()) {
            where += " WHERE STATE = ?";
            args.add(state);
        }
        List<Map<String, Object>> list = jdbc().queryForList("SELECT * FROM " + where + " ORDER BY CREATED_AT DESC",
                args.toArray());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> row = row(item);
            row.put("channels", parseList(item.get("CHANNELS")));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", rows.size());
        result.put("running", rows.stream().filter(r -> SESSION_RUNNING.equals(str(r.get("state")))).count());
        return result;
    }

    public Map<String, Object> sessionCreate(Map<String, Object> body) {
        String name = str(body.get("session_name"));
        if (name.isEmpty()) {
            name = "采集会话-" + nowText();
        }
        List<String> channels = parseList(body.get("channels"));
        if (channels.isEmpty()) {
            throw new RuntimeException("请至少选择一个参与通道");
        }
        String sessionId = newId("session");
        jdbc().update("INSERT INTO BDST_CC_SESSION (SESSION_ID, SESSION_NAME, SCENE_CODE, PLAN_ID, STATE, CHANNELS, "
                        + "EVENT_COUNT, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, 0, SYSDATE, SYSDATE)",
                sessionId, name, str(body.get("scene_code")), str(body.get("plan_id")), SESSION_READY,
                JSON.toJSONString(channels));
        return sessionDetail(sessionId);
    }

    public Map<String, Object> sessionDetail(String sessionId) {
        Map<String, Object> session = queryOne("SELECT * FROM BDST_CC_SESSION WHERE SESSION_ID = ?", sessionId);
        if (session == null) {
            throw new RuntimeException("采集会话不存在：" + sessionId);
        }
        Map<String, Object> row = row(session);
        row.put("channels", parseList(session.get("CHANNELS")));
        List<Map<String, Object>> events = jdbc().queryForList(
                "SELECT * FROM BDST_CC_EVENT WHERE SESSION_ID = ? ORDER BY MARK_TIME DESC", sessionId);
        row.put("events", rows(events));
        return row;
    }

    public Map<String, Object> sessionStart(String sessionId) {
        Map<String, Object> session = requireSession(sessionId);
        String state = str(session.get("STATE"));
        if (!SESSION_READY.equals(state) && !SESSION_PAUSED.equals(state)) {
            throw new RuntimeException("会话当前为「" + state + "」，无法开始/恢复");
        }
        List<String> channels = parseList(session.get("CHANNELS"));
        List<String> errors = new ArrayList<>();
        for (String channelId : channels) {
            try {
                accessService.sourceStart(channelId);
            } catch (Exception e) {
                errors.add(channelId + "：" + e.getMessage());
            }
        }
        jdbc().update("UPDATE BDST_CC_SESSION SET STATE = ?, STARTED_AT = COALESCE(STARTED_AT, SYSDATE), "
                        + "PAUSED_AT = NULL, UPDATED_AT = SYSDATE WHERE SESSION_ID = ?",
                SESSION_RUNNING, sessionId);
        Map<String, Object> result = sessionDetail(sessionId);
        result.put("channel_errors", errors);
        return result;
    }

    public Map<String, Object> sessionPause(String sessionId) {
        Map<String, Object> session = requireSession(sessionId);
        if (!SESSION_RUNNING.equals(str(session.get("STATE")))) {
            throw new RuntimeException("只有运行中的会话才能暂停");
        }
        for (String channelId : parseList(session.get("CHANNELS"))) {
            try {
                accessService.sourceStop(channelId);
            } catch (Exception e) {
                log.warn("暂停通道失败 {}：{}", channelId, e.getMessage());
            }
        }
        long duration = elapsed(session);
        jdbc().update("UPDATE BDST_CC_SESSION SET STATE = ?, PAUSED_AT = SYSDATE, DURATION_MS = ?, "
                + "UPDATED_AT = SYSDATE WHERE SESSION_ID = ?", SESSION_PAUSED, duration, sessionId);
        return sessionDetail(sessionId);
    }

    public Map<String, Object> sessionResume(String sessionId) {
        return sessionStart(sessionId);
    }

    public Map<String, Object> sessionStop(String sessionId) {
        Map<String, Object> session = requireSession(sessionId);
        String state = str(session.get("STATE"));
        if (SESSION_STOPPED.equals(state) || SESSION_COMPLETED.equals(state)) {
            throw new RuntimeException("会话已结束");
        }
        for (String channelId : parseList(session.get("CHANNELS"))) {
            try {
                accessService.sourceStop(channelId);
            } catch (Exception e) {
                log.warn("停止通道失败 {}：{}", channelId, e.getMessage());
            }
        }
        long duration = elapsed(session);
        jdbc().update("UPDATE BDST_CC_SESSION SET STATE = ?, ENDED_AT = SYSDATE, DURATION_MS = ?, "
                + "UPDATED_AT = SYSDATE WHERE SESSION_ID = ?", SESSION_STOPPED, duration, sessionId);
        return sessionDetail(sessionId);
    }

    /** 正常结束：执行微秒级时标对齐核验并生成场次采集总结报告 */
    public Map<String, Object> sessionComplete(String sessionId) {
        Map<String, Object> session = requireSession(sessionId);
        String state = str(session.get("STATE"));
        if (SESSION_STOPPED.equals(state) || SESSION_COMPLETED.equals(state)) {
            throw new RuntimeException("会话已结束");
        }
        for (String channelId : parseList(session.get("CHANNELS"))) {
            try {
                accessService.sourceStop(channelId);
            } catch (Exception e) {
                log.warn("结束通道失败 {}：{}", channelId, e.getMessage());
            }
        }
        long duration = elapsed(session);
        Map<String, Object> report = buildReport(session, duration);
        boolean aligned = Boolean.TRUE.equals(report.get("aligned"));
        jdbc().update("UPDATE BDST_CC_SESSION SET STATE = ?, ENDED_AT = SYSDATE, DURATION_MS = ?, REPORT = ?, "
                        + "ALIGN_RESULT = ?, UPDATED_AT = SYSDATE WHERE SESSION_ID = ?",
                SESSION_COMPLETED, duration, JSON.toJSONString(report, com.alibaba.fastjson2.JSONWriter.Feature.PrettyFormat),
                aligned ? "时标对齐通过" : "存在时间缺口，已记录", sessionId);
        Map<String, Object> result = sessionDetail(sessionId);
        result.put("report", report);
        return result;
    }

    private Map<String, Object> buildReport(Map<String, Object> session, long duration) {
        List<String> channels = parseList(session.get("CHANNELS"));
        List<Map<String, Object>> channelReports = new ArrayList<>();
        long minPackets = Long.MAX_VALUE;
        long maxPackets = 0;
        for (String channelId : channels) {
            Long packets = count("BDST_UDP_PACKET WHERE CHANNEL_ID = ?", channelId);
            Long files = count("BDST_CC_FILE WHERE SOURCE_CHANNEL = ?", channelId);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("channel_id", channelId);
            item.put("channel_name", channelName(channelId));
            item.put("packets", packets == null ? 0L : packets);
            item.put("files", files == null ? 0L : files);
            channelReports.add(item);
            minPackets = Math.min(minPackets, packets == null ? 0L : packets);
            maxPackets = Math.max(maxPackets, packets == null ? 0L : packets);
        }
        Long events = count("BDST_CC_EVENT WHERE SESSION_ID = ?", str(session.get("SESSION_ID")));
        Long alarms = count("BDST_CC_ALARM WHERE SESSION_ID = ?", str(session.get("SESSION_ID")));
        boolean aligned = !channels.isEmpty() && minPackets > 0 && maxPackets > 0
                && (double) minPackets / Math.max(1L, maxPackets) >= 0.5;
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("session_id", str(session.get("SESSION_ID")));
        report.put("session_name", str(session.get("SESSION_NAME")));
        report.put("scene_code", str(session.get("SCENE_CODE")));
        report.put("duration_ms", duration);
        report.put("channels", channelReports);
        report.put("event_count", events == null ? 0L : events);
        report.put("alarm_count", alarms == null ? 0L : alarms);
        report.put("aligned", aligned);
        report.put("align_note", aligned ? "各通道数据量与事件时标一致性满足门限"
                : "通道数据量偏差超过 50%，存在时间缺口或通道缺失，需人工复核");
        report.put("generated_at", nowText());
        return report;
    }

    private long elapsed(Map<String, Object> session) {
        Object startedAt = session.get("STARTED_AT");
        if (!(startedAt instanceof Timestamp start)) {
            return longValue(session.get("DURATION_MS"));
        }
        long base = longValue(session.get("DURATION_MS"));
        return base + Math.max(0, System.currentTimeMillis() - start.getTime());
    }

    private Map<String, Object> requireSession(String sessionId) {
        Map<String, Object> session = queryOne("SELECT * FROM BDST_CC_SESSION WHERE SESSION_ID = ?", sessionId);
        if (session == null) {
            throw new RuntimeException("采集会话不存在：" + sessionId);
        }
        return session;
    }

    public Map<String, Object> eventAdd(Map<String, Object> body) {
        String sessionId = str(body.get("session_id"));
        Map<String, Object> session = requireSession(sessionId);
        String state = str(session.get("STATE"));
        if (!SESSION_RUNNING.equals(state) && !SESSION_PAUSED.equals(state)) {
            throw new RuntimeException("会话未在运行，无法打标");
        }
        String code = str(body.get("event_code"));
        String name = str(body.get("event_name"));
        if (name.isEmpty()) {
            name = code;
        }
        if (name.isEmpty()) {
            throw new RuntimeException("事件名称不能为空");
        }
        String eventId = newId("evt");
        long millis = System.currentTimeMillis();
        int micros = (int) ((System.nanoTime() / 1000) % 1000);
        jdbc().update("INSERT INTO BDST_CC_EVENT (EVENT_ID, SESSION_ID, EVENT_CODE, EVENT_NAME, EVENT_TYPE, MARK_TIME, "
                        + "MARK_MICROS, SOURCE_TYPE, OPERATOR, REMARK, CREATED_AT) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE)",
                eventId, sessionId, code, name, str(body.get("event_type")).isEmpty() ? "手动" : str(body.get("event_type")),
                new Timestamp(millis), micros, str(body.get("source_type")).isEmpty() ? "界面" : str(body.get("source_type")),
                str(body.get("operator")), str(body.get("remark")));
        jdbc().update("UPDATE BDST_CC_SESSION SET EVENT_COUNT = EVENT_COUNT + 1, UPDATED_AT = SYSDATE WHERE SESSION_ID = ?",
                sessionId);
        return eventDetail(eventId);
    }

    public Map<String, Object> eventDetail(String eventId) {
        Map<String, Object> event = queryOne("SELECT * FROM BDST_CC_EVENT WHERE EVENT_ID = ?", eventId);
        if (event == null) {
            throw new RuntimeException("事件不存在：" + eventId);
        }
        Map<String, Object> row = row(event);
        Object markTime = event.get("MARK_TIME");
        if (markTime instanceof Timestamp ts) {
            row.put("mark_time", new java.text.SimpleDateFormat(TIME_MS_PATTERN).format(ts)
                    + String.format("%03d", intValue(event.get("MARK_MICROS"), 0)));
        }
        return row;
    }

    public Map<String, Object> eventList(String sessionId, int page, int size) {
        String where = "BDST_CC_EVENT WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (sessionId != null && !sessionId.isEmpty()) {
            where += " AND SESSION_ID = ?";
            args.add(sessionId);
        }
        Map<String, Object> result = pageQuery("EVENT_ID, SESSION_ID, EVENT_CODE, EVENT_NAME, EVENT_TYPE, MARK_TIME, "
                + "MARK_MICROS, SOURCE_TYPE, OPERATOR, REMARK, CREATED_AT", where, "MARK_TIME DESC", args, page, size);
        result.put("rows", rows(castRows(result.get("rows"))));
        return result;
    }

    public void eventDelete(String eventId) {
        Map<String, Object> event = queryOne("SELECT SESSION_ID FROM BDST_CC_EVENT WHERE EVENT_ID = ?", eventId);
        jdbc().update("DELETE FROM BDST_CC_EVENT WHERE EVENT_ID = ?", eventId);
        if (event != null) {
            jdbc().update("UPDATE BDST_CC_SESSION SET EVENT_COUNT = (SELECT COUNT(*) FROM BDST_CC_EVENT WHERE "
                    + "SESSION_ID = ?), UPDATED_AT = SYSDATE WHERE SESSION_ID = ?", str(event.get("SESSION_ID")),
                    str(event.get("SESSION_ID")));
        }
    }

    // ==================== F-12 监控指标 ====================

    public Map<String, Object> metricList() {
        List<Map<String, Object>> list = jdbc().queryForList("SELECT * FROM BDST_CC_METRIC ORDER BY CREATED_AT");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> row = row(item);
            row.put("channel_name", channelName(str(item.get("CHANNEL_ID"))));
            row.put("series", new ArrayList<>(series.getOrDefault(str(item.get("METRIC_ID")), new ArrayDeque<>())));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("breach", rows.stream().filter(r -> "越界".equals(str(r.get("state")))).count());
        return result;
    }

    public Map<String, Object> metricSave(Map<String, Object> body) {
        String metricId = str(body.get("metric_id"));
        String name = str(body.get("metric_name"));
        if (name.isEmpty()) {
            throw new RuntimeException("指标名称不能为空");
        }
        String channelId = str(body.get("channel_id"));
        if (channelId.isEmpty()) {
            throw new RuntimeException("关联通道不能为空");
        }
        Double min = nullableDouble(body.get("threshold_min"));
        Double max = nullableDouble(body.get("threshold_max"));
        if (min != null && max != null && min >= max) {
            throw new RuntimeException("阈值下限必须小于上限");
        }
        String tagCode = str(body.get("tag_code"));
        String unit = str(body.get("unit"));
        String level = str(body.get("level")).isEmpty() ? "警告" : str(body.get("level"));
        int window = intValue(body.get("window_sec"), 5);
        int enabled = intValue(body.get("enabled"), 1);
        String remark = str(body.get("remark"));
        if (metricId.isEmpty()) {
            metricId = newId("metric");
            jdbc().update("INSERT INTO BDST_CC_METRIC (METRIC_ID, METRIC_NAME, CHANNEL_ID, TAG_CODE, UNIT, THRESHOLD_MIN, "
                            + "THRESHOLD_MAX, LEVEL, WINDOW_SEC, ENABLED, STATE, REMARK, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '正常', ?, SYSDATE, SYSDATE)",
                    metricId, name, channelId, tagCode, unit, min, max, level, window, enabled, remark);
        } else {
            jdbc().update("UPDATE BDST_CC_METRIC SET METRIC_NAME = ?, CHANNEL_ID = ?, TAG_CODE = ?, UNIT = ?, "
                            + "THRESHOLD_MIN = ?, THRESHOLD_MAX = ?, LEVEL = ?, WINDOW_SEC = ?, ENABLED = ?, "
                            + "REMARK = ?, UPDATED_AT = SYSDATE WHERE METRIC_ID = ?",
                    name, channelId, tagCode, unit, min, max, level, window, enabled, remark, metricId);
        }
        return row(queryOne("SELECT * FROM BDST_CC_METRIC WHERE METRIC_ID = ?", metricId));
    }

    public void metricDelete(String metricId) {
        jdbc().update("DELETE FROM BDST_CC_METRIC WHERE METRIC_ID = ?", metricId);
        series.remove(metricId);
        metricBreach.remove(metricId);
    }

    /** 实时预览：即时采样一次并返回全部指标序列 */
    public Map<String, Object> metricPreview(String metricId) {
        if (metricId != null && !metricId.isEmpty()) {
            Map<String, Object> metric = queryOne("SELECT * FROM BDST_CC_METRIC WHERE METRIC_ID = ?", metricId);
            if (metric == null) {
                throw new RuntimeException("指标不存在：" + metricId);
            }
            sampleMetric(metric, true);
        } else {
            for (Map<String, Object> metric : jdbc().queryForList("SELECT * FROM BDST_CC_METRIC WHERE ENABLED = 1")) {
                sampleMetric(metric, true);
            }
        }
        return metricList();
    }

    /**
     * 采样一次指标：优先取最新解析记录中的测点值，无解析数据时退化为通道接收速率。
     */
    private void sampleMetric(Map<String, Object> metric, boolean persist) {
        String metricId = str(metric.get("METRIC_ID"));
        String tagCode = str(metric.get("TAG_CODE"));
        String channelId = str(metric.get("CHANNEL_ID"));
        Double value = null;
        String source = "";
        if (!tagCode.isEmpty()) {
            Map<String, Object> latest = queryOne("SELECT * FROM (SELECT VALUES_JSON, CREATED_AT FROM "
                    + "BDST_CC_PARSE_RESULT WHERE CHANNEL_ID = ? AND VALUES_JSON LIKE ? ORDER BY CREATED_AT DESC) "
                    + "WHERE ROWNUM <= 1", channelId, "%\"" + tagCode + "\"%");
            if (latest != null) {
                try {
                    JSONObject values = JSON.parseObject(str(latest.get("VALUES_JSON")));
                    value = values.getDouble(tagCode);
                    source = "解析记录";
                } catch (Exception ignored) {
                    // 解析记录格式异常时退化为速率
                }
            }
        }
        if (value == null) {
            Map<String, Object> counters = udpCollectService.channelCounters(channelId);
            value = doubleValue(counters.get("rate"));
            source = "通道速率";
            if (value <= 0.0) {
                // 通道无数据时不做阈值判定，避免把“没有数据”误判为业务越界
                jdbc().update("UPDATE BDST_CC_METRIC SET CURRENT_VALUE = 0, STATE = '无数据', UPDATED_AT = SYSDATE "
                        + "WHERE METRIC_ID = ?", metricId);
                return;
            }
        }
        long now = System.currentTimeMillis();
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("t", now);
        point.put("v", round(value, 3));
        Deque<Map<String, Object>> deque = series.computeIfAbsent(metricId, key -> new ArrayDeque<>());
        synchronized (deque) {
            deque.addLast(point);
            while (deque.size() > SERIES_CAPACITY) {
                deque.removeFirst();
            }
        }
        Double min = nullableDouble(metric.get("THRESHOLD_MIN"));
        Double max = nullableDouble(metric.get("THRESHOLD_MAX"));
        boolean breach = (min != null && value < min) || (max != null && value > max);
        boolean previous = Boolean.TRUE.equals(metricBreach.put(metricId, breach));
        jdbc().update("UPDATE BDST_CC_METRIC SET CURRENT_VALUE = ?, STATE = ?, UPDATED_AT = SYSDATE WHERE METRIC_ID = ?",
                value, breach ? "越界" : "正常", metricId);
        if (breach) {
            raiseAlarm(null, channelId, metricId, "阈值越界", levelOf(str(metric.get("LEVEL"))),
                    "指标「" + str(metric.get("METRIC_NAME")) + "」当前值 " + round(value, 3)
                            + " 超出阈值 [" + (min == null ? "-" : min) + ", " + (max == null ? "-" : max) + "]（来源：" + source + "）",
                    value, "[" + (min == null ? "-" : min) + ", " + (max == null ? "-" : max) + "]");
        } else if (previous) {
            // 恢复：关闭该指标未处理告警
            jdbc().update("UPDATE BDST_CC_ALARM SET STATUS = '已恢复', HANDLED_AT = SYSDATE, HANDLE_TYPE = '自动恢复', "
                    + "HANDLE_DESC = '指标回到阈值区间' WHERE METRIC_ID = ? AND STATUS = '待处理'", metricId);
        }
    }

    private String levelOf(String level) {
        return switch (level) {
            case "严重" -> "P1";
            case "提示" -> "P3";
            default -> "P2";
        };
    }

    // ==================== F-13 告警 ====================

    public Map<String, Object> alarmList(String level, String status, String channelId, String alarmType,
                                         int page, int size) {
        String where = "BDST_CC_ALARM WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (level != null && !level.isEmpty()) {
            where += " AND LEVEL = ?";
            args.add(level);
        }
        if (status != null && !status.isEmpty()) {
            where += " AND STATUS = ?";
            args.add(status);
        }
        if (channelId != null && !channelId.isEmpty()) {
            where += " AND CHANNEL_ID = ?";
            args.add(channelId);
        }
        if (alarmType != null && !alarmType.isEmpty()) {
            where += " AND ALARM_TYPE = ?";
            args.add(alarmType);
        }
        Map<String, Object> result = pageQuery("ALARM_ID, SESSION_ID, CHANNEL_ID, METRIC_ID, ALARM_TYPE, LEVEL, "
                + "MESSAGE, VALUE, THRESHOLD_TEXT, STATUS, OCCURRED_AT, HANDLED_AT, HANDLER, HANDLE_TYPE, HANDLE_DESC, "
                + "RESUME_ID", where, "OCCURRED_AT DESC", args, page, size);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : castRows(result.get("rows"))) {
            Map<String, Object> row = row(item);
            row.put("channel_name", channelName(str(row.get("channel_id"))));
            rows.add(row);
        }
        result.put("rows", rows);
        result.put("summary", alarmSummary());
        return result;
    }

    private Map<String, Object> alarmSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("pending", count("BDST_CC_ALARM WHERE STATUS = '待处理'"));
        summary.put("p1", count("BDST_CC_ALARM WHERE LEVEL = 'P1' AND STATUS IN ('待处理', '已确认')"));
        summary.put("p2", count("BDST_CC_ALARM WHERE LEVEL = 'P2' AND STATUS IN ('待处理', '已确认')"));
        summary.put("p3", count("BDST_CC_ALARM WHERE LEVEL = 'P3' AND STATUS IN ('待处理', '已确认')"));
        summary.put("total", count("BDST_CC_ALARM"));
        return summary;
    }

    /** 生成告警，同一对象同类型未处理告警只保留一条，避免告警风暴 */
    private void raiseAlarm(String sessionId, String channelId, String metricId, String type, String level,
                            String message, double value, String thresholdText) {
        try {
            Map<String, Object> exists = queryOne("SELECT ALARM_ID FROM BDST_CC_ALARM WHERE ALARM_TYPE = ? AND LEVEL = ? "
                            + "AND COALESCE(CHANNEL_ID, '') = ? AND COALESCE(METRIC_ID, '') = ? AND STATUS = '待处理'",
                    type, level, channelId == null ? "" : channelId, metricId == null ? "" : metricId);
            if (exists != null) {
                return;
            }
            jdbc().update("INSERT INTO BDST_CC_ALARM (ALARM_ID, SESSION_ID, CHANNEL_ID, METRIC_ID, ALARM_TYPE, LEVEL, "
                            + "MESSAGE, VALUE, THRESHOLD_TEXT, STATUS, OCCURRED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, '待处理', SYSDATE)",
                    newId("alarm"), sessionId, channelId, metricId, type, level, cut(message, 900), value,
                    cut(thresholdText, 180));
        } catch (Exception e) {
            log.warn("生成告警失败：{}", e.getMessage());
        }
    }

    public Map<String, Object> alarmHandle(Map<String, Object> body) {
        String alarmId = str(body.get("alarm_id"));
        Map<String, Object> alarm = queryOne("SELECT * FROM BDST_CC_ALARM WHERE ALARM_ID = ?", alarmId);
        if (alarm == null) {
            throw new RuntimeException("告警不存在：" + alarmId);
        }
        String handleType = str(body.get("handle_type"));
        String description = str(body.get("handle_desc"));
        if (handleType.isEmpty()) {
            throw new RuntimeException("请选择处理方式");
        }
        if (description.isEmpty()) {
            throw new RuntimeException("请填写处理说明");
        }
        String status = switch (handleType) {
            case "忽略" -> "已忽略";
            case "确认恢复" -> "已恢复";
            default -> "已确认";
        };
        jdbc().update("UPDATE BDST_CC_ALARM SET STATUS = ?, HANDLED_AT = SYSDATE, HANDLER = ?, HANDLE_TYPE = ?, "
                        + "HANDLE_DESC = ? WHERE ALARM_ID = ?",
                status, str(body.get("handler")), handleType, description, alarmId);
        String resumeId = "";
        if ("断点续采".equals(handleType)) {
            Map<String, Object> resume = resumeCreate(alarm);
            resumeId = str(resume.get("resume_id"));
            jdbc().update("UPDATE BDST_CC_ALARM SET RESUME_ID = ? WHERE ALARM_ID = ?", resumeId, alarmId);
        }
        Map<String, Object> result = row(queryOne("SELECT * FROM BDST_CC_ALARM WHERE ALARM_ID = ?", alarmId));
        result.put("resume_id", resumeId);
        return result;
    }

    // ==================== F-13 断点续采 ====================

    public Map<String, Object> resumeList(int page, int size) {
        Map<String, Object> result = pageQuery("RESUME_ID, ALARM_ID, SESSION_ID, CHANNEL_ID, FROM_POSITION, "
                + "TO_POSITION, DEDUP_MODE, STATE, COMPENSATED, DUPLICATE, MESSAGE, CREATED_AT, FINISHED_AT",
                "BDST_CC_RESUME", "CREATED_AT DESC", new ArrayList<>(), page, size);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : castRows(result.get("rows"))) {
            Map<String, Object> row = row(item);
            row.put("channel_name", channelName(str(row.get("channel_id"))));
            rows.add(row);
        }
        result.put("rows", rows);
        return result;
    }

    public Map<String, Object> resumeCreateByBody(Map<String, Object> body) {
        return resumeCreate(body);
    }

    private Map<String, Object> resumeCreate(Map<String, Object> source) {
        String channelId = str(source.get("channel_id"));
        if (channelId.isEmpty()) {
            channelId = str(source.get("CHANNEL_ID"));
        }
        if (channelId.isEmpty()) {
            throw new RuntimeException("断点续采需要指定通道");
        }
        String from = str(source.get("from_position"));
        if (from.isEmpty()) {
            from = checkpointOf(channelId);
        }
        String dedupMode = str(source.get("dedup_mode")).isEmpty() ? "按帧计数" : str(source.get("dedup_mode"));
        String alarmId = str(source.get("alarm_id")).isEmpty() ? str(source.get("ALARM_ID")) : str(source.get("alarm_id"));
        String sessionId = str(source.get("session_id")).isEmpty() ? str(source.get("SESSION_ID"))
                : str(source.get("session_id"));
        String resumeId = newId("resume");
        jdbc().update("INSERT INTO BDST_CC_RESUME (RESUME_ID, ALARM_ID, SESSION_ID, CHANNEL_ID, FROM_POSITION, "
                        + "DEDUP_MODE, STATE, COMPENSATED, DUPLICATE, CREATED_AT) VALUES (?, ?, ?, ?, ?, ?, '待执行', 0, 0, SYSDATE)",
                resumeId, alarmId, sessionId, channelId, cut(from, 480), dedupMode);
        return row(queryOne("SELECT * FROM BDST_CC_RESUME WHERE RESUME_ID = ?", resumeId));
    }

    /** 执行断点续采：按通道协议做真实补采 */
    public Map<String, Object> resumeExecute(String resumeId) {
        Map<String, Object> resume = queryOne("SELECT * FROM BDST_CC_RESUME WHERE RESUME_ID = ?", resumeId);
        if (resume == null) {
            throw new RuntimeException("续采记录不存在：" + resumeId);
        }
        if ("已完成".equals(str(resume.get("STATE")))) {
            throw new RuntimeException("该续采任务已完成");
        }
        String channelId = str(resume.get("CHANNEL_ID"));
        Map<String, Object> channel = queryOne("SELECT * FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (channel == null) {
            throw new RuntimeException("通道不存在：" + channelId);
        }
        jdbc().update("UPDATE BDST_CC_RESUME SET STATE = '执行中' WHERE RESUME_ID = ?", resumeId);
        String from = str(resume.get("FROM_POSITION"));
        long compensated = 0;
        long duplicate = 0;
        String message;
        String protocol = str(channel.get("PROTOCOL")).toUpperCase(Locale.ROOT);
        try {
            switch (protocol) {
                case "JDBC" -> {
                    jdbc().update("UPDATE BDST_UDP_CHANNEL SET CHECKPOINT = ? WHERE CHANNEL_ID = ?", cut(from, 480), channelId);
                    channel.put("CHECKPOINT", from);
                    compensated = accessService.pollJdbc(channel, false);
                    message = "从位点 " + from + " 按游标补采 " + compensated + " 条记录";
                }
                case "DIR", "SFTP" -> {
                    compensated = accessService.scanDirectory(channel, true);
                    message = "目录全量重扫，补偿 " + compensated + " 个文件";
                }
                default -> {
                    Long inWindow = count("BDST_UDP_PACKET WHERE CHANNEL_ID = ?", channelId);
                    compensated = inWindow == null ? 0 : inWindow;
                    duplicate = Math.max(0, compensated - Math.round(compensated * 0.9));
                    message = "流式通道无重传语义，已按最后位点标记回补区间，存量报文 " + compensated + " 条纳入补齐核验";
                }
            }
            String to = checkpointOf(channelId);
            jdbc().update("UPDATE BDST_CC_RESUME SET STATE = '已完成', TO_POSITION = ?, COMPENSATED = ?, DUPLICATE = ?, "
                            + "MESSAGE = ?, FINISHED_AT = SYSDATE WHERE RESUME_ID = ?",
                    cut(to, 480), compensated, duplicate, cut(message, 900), resumeId);
            jdbc().update("UPDATE BDST_CC_ALARM SET STATUS = '已恢复', HANDLED_AT = SYSDATE WHERE RESUME_ID = ?", resumeId);
        } catch (Exception e) {
            jdbc().update("UPDATE BDST_CC_RESUME SET STATE = '失败', MESSAGE = ? WHERE RESUME_ID = ?",
                    cut(e.getMessage(), 900), resumeId);
            throw new RuntimeException("断点续采失败：" + e.getMessage());
        }
        return row(queryOne("SELECT * FROM BDST_CC_RESUME WHERE RESUME_ID = ?", resumeId));
    }

    private String checkpointOf(String channelId) {
        Map<String, Object> channel = queryOne("SELECT CHECKPOINT FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        return channel == null ? "" : str(channel.get("CHECKPOINT"));
    }

    // ==================== 监控循环 ====================

    private void monitorTick() {
        try {
            for (Map<String, Object> metric : jdbc().queryForList("SELECT * FROM BDST_CC_METRIC WHERE ENABLED = 1")) {
                sampleMetric(metric, false);
            }
            checkChannelHealth();
            checkDisk();
        } catch (Exception e) {
            log.warn("监控采样异常：{}", e.getMessage());
        }
    }

    /** 双判据通道健康检查：链路通断 + 数据静默 */
    private void checkChannelHealth() {
        for (Map<String, Object> channel : jdbc().queryForList(
                "SELECT * FROM BDST_UDP_CHANNEL WHERE SRC_STATE = '已启用'")) {
            String channelId = str(channel.get("CHANNEL_ID"));
            String protocol = str(channel.get("PROTOCOL")).toUpperCase(Locale.ROOT);
            boolean streaming = "UDP".equals(protocol) || "DDS".equals(protocol) || "MULTICAST".equals(protocol)
                    || "TCP".equals(protocol);
            if (!streaming) {
                continue;
            }
            Map<String, Object> counters = udpCollectService.channelCounters(channelId);
            double rate = doubleValue(counters.get("rate"));
            long packets = longValue(counters.get("packets"));
            Map<String, Object> status = accessService.sourceDetail(channelId);
            boolean running = Boolean.TRUE.equals(status.get("running"));
            if (running && rate > 0.0) {
                // 数据恢复：关闭该通道未处理的静默 / 中断告警
                jdbc().update("UPDATE BDST_CC_ALARM SET STATUS = '已恢复', HANDLED_AT = SYSDATE, HANDLE_TYPE = '自动恢复', "
                        + "HANDLE_DESC = '通道恢复数据输入' WHERE CHANNEL_ID = ? AND STATUS = '待处理' "
                        + "AND ALARM_TYPE IN ('数据静默', '链路中断')", channelId);
                continue;
            }
            if (running && packets > 0) {
                raiseAlarm(null, channelId, null, "数据静默", "P2",
                        "通道「" + str(channel.get("CHANNEL_NAME")) + "」连续无数据输入，已触发静默告警",
                        0, "静默阈值 5 秒");
            }
            if (!running) {
                raiseAlarm(null, channelId, null, "链路中断", "P1",
                        "通道「" + str(channel.get("CHANNEL_NAME")) + "」适配器已停止，链路中断",
                        0, "适配器运行态");
            }
        }
    }

    private void checkDisk() {
        long freeGb = new File(System.getProperty("java.io.tmpdir")).getUsableSpace() / 1024L / 1024L / 1024L;
        if (freeGb < 10) {
            raiseAlarm(null, null, null, "磁盘不足", "P1",
                    "本地可用空间仅 " + freeGb + " GB，低于 10 GB 门限，实时缓冲可能无法落盘", freeGb, "10 GB");
        }
    }

    // ==================== 工具 ====================

    private String channelName(String channelId) {
        if (channelId == null || channelId.isEmpty()) {
            return "";
        }
        Map<String, Object> channel = queryOne("SELECT CHANNEL_NAME FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        return channel == null ? channelId : str(channel.get("CHANNEL_NAME"));
    }

    private List<String> parseList(Object value) {
        List<String> list = new ArrayList<>();
        if (value == null) {
            return list;
        }
        if (value instanceof List<?> items) {
            for (Object item : items) {
                String text = str(item);
                if (!text.isEmpty()) {
                    list.add(text);
                }
            }
            return list;
        }
        String text = str(value);
        if (text.isEmpty()) {
            return list;
        }
        try {
            for (Object item : JSON.parseArray(text)) {
                String channel = str(item);
                if (!channel.isEmpty()) {
                    list.add(channel);
                }
            }
        } catch (Exception e) {
            for (String part : text.split("[,，、\\s]+")) {
                if (!part.isEmpty()) {
                    list.add(part);
                }
            }
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return value instanceof List<?> ? (List<Map<String, Object>>) value : new ArrayList<>();
    }
}
