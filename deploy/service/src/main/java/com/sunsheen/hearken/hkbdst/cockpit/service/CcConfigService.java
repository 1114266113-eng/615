package com.sunsheen.hearken.hkbdst.cockpit.service;

import java.io.File;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.sunsheen.hearken.hkbdst.collect.service.UdpCollectService;

import jakarta.annotation.PostConstruct;

/**
 * F-8 数据标识定义与管理、F-9 数据接口元数据定义、F-10 多源采集方案管理。
 *
 * <p>三块配置能力共用同一套元数据表：场次（BDST_CC_SCENE）、数据标识（BDST_CC_TAG）、
 * 接口元数据（BDST_CC_IFACE）与采集方案（BDST_CC_PLAN）。接口元数据保存前执行
 * 通道内位域冲突检测；采集方案下发前执行“连通性一票否决 + 存储空间 + 资源冲突”自检。
 */
@Service
public class CcConfigService extends CcSupport {

    /** 方案状态 */
    public static final String PLAN_DRAFT = "草稿";
    public static final String PLAN_VALIDATED = "已校验";
    public static final String PLAN_PUBLISHED = "已下发";
    public static final String PLAN_WITHDRAWN = "已撤回";

    /** 磁盘剩余空间下限（GB） */
    private static final long MIN_FREE_GB = 10L;

    @Autowired
    private UdpCollectService udpCollectService;

    @PostConstruct
    public void init() {
        try {
            ensureSchema();
            seed();
        } catch (Exception e) {
            log.warn("采集配置表初始化失败：{}", e.getMessage(), e);
        }
    }

    private void ensureSchema() {
        ensureTable("BDST_CC_SCENE", "CREATE TABLE BDST_CC_SCENE ("
                + "SCENE_ID VARCHAR(64) NOT NULL, "
                + "SCENE_CODE VARCHAR(64), "
                + "DOMAIN_NAME VARCHAR(64), "
                + "EXP_DATE VARCHAR(32), "
                + "PERIOD_START VARCHAR(16), "
                + "PERIOD_END VARCHAR(16), "
                + "TASK_NAME VARCHAR(300), "
                + "TASK_START VARCHAR(16), "
                + "TASK_END VARCHAR(16), "
                + "SUBJECT VARCHAR(200), "
                + "ROUND_NO INT, "
                + "CONDITION_TEXT VARCHAR(500), "
                + "PERSONS VARCHAR(300), "
                + "DEVICES VARCHAR(500), "
                + "STATUS VARCHAR(32), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (SCENE_ID))");
        ensureTable("BDST_CC_TAG", "CREATE TABLE BDST_CC_TAG ("
                + "TAG_ID VARCHAR(64) NOT NULL, "
                + "TAG_CODE VARCHAR(64), "
                + "TAG_NAME VARCHAR(128), "
                + "CATEGORY VARCHAR(64), "
                + "DATA_TYPE VARCHAR(32), "
                + "UNIT VARCHAR(32), "
                + "RANGE_MIN DOUBLE, "
                + "RANGE_MAX DOUBLE, "
                + "SAMPLE_RATE DOUBLE, "
                + "STATUS VARCHAR(32), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (TAG_ID))");
        ensureTable("BDST_CC_IFACE", "CREATE TABLE BDST_CC_IFACE ("
                + "IFACE_ID VARCHAR(64) NOT NULL, "
                + "IFACE_NAME VARCHAR(128), "
                + "CHANNEL_ID VARCHAR(64), "
                + "CHANNEL_NAME VARCHAR(128), "
                + "TAG_CODE VARCHAR(64), "
                + "DATA_TYPE VARCHAR(32), "
                + "UNIT VARCHAR(32), "
                + "RANGE_MIN DOUBLE, "
                + "RANGE_MAX DOUBLE, "
                + "SAMPLE_RATE DOUBLE, "
                + "OFFSET_BYTE INT, "
                + "LENGTH_BYTE INT, "
                + "SCALE DOUBLE, "
                + "STATUS VARCHAR(32), "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (IFACE_ID))");
        ensureTable("BDST_CC_PLAN", "CREATE TABLE BDST_CC_PLAN ("
                + "PLAN_ID VARCHAR(64) NOT NULL, "
                + "PLAN_NAME VARCHAR(200), "
                + "SCENE_CODE VARCHAR(64), "
                + "ACCESS_MODE VARCHAR(64), "
                + "GATHER_MODES VARCHAR(200), "
                + "PRIORITY_POLICY VARCHAR(64), "
                + "SCHEDULE_TYPE VARCHAR(32), "
                + "CRON_TEXT VARCHAR(128), "
                + "CHANNELS CLOB, "
                + "STATE VARCHAR(32), "
                + "SELF_CHECK CLOB, "
                + "CHECK_PASSED INT DEFAULT 0, "
                + "CHECK_AT TIMESTAMP, "
                + "PUBLISHED_AT TIMESTAMP, "
                + "PUBLISHED_BY VARCHAR(64), "
                + "VERSION INT DEFAULT 1, "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (PLAN_ID))");
        ensureIndex("CREATE INDEX IDX_CC_SCENE_DATE ON BDST_CC_SCENE (EXP_DATE)");
        ensureIndex("CREATE INDEX IDX_CC_IFACE_CHANNEL ON BDST_CC_IFACE (CHANNEL_ID)");
    }

    private void seed() {
        if (count("BDST_CC_SCENE") == 0L) {
            Object[][] scenes = {
                    {"SC-2026-1118-03", "座舱人机工效", "2026-11-18", "09:20", "10:40", "双机对抗条件下的目标识别与操纵",
                            "09:20", "10:40", "空战对抗", 3, "能见度 10 km，电子对抗开启", "张伟（主试）、李娜（被试）",
                            "飞行模拟座舱 2 号、生理采集仪、眼动仪", "已完成", "第 3 轮空战对抗"},
                    {"SC-2026-1118-02", "座舱人机工效", "2026-11-18", "08:00", "09:10", "多目标识别与决策",
                            "08:00", "09:10", "目标识别", 2, "昼间简单气象", "王强（主试）",
                            "飞行模拟座舱 2 号、眼动仪", "已完成", ""},
                    {"SC-2026-1117-01", "生理负荷评估", "2026-11-17", "14:30", "15:40", "长航时巡航生理负荷监测",
                            "14:30", "15:40", "长航时巡航", 1, "巡航高度 8000 m", "李娜（被试）",
                            "生理采集仪、脑电帽", "已完成", ""},
                    {"SC-2026-1117-02", "座舱人机工效", "2026-11-17", "15:40", "16:50", "应急处置操作流程验证",
                            "15:40", "16:50", "应急处置", 2, "模拟发动机火警", "张伟（主试）、赵敏（被试）",
                            "飞行模拟座舱 1 号", "已完成", ""},
                    {"SC-2026-1116-01", "武器操控", "2026-11-16", "10:00", "11:20", "武器发射操控时延测量",
                            "10:00", "11:20", "武器发射", 1, "对空目标 8 km", "王强（主试）",
                            "飞行模拟座舱 2 号、操纵杆传感器", "已完成", ""}
            };
            for (Object[] scene : scenes) {
                jdbc().update("INSERT INTO BDST_CC_SCENE (SCENE_ID, SCENE_CODE, DOMAIN_NAME, EXP_DATE, PERIOD_START, PERIOD_END, "
                                + "TASK_NAME, TASK_START, TASK_END, SUBJECT, ROUND_NO, CONDITION_TEXT, PERSONS, DEVICES, "
                                + "STATUS, REMARK, CREATED_AT, UPDATED_AT) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                        scene[0], scene[0], scene[1], scene[2], scene[3], scene[4], scene[5], scene[6], scene[7],
                        scene[8], scene[9], scene[10], scene[11], scene[12], scene[13], scene[14]);
            }
            log.info("已初始化 {} 个实验场次", scenes.length);
        }
        if (count("BDST_CC_TAG") == 0L) {
            Object[][] tags = {
                    {"FLT-PITCH", "飞控俯仰角", "航电-飞控", "浮点", "°", -90, 90, 50},
                    {"FLT-ROLL", "飞控滚转角", "航电-飞控", "浮点", "°", -180, 180, 50},
                    {"FLT-ALT", "气压高度", "航电-传感器", "浮点", "m", 0, 20000, 50},
                    {"FLT-AOA", "迎角", "航电-飞控", "浮点", "°", -10, 30, 50},
                    {"PHYS-EEG", "脑电信号", "飞行员生理", "浮点", "μV", -200, 200, 256},
                    {"PHYS-HR", "心率", "飞行员生理", "整型", "bpm", 30, 200, 1},
                    {"BEH-STICK", "驾驶杆杆量", "飞行员行为", "浮点", "-", -1, 1, 50},
                    {"VID-FRONT", "前视视频", "飞行员行为", "流", "-", 0, 0, 30},
                    {"SIM-SCENE", "仿真场景编号", "仿真场景", "字符串", "-", 0, 0, 1}
            };
            for (Object[] tag : tags) {
                jdbc().update("INSERT INTO BDST_CC_TAG (TAG_ID, TAG_CODE, TAG_NAME, CATEGORY, DATA_TYPE, UNIT, RANGE_MIN, "
                                + "RANGE_MAX, SAMPLE_RATE, STATUS, CREATED_AT, UPDATED_AT) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, '启用', SYSDATE, SYSDATE)",
                        tag[0], tag[0], tag[1], tag[2], tag[3], tag[4], tag[5], tag[6], tag[7]);
            }
            log.info("已初始化 {} 个数据标识", tags.length);
        }
        if (count("BDST_CC_IFACE") == 0L) {
            Object[][] ifaces = {
                    {"飞控俯仰角遥测", "udp_flight", "FLT-PITCH", "浮点", "°", -90, 90, 50, 8, 4, 0.01},
                    {"飞控滚转角遥测", "udp_flight", "FLT-ROLL", "浮点", "°", -180, 180, 50, 12, 4, 0.01},
                    {"气压高度遥测", "udp_sensor", "FLT-ALT", "浮点", "m", 0, 20000, 50, 8, 4, 0.1},
                    {"迎角遥测", "udp_sensor", "FLT-AOA", "浮点", "°", -10, 30, 50, 12, 4, 0.01},
                    {"脑电信号采样", "udp_physio", "PHYS-EEG", "浮点", "μV", -200, 200, 256, 16, 2, 0.05},
                    {"心率采样", "udp_physio", "PHYS-HR", "整型", "bpm", 30, 200, 1, 18, 2, 1.0},
                    {"驾驶杆杆量", "udp_pilot", "BEH-STICK", "浮点", "-", -1, 1, 50, 8, 4, 0.001}
            };
            for (Object[] item : ifaces) {
                String channelId = str(item[1]);
                Map<String, Object> channel = queryOne("SELECT CHANNEL_NAME FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("iface_name", item[0]);
                body.put("channel_id", channelId);
                body.put("tag_code", item[2]);
                body.put("data_type", item[3]);
                body.put("unit", item[4]);
                body.put("range_min", item[5]);
                body.put("range_max", item[6]);
                body.put("sample_rate", item[7]);
                body.put("offset_byte", item[8]);
                body.put("length_byte", item[9]);
                body.put("scale", item[10]);
                body.put("status", "启用");
                body.put("remark", channel == null ? "" : str(channel.get("CHANNEL_NAME")));
                saveIface(body);
            }
            log.info("已初始化 {} 条接口元数据", ifaces.length);
        }
        if (count("BDST_CC_PLAN") == 0L) {
            Object[][] plans = {
                    {"空战对抗-座舱全量采集方案", "SC-2026-1118-03", "在线 + 离线", "全量、增量、实时",
                            "按通道", "手动", JSON.toJSONString(List.of("udp_flight", "udp_sensor", "udp_sim", "udp_pilot")),
                            PLAN_DRAFT},
                    {"生理负荷专项采集方案", "SC-2026-1117-01", "在线", "实时", "按通道", "手动",
                            JSON.toJSONString(List.of("udp_physio")), PLAN_DRAFT},
                    {"武器操控复盘采集方案", "SC-2026-1116-01", "离线", "全量", "按数据量", "定时",
                            JSON.toJSONString(List.of("udp_weapon", "udp_sensor")), PLAN_DRAFT}
            };
            for (Object[] plan : plans) {
                jdbc().update("INSERT INTO BDST_CC_PLAN (PLAN_ID, PLAN_NAME, SCENE_CODE, ACCESS_MODE, GATHER_MODES, "
                                + "PRIORITY_POLICY, SCHEDULE_TYPE, CHANNELS, STATE, CHECK_PASSED, VERSION, "
                                + "CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 1, SYSDATE, SYSDATE)",
                        newId("plan"), plan[0], plan[1], plan[2], plan[3], plan[4], plan[5], plan[6], plan[7]);
            }
            log.info("已初始化 {} 个采集方案", plans.length);
        }
    }

    // ==================== F-8 场次 ====================

    public Map<String, Object> sceneList(String keyword, int page, int size) {
        String where = "BDST_CC_SCENE WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            where += " AND (SCENE_CODE LIKE ? OR SUBJECT LIKE ? OR TASK_NAME LIKE ? OR PERSONS LIKE ?)";
            for (int i = 0; i < 4; i++) {
                args.add("%" + keyword + "%");
            }
        }
        Map<String, Object> result = pageQuery("SCENE_ID, SCENE_CODE, DOMAIN_NAME, EXP_DATE, PERIOD_START, PERIOD_END, "
                + "TASK_NAME, TASK_START, TASK_END, SUBJECT, ROUND_NO, CONDITION_TEXT, PERSONS, DEVICES, STATUS, "
                + "REMARK, CREATED_AT", where, "EXP_DATE DESC, SCENE_CODE DESC", args, page, size);
        List<Map<String, Object>> sceneRows = rows(castRows(result.get("rows")));
        for (Map<String, Object> row : sceneRows) {
            row.putIfAbsent("domain", row.get("domain_name"));
        }
        result.put("rows", sceneRows);
        return result;
    }

    public Map<String, Object> sceneOptions() {
        List<Map<String, Object>> list = jdbc().queryForList(
                "SELECT SCENE_CODE, DOMAIN_NAME, SUBJECT, EXP_DATE FROM BDST_CC_SCENE ORDER BY EXP_DATE DESC, SCENE_CODE DESC");
        List<Map<String, Object>> options = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("label", str(item.get("SCENE_CODE")) + " " + str(item.get("SUBJECT")));
            option.put("value", str(item.get("SCENE_CODE")));
            options.add(option);
        }
        return Map.of("options", options);
    }

    public Map<String, Object> saveScene(Map<String, Object> body) {
        String sceneId = str(body.get("scene_id"));
        String domain = str(body.get("domain"));
        String date = str(body.get("date"));
        String task = str(body.get("task"));
        String subject = str(body.get("subject"));
        String persons = str(body.get("persons"));
        String devices = str(body.get("devices"));
        if (domain.isEmpty()) {
            throw new RuntimeException("业务领域不能为空");
        }
        if (date.isEmpty()) {
            throw new RuntimeException("实验日期不能为空");
        }
        if (task.isEmpty()) {
            throw new RuntimeException("实验任务不能为空");
        }
        if (subject.isEmpty()) {
            throw new RuntimeException("实验科目不能为空");
        }
        if (persons.isEmpty() || devices.isEmpty()) {
            throw new RuntimeException("人员信息与设备信息不能为空");
        }
        String periodStart = periodPart(body.get("period"), 0);
        String periodEnd = periodPart(body.get("period"), 1);
        String taskStart = periodPart(body.get("taskPeriod"), 0);
        String taskEnd = periodPart(body.get("taskPeriod"), 1);
        int round = intValue(body.get("round"), 1);
        String conditionText = str(body.get("condition"));
        String remark = str(body.get("remark"));
        String status = str(body.get("status")).isEmpty() ? "待开始" : str(body.get("status"));

        if (sceneId.isEmpty()) {
            String code = nextSceneCode(date);
            jdbc().update("INSERT INTO BDST_CC_SCENE (SCENE_ID, SCENE_CODE, DOMAIN_NAME, EXP_DATE, PERIOD_START, PERIOD_END, "
                            + "TASK_NAME, TASK_START, TASK_END, SUBJECT, ROUND_NO, CONDITION_TEXT, PERSONS, DEVICES, "
                            + "STATUS, REMARK, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                    code, code, domain, date, periodStart, periodEnd, task, taskStart, taskEnd, subject, round,
                    conditionText, persons, devices, status, remark);
            return sceneDetail(code);
        }
        Map<String, Object> exists = queryOne("SELECT SCENE_ID FROM BDST_CC_SCENE WHERE SCENE_ID = ?", sceneId);
        if (exists == null) {
            throw new RuntimeException("场次不存在：" + sceneId);
        }
        jdbc().update("UPDATE BDST_CC_SCENE SET DOMAIN_NAME = ?, EXP_DATE = ?, PERIOD_START = ?, PERIOD_END = ?, TASK_NAME = ?, "
                        + "TASK_START = ?, TASK_END = ?, SUBJECT = ?, ROUND_NO = ?, CONDITION_TEXT = ?, PERSONS = ?, "
                        + "DEVICES = ?, STATUS = ?, REMARK = ?, UPDATED_AT = SYSDATE WHERE SCENE_ID = ?",
                domain, date, periodStart, periodEnd, task, taskStart, taskEnd, subject, round, conditionText, persons,
                devices, status, remark, sceneId);
        return sceneDetail(sceneId);
    }

    public Map<String, Object> sceneDetail(String sceneId) {
        Map<String, Object> scene = queryOne("SELECT * FROM BDST_CC_SCENE WHERE SCENE_ID = ?", sceneId);
        if (scene == null) {
            throw new RuntimeException("场次不存在：" + sceneId);
        }
        Map<String, Object> row = row(scene);
        row.put("domain", row.get("domain_name"));
        return row;
    }

    public void deleteScene(String sceneId) {
        if (sceneId == null || sceneId.isEmpty()) {
            throw new RuntimeException("场次编号不能为空");
        }
        jdbc().update("DELETE FROM BDST_CC_SCENE WHERE SCENE_ID = ?", sceneId);
    }

    /** 复制历史场次：按勾选项继承源场次字段，生成新场次编号 */
    public Map<String, Object> copyScene(Map<String, Object> body) {
        String source = str(body.get("source"));
        Map<String, Object> origin = queryOne("SELECT * FROM BDST_CC_SCENE WHERE SCENE_ID = ?", source);
        if (origin == null) {
            throw new RuntimeException("历史场次不存在：" + source);
        }
        List<String> items = new ArrayList<>();
        Object copyItems = body.get("copyItems");
        if (copyItems instanceof List<?> list) {
            for (Object item : list) {
                items.add(str(item));
            }
        }
        String date = str(body.get("date")).isEmpty() ? str(origin.get("EXP_DATE")) : str(body.get("date"));
        int round = intValue(body.get("round"), 1);
        String persons = str(body.get("persons")).isEmpty() ? str(origin.get("PERSONS")) : str(body.get("persons"));
        String code = nextSceneCode(date);
        jdbc().update("INSERT INTO BDST_CC_SCENE (SCENE_ID, SCENE_CODE, DOMAIN_NAME, EXP_DATE, PERIOD_START, PERIOD_END, "
                        + "TASK_NAME, TASK_START, TASK_END, SUBJECT, ROUND_NO, CONDITION_TEXT, PERSONS, DEVICES, "
                        + "STATUS, REMARK, CREATED_AT, UPDATED_AT) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                code, code, str(origin.get("DOMAIN_NAME")), date,
                str(origin.get("PERIOD_START")), str(origin.get("PERIOD_END")),
                items.contains("实验任务") || items.isEmpty() ? str(origin.get("TASK_NAME")) : "",
                items.contains("任务时段") ? str(origin.get("TASK_START")) : "",
                items.contains("任务时段") ? str(origin.get("TASK_END")) : "",
                items.contains("实验科目") || items.isEmpty() ? str(origin.get("SUBJECT")) : "",
                round,
                items.contains("实验条件") || items.isEmpty() ? str(origin.get("CONDITION_TEXT")) : "",
                persons,
                items.contains("设备信息") || items.isEmpty() ? str(origin.get("DEVICES")) : "",
                "待开始",
                "复制自 " + source + "；" + str(body.get("remark")));
        return sceneDetail(code);
    }

    private String nextSceneCode(String date) {
        String datePart = date == null ? "" : date.replace("-", "");
        String prefix = "SC-" + (datePart.isEmpty() ? new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date()) : datePart) + "-";
        Long total = count("BDST_CC_SCENE WHERE SCENE_CODE LIKE ?", prefix + "%");
        return prefix + String.format("%02d", (total == null ? 0 : total) + 1);
    }

    private String periodPart(Object value, int index) {
        if (value instanceof List<?> list && list.size() > index) {
            return str(list.get(index));
        }
        return "";
    }

    // ==================== F-8 数据标识 ====================

    public Map<String, Object> tagList(String keyword, String category, int page, int size) {
        String where = "BDST_CC_TAG WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            where += " AND (TAG_CODE LIKE ? OR TAG_NAME LIKE ?)";
            args.add("%" + keyword + "%");
            args.add("%" + keyword + "%");
        }
        if (category != null && !category.isEmpty()) {
            where += " AND CATEGORY = ?";
            args.add(category);
        }
        Map<String, Object> result = pageQuery("TAG_ID, TAG_CODE, TAG_NAME, CATEGORY, DATA_TYPE, UNIT, RANGE_MIN, "
                + "RANGE_MAX, SAMPLE_RATE, STATUS, REMARK, CREATED_AT", where, "TAG_CODE", args, page, size);
        result.put("rows", rows(castRows(result.get("rows"))));
        return result;
    }

    public Map<String, Object> saveTag(Map<String, Object> body) {
        String tagId = str(body.get("tag_id"));
        String code = str(body.get("tag_code"));
        String name = str(body.get("tag_name"));
        if (code.isEmpty() || name.isEmpty()) {
            throw new RuntimeException("数据标识编码与名称不能为空");
        }
        Map<String, Object> exists = queryOne("SELECT TAG_ID FROM BDST_CC_TAG WHERE TAG_CODE = ?", code);
        if (exists != null && !str(exists.get("TAG_ID")).equals(tagId)) {
            throw new RuntimeException("数据标识编码已存在：" + code);
        }
        String category = str(body.get("category"));
        String dataType = str(body.get("data_type"));
        String unit = str(body.get("unit"));
        Double rangeMin = nullableDouble(body.get("range_min"));
        Double rangeMax = nullableDouble(body.get("range_max"));
        Double sampleRate = nullableDouble(body.get("sample_rate"));
        String status = str(body.get("status")).isEmpty() ? "启用" : str(body.get("status"));
        String remark = str(body.get("remark"));
        if (tagId.isEmpty()) {
            tagId = newId("tag");
            jdbc().update("INSERT INTO BDST_CC_TAG (TAG_ID, TAG_CODE, TAG_NAME, CATEGORY, DATA_TYPE, UNIT, RANGE_MIN, "
                            + "RANGE_MAX, SAMPLE_RATE, STATUS, REMARK, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                    tagId, code, name, category, dataType, unit, rangeMin, rangeMax, sampleRate, status, remark);
        } else {
            jdbc().update("UPDATE BDST_CC_TAG SET TAG_CODE = ?, TAG_NAME = ?, CATEGORY = ?, DATA_TYPE = ?, UNIT = ?, "
                            + "RANGE_MIN = ?, RANGE_MAX = ?, SAMPLE_RATE = ?, STATUS = ?, REMARK = ?, UPDATED_AT = SYSDATE "
                            + "WHERE TAG_ID = ?",
                    code, name, category, dataType, unit, rangeMin, rangeMax, sampleRate, status, remark, tagId);
        }
        return row(queryOne("SELECT * FROM BDST_CC_TAG WHERE TAG_ID = ?", tagId));
    }

    public void deleteTag(String tagId) {
        jdbc().update("DELETE FROM BDST_CC_TAG WHERE TAG_ID = ?", tagId);
    }

    // ==================== F-9 接口元数据 ====================

    public Map<String, Object> ifaceList(String keyword, String channelId, String status, int page, int size) {
        String where = "BDST_CC_IFACE WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            where += " AND (IFACE_NAME LIKE ? OR TAG_CODE LIKE ?)";
            args.add("%" + keyword + "%");
            args.add("%" + keyword + "%");
        }
        if (channelId != null && !channelId.isEmpty()) {
            where += " AND CHANNEL_ID = ?";
            args.add(channelId);
        }
        if (status != null && !status.isEmpty()) {
            where += " AND STATUS = ?";
            args.add(status);
        }
        Map<String, Object> result = pageQuery("IFACE_ID, IFACE_NAME, CHANNEL_ID, CHANNEL_NAME, TAG_CODE, DATA_TYPE, "
                + "UNIT, RANGE_MIN, RANGE_MAX, SAMPLE_RATE, OFFSET_BYTE, LENGTH_BYTE, SCALE, STATUS, REMARK, CREATED_AT",
                where, "CHANNEL_ID, OFFSET_BYTE", args, page, size);
        result.put("rows", rows(castRows(result.get("rows"))));
        return result;
    }

    public Map<String, Object> saveIface(Map<String, Object> body) {
        String ifaceId = str(body.get("iface_id"));
        String name = str(body.get("iface_name"));
        String channelId = str(body.get("channel_id"));
        if (name.isEmpty()) {
            throw new RuntimeException("接口名称不能为空");
        }
        if (channelId.isEmpty()) {
            throw new RuntimeException("关联通道不能为空");
        }
        Map<String, Object> channel = queryOne("SELECT CHANNEL_ID, CHANNEL_NAME FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (channel == null) {
            throw new RuntimeException("通道不存在：" + channelId);
        }
        String channelName = str(channel.get("CHANNEL_NAME"));
        String tagCode = str(body.get("tag_code"));
        String dataType = str(body.get("data_type"));
        String unit = str(body.get("unit"));
        Double rangeMin = nullableDouble(body.get("range_min"));
        Double rangeMax = nullableDouble(body.get("range_max"));
        Double sampleRate = nullableDouble(body.get("sample_rate"));
        Integer offset = body.get("offset_byte") == null ? null : intValue(body.get("offset_byte"), 0);
        Integer length = body.get("length_byte") == null ? null : intValue(body.get("length_byte"), 0);
        Double scale = nullableDouble(body.get("scale"));
        String status = str(body.get("status")).isEmpty() ? "启用" : str(body.get("status"));
        String remark = str(body.get("remark"));
        if (offset != null && length != null && length > 0) {
            checkOffsetConflict(channelId, ifaceId, offset, length);
        }
        if (ifaceId.isEmpty()) {
            ifaceId = newId("iface");
            jdbc().update("INSERT INTO BDST_CC_IFACE (IFACE_ID, IFACE_NAME, CHANNEL_ID, CHANNEL_NAME, TAG_CODE, DATA_TYPE, "
                            + "UNIT, RANGE_MIN, RANGE_MAX, SAMPLE_RATE, OFFSET_BYTE, LENGTH_BYTE, SCALE, STATUS, REMARK, "
                            + "CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                    ifaceId, name, channelId, channelName, tagCode, dataType, unit, rangeMin, rangeMax, sampleRate,
                    offset, length, scale, status, remark);
        } else {
            jdbc().update("UPDATE BDST_CC_IFACE SET IFACE_NAME = ?, CHANNEL_ID = ?, CHANNEL_NAME = ?, TAG_CODE = ?, "
                            + "DATA_TYPE = ?, UNIT = ?, RANGE_MIN = ?, RANGE_MAX = ?, SAMPLE_RATE = ?, OFFSET_BYTE = ?, "
                            + "LENGTH_BYTE = ?, SCALE = ?, STATUS = ?, REMARK = ?, UPDATED_AT = SYSDATE WHERE IFACE_ID = ?",
                    name, channelId, channelName, tagCode, dataType, unit, rangeMin, rangeMax, sampleRate, offset,
                    length, scale, status, remark, ifaceId);
        }
        return row(queryOne("SELECT * FROM BDST_CC_IFACE WHERE IFACE_ID = ?", ifaceId));
    }

    /** 同一通道内位域不得重叠（地址冲突矩阵） */
    private void checkOffsetConflict(String channelId, String ifaceId, int offset, int length) {
        List<Map<String, Object>> list = jdbc().queryForList(
                "SELECT IFACE_ID, IFACE_NAME, OFFSET_BYTE, LENGTH_BYTE FROM BDST_CC_IFACE "
                        + "WHERE CHANNEL_ID = ? AND OFFSET_BYTE IS NOT NULL AND LENGTH_BYTE IS NOT NULL", channelId);
        for (Map<String, Object> item : list) {
            if (str(item.get("IFACE_ID")).equals(ifaceId)) {
                continue;
            }
            int existOffset = intValue(item.get("OFFSET_BYTE"), 0);
            int existLength = intValue(item.get("LENGTH_BYTE"), 0);
            if (offset < existOffset + existLength && existOffset < offset + length) {
                throw new RuntimeException("位域冲突：字节 " + offset + "~" + (offset + length - 1)
                        + " 与接口「" + str(item.get("IFACE_NAME")) + "」(" + existOffset + "~"
                        + (existOffset + existLength - 1) + ") 重叠");
            }
        }
    }

    public void deleteIface(String ifaceId) {
        jdbc().update("DELETE FROM BDST_CC_IFACE WHERE IFACE_ID = ?", ifaceId);
    }

    /** 批量导入接口元数据：追加（同名跳过）/ 覆盖（同名更新） */
    public Map<String, Object> importIfaces(List<Map<String, Object>> items, String mode) {
        int inserted = 0;
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();
        for (Map<String, Object> item : items) {
            try {
                String name = str(item.get("iface_name"));
                if (name.isEmpty()) {
                    errors.add("存在接口名称为空的行，已跳过");
                    continue;
                }
                Map<String, Object> exists = queryOne(
                        "SELECT IFACE_ID FROM BDST_CC_IFACE WHERE IFACE_NAME = ? AND CHANNEL_ID = ?",
                        name, str(item.get("channel_id")));
                if (exists != null) {
                    if ("覆盖".equals(mode)) {
                        item.put("iface_id", exists.get("IFACE_ID"));
                        saveIface(item);
                        updated++;
                    } else {
                        skipped++;
                    }
                } else {
                    saveIface(item);
                    inserted++;
                }
            } catch (Exception e) {
                errors.add(str(item.get("iface_name")) + "：" + e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("errors", errors);
        return result;
    }

    // ==================== F-10 采集方案 ====================

    public Map<String, Object> planList(String keyword, String state) {
        String where = "BDST_CC_PLAN WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            where += " AND (PLAN_NAME LIKE ? OR SCENE_CODE LIKE ?)";
            args.add("%" + keyword + "%");
            args.add("%" + keyword + "%");
        }
        if (state != null && !state.isEmpty()) {
            where += " AND STATE = ?";
            args.add(state);
        }
        List<Map<String, Object>> list = jdbc().queryForList("SELECT * FROM " + where + " ORDER BY UPDATED_AT DESC", args.toArray());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> row = row(item);
            row.put("channels", parseChannels(str(item.get("CHANNELS"))));
            row.put("channel_count", parseChannels(str(item.get("CHANNELS"))).size());
            row.put("self_check", str(item.get("SELF_CHECK")));
            rows.add(row);
        }
        long published = rows.stream().filter(r -> PLAN_PUBLISHED.equals(str(r.get("state")))).count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", rows.size());
        result.put("published", published);
        return result;
    }

    public Map<String, Object> savePlan(Map<String, Object> body) {
        String planId = str(body.get("plan_id"));
        String name = str(body.get("plan_name"));
        if (name.isEmpty()) {
            throw new RuntimeException("方案名称不能为空");
        }
        String sceneCode = str(body.get("scene_code"));
        String accessMode = str(body.get("access_mode"));
        Object gather = body.get("gather_modes");
        String gatherModes = gather instanceof List<?> list ? String.join("、", list.stream().map(String::valueOf).toList())
                : str(gather);
        if (gatherModes.isEmpty()) {
            throw new RuntimeException("采集方式不能为空");
        }
        String priority = str(body.get("priority_policy")).isEmpty() ? "按通道" : str(body.get("priority_policy"));
        String schedule = str(body.get("schedule_type")).isEmpty() ? "手动" : str(body.get("schedule_type"));
        String cron = str(body.get("cron"));
        List<String> channels = parseChannels(body.get("channels"));
        if (channels.isEmpty()) {
            throw new RuntimeException("请至少选择一个数据源通道");
        }
        String remark = str(body.get("remark"));

        if (planId.isEmpty()) {
            planId = newId("plan");
            jdbc().update("INSERT INTO BDST_CC_PLAN (PLAN_ID, PLAN_NAME, SCENE_CODE, ACCESS_MODE, GATHER_MODES, "
                            + "PRIORITY_POLICY, SCHEDULE_TYPE, CRON_TEXT, CHANNELS, STATE, CHECK_PASSED, VERSION, REMARK, "
                            + "CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 1, ?, SYSDATE, SYSDATE)",
                    planId, name, sceneCode, accessMode, gatherModes, priority, schedule, cron,
                    JSON.toJSONString(channels), PLAN_DRAFT, remark);
        } else {
            Map<String, Object> exists = queryOne("SELECT STATE FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
            if (exists == null) {
                throw new RuntimeException("采集方案不存在：" + planId);
            }
            if (PLAN_PUBLISHED.equals(str(exists.get("STATE")))) {
                throw new RuntimeException("方案已下发，请先撤下再修改");
            }
            jdbc().update("UPDATE BDST_CC_PLAN SET PLAN_NAME = ?, SCENE_CODE = ?, ACCESS_MODE = ?, GATHER_MODES = ?, "
                            + "PRIORITY_POLICY = ?, SCHEDULE_TYPE = ?, CRON_TEXT = ?, CHANNELS = ?, STATE = ?, "
                            + "CHECK_PASSED = 0, VERSION = VERSION + 1, REMARK = ?, UPDATED_AT = SYSDATE WHERE PLAN_ID = ?",
                    name, sceneCode, accessMode, gatherModes, priority, schedule, cron, JSON.toJSONString(channels),
                    PLAN_DRAFT, remark, planId);
        }
        return planDetail(planId);
    }

    public Map<String, Object> planDetail(String planId) {
        Map<String, Object> plan = queryOne("SELECT * FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
        if (plan == null) {
            throw new RuntimeException("采集方案不存在：" + planId);
        }
        Map<String, Object> row = row(plan);
        row.put("channels", parseChannels(str(plan.get("CHANNELS"))));
        return row;
    }

    public void deletePlan(String planId) {
        Map<String, Object> plan = queryOne("SELECT STATE FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
        if (plan == null) {
            return;
        }
        if (PLAN_PUBLISHED.equals(str(plan.get("STATE")))) {
            throw new RuntimeException("方案已下发，请先撤下再删除");
        }
        jdbc().update("DELETE FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
    }

    public Map<String, Object> withdrawPlan(String planId) {
        Map<String, Object> plan = queryOne("SELECT STATE FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
        if (plan == null) {
            throw new RuntimeException("采集方案不存在：" + planId);
        }
        if (!PLAN_PUBLISHED.equals(str(plan.get("STATE")))) {
            throw new RuntimeException("只有已下发的方案才能撤下");
        }
        jdbc().update("UPDATE BDST_CC_PLAN SET STATE = ?, UPDATED_AT = SYSDATE WHERE PLAN_ID = ?", PLAN_WITHDRAWN, planId);
        return planDetail(planId);
    }

    /**
     * 方案自检：通道连通性、端口占用、目录可读、数据库可连、存储空间余量、资源冲突。
     * 任一“连通性/存储”项失败即整体不通过（一票否决）。
     */
    public Map<String, Object> selfCheck(String planId) {
        Map<String, Object> plan = queryOne("SELECT * FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
        if (plan == null) {
            throw new RuntimeException("采集方案不存在：" + planId);
        }
        List<String> channels = parseChannels(str(plan.get("CHANNELS")));
        List<Map<String, Object>> items = new ArrayList<>();
        boolean passed = true;

        Map<String, Map<String, Object>> runtime = new LinkedHashMap<>();
        for (Map<String, Object> item : udpCollectService.listChannels()) {
            runtime.put(str(item.get("channel_id")), item);
        }
        for (String channelId : channels) {
            Map<String, Object> channel = queryOne("SELECT * FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
            if (channel == null) {
                items.add(checkItem("通道连通性", channelId, false, "通道不存在"));
                passed = false;
                continue;
            }
            Map<String, Object> check = checkChannel(channel, runtime.get(channelId));
            items.add(check);
            if (!Boolean.TRUE.equals(check.get("passed"))) {
                passed = false;
            }
        }
        long freeGb = new File(System.getProperty("java.io.tmpdir")).getUsableSpace() / 1024L / 1024L / 1024L;
        boolean storageOk = freeGb >= MIN_FREE_GB;
        items.add(checkItem("存储空间", "本机可用空间", storageOk, storageOk
                ? "可用 " + freeGb + " GB，满足 ≥ " + MIN_FREE_GB + " GB 门限"
                : "可用 " + freeGb + " GB，低于门限 " + MIN_FREE_GB + " GB"));
        if (!storageOk) {
            passed = false;
        }
        List<String> conflicts = planConflicts(planId, channels);
        items.add(checkItem("资源冲突", "同场次已下发方案", conflicts.isEmpty(),
                conflicts.isEmpty() ? "无通道占用冲突" : String.join("；", conflicts)));
        if (!conflicts.isEmpty()) {
            passed = false;
        }

        String json = JSON.toJSONString(items);
        jdbc().update("UPDATE BDST_CC_PLAN SET SELF_CHECK = ?, CHECK_PASSED = ?, CHECK_AT = SYSDATE, STATE = ?, "
                        + "UPDATED_AT = SYSDATE WHERE PLAN_ID = ?",
                json, passed ? 1 : 0, passed ? PLAN_VALIDATED : PLAN_DRAFT, planId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("passed", passed);
        result.put("items", items);
        result.put("checked_at", nowText());
        result.put("plan", planDetail(planId));
        return result;
    }

    private Map<String, Object> checkChannel(Map<String, Object> channel, Map<String, Object> stat) {
        boolean runningFlag = stat != null && Boolean.TRUE.equals(stat.get("running"));
        return probeChannel(channel, runningFlag);
    }



    /** 同场次已下发方案中与当前方案共享通道的冲突清单 */
    private List<String> planConflicts(String planId, List<String> channels) {
        List<String> conflicts = new ArrayList<>();
        List<Map<String, Object>> published = jdbc().queryForList(
                "SELECT PLAN_ID, PLAN_NAME, CHANNELS FROM BDST_CC_PLAN WHERE STATE = ? AND PLAN_ID <> ?",
                PLAN_PUBLISHED, planId == null ? "" : planId);
        for (Map<String, Object> plan : published) {
            List<String> other = parseChannels(str(plan.get("CHANNELS")));
            for (String channel : channels) {
                if (other.contains(channel)) {
                    conflicts.add("通道 " + channel + " 已被方案「" + str(plan.get("PLAN_NAME")) + "」占用");
                }
            }
        }
        return conflicts;
    }

    /** 方案下发：需自检通过 + 无资源冲突（已取消双人授权） */
    public Map<String, Object> publishPlan(String planId, String authorizer) {
        Map<String, Object> plan = queryOne("SELECT * FROM BDST_CC_PLAN WHERE PLAN_ID = ?", planId);
        if (plan == null) {
            throw new RuntimeException("采集方案不存在：" + planId);
        }
        if (PLAN_PUBLISHED.equals(str(plan.get("STATE")))) {
            throw new RuntimeException("方案已下发，无需重复下发");
        }
        // 已取消双人授权：授权人留痕回退为当前登录用户
        if (authorizer == null || authorizer.isEmpty()) {
            authorizer = currentUser();
        }
        if (intValue(plan.get("CHECK_PASSED"), 0) != 1) {
            throw new RuntimeException("方案未通过自检，禁止下发（连通性一票否决）");
        }
        List<String> conflicts = planConflicts(planId, parseChannels(str(plan.get("CHANNELS"))));
        if (!conflicts.isEmpty()) {
            throw new RuntimeException("资源冲突，禁止下发：" + String.join("；", conflicts));
        }
        jdbc().update("UPDATE BDST_CC_PLAN SET STATE = ?, PUBLISHED_AT = SYSDATE, PUBLISHED_BY = ?, UPDATED_AT = SYSDATE "
                + "WHERE PLAN_ID = ?", PLAN_PUBLISHED, authorizer, planId);
        return planDetail(planId);
    }

    private List<String> parseChannels(Object value) {
        List<String> channels = new ArrayList<>();
        if (value == null) {
            return channels;
        }
        if (value instanceof List<?> list) {
            for (Object item : list) {
                String text = str(item);
                if (!text.isEmpty()) {
                    channels.add(text);
                }
            }
            return channels;
        }
        String text = str(value);
        if (text.isEmpty()) {
            return channels;
        }
        try {
            for (Object item : JSON.parseArray(text)) {
                String channel = str(item);
                if (!channel.isEmpty()) {
                    channels.add(channel);
                }
            }
        } catch (Exception e) {
            for (String part : text.split("[,，、\\s]+")) {
                if (!part.isEmpty()) {
                    channels.add(part);
                }
            }
        }
        return channels;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return value instanceof List<?> ? (List<Map<String, Object>>) value : new ArrayList<>();
    }


}
