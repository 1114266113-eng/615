package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.sql.Clob;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 智慧应用中心业务库（hkbdst_db）。
 *
 * <p>负责组件库、数据编排流程、应用页面配置、洞察任务、决策台账等表的建表与初始化，
 * 以及统一的 JDBC/JSON 工具。所有初始化均为幂等：表存在且已有数据时不重复写入。
 */
@Service
public class AppCenterRepository {

    private static final Logger log = LoggerFactory.getLogger(AppCenterRepository.class);
    public static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    private final Object lock = new Object();
    private volatile boolean initialized = false;

    public JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }

    public void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (lock) {
            if (initialized) {
                return;
            }
            JdbcTemplate jt = jdbc();
            createTables(jt);
            ensureInsightColumns(jt);
            seedComponents(jt);
            seedFlows(jt);
            seedApp(jt);
            seedInsights(jt);
            seedDecisions(jt);
            seedAlerts(jt);
            initialized = true;
            log.info("智慧应用中心业务表初始化完成");
        }
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private void createTables(JdbcTemplate jt) {
        exec(jt, "CREATE TABLE BDST_WIDGET_COMPONENT ("
                + "ID VARCHAR(64) NOT NULL, NAME VARCHAR(200), CATEGORY VARCHAR(64), BIZ_DOMAIN VARCHAR(64), "
                + "DEFAULT_DATASET_ID VARCHAR(64), DEFAULT_METADATA_JSON VARCHAR(20000), "
                + "REQUIRED_FIELDS_JSON VARCHAR(20000), CHART_OPTIONS_JSON VARCHAR(20000), "
                + "DEFAULT_CHART_TYPE VARCHAR(32), RENDER_MODE VARCHAR(32), API_PATH VARCHAR(200), "
                + "DESCRIPTION VARCHAR(2000), STATUS VARCHAR(2), SORT_NO INT, CREATION_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_WIDGET_COMPONENT PRIMARY KEY (ID))");
        exec(jt, "CREATE TABLE BDST_DATA_FLOW ("
                + "FLOW_ID VARCHAR(64) NOT NULL, FLOW_NAME VARCHAR(200), BIZ_DOMAIN VARCHAR(64), "
                + "FLOW_TYPE VARCHAR(64), DATASET_ID VARCHAR(64), FLOW_JSON CLOB, "
                + "OUTPUT_SCHEMA_JSON CLOB, STATUS VARCHAR(16), VERSION VARCHAR(32), "
                + "DESCRIPTION VARCHAR(2000), CREATION_DATE TIMESTAMP, LAST_UPDATED_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_DATA_FLOW PRIMARY KEY (FLOW_ID))");
        exec(jt, "CREATE TABLE BDST_DATA_FLOW_RUN ("
                + "RUN_ID VARCHAR(64) NOT NULL, FLOW_ID VARCHAR(64), FLOW_VERSION VARCHAR(32), "
                + "DATASET_ID VARCHAR(64), PARAMS_JSON CLOB, STATUS VARCHAR(16), "
                + "RESULT_JSON CLOB, ROW_COUNT INT, STARTED_AT TIMESTAMP, FINISHED_AT TIMESTAMP, "
                + "ERROR_MSG VARCHAR(2000), CONSTRAINT PK_BDST_DATA_FLOW_RUN PRIMARY KEY (RUN_ID))");
        exec(jt, "CREATE TABLE BDST_APP_SCHEDULE ("
                + "APP_ID VARCHAR(64) NOT NULL, TASK_NAME VARCHAR(200), ENABLED CHAR(1), "
                + "CYCLE VARCHAR(32), CRON VARCHAR(64), START_DATE VARCHAR(32), END_DATE VARCHAR(32), "
                + "CONCURRENCY VARCHAR(32), TIMEOUT_MIN INT, RETRY_COUNT INT, "
                + "NOTIFY_EMAIL VARCHAR(500), REMARK VARCHAR(1000), LAST_UPDATED_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_APP_SCHEDULE PRIMARY KEY (APP_ID))");
        exec(jt, "CREATE TABLE BDST_APP ("
                + "APP_ID VARCHAR(64) NOT NULL, APP_NAME VARCHAR(200), CATEGORY VARCHAR(64), APP_TYPE VARCHAR(32), "
                + "BIZ_DOMAIN VARCHAR(64), DATASET_ID VARCHAR(64), VERSION VARCHAR(32), STATUS VARCHAR(16), "
                + "TEST_PASSED CHAR(1), OWNER VARCHAR(64), DESCRIPTION VARCHAR(2000), VISITS BIGINT, "
                + "CREATION_DATE TIMESTAMP, LAST_UPDATED_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_APP PRIMARY KEY (APP_ID))");
        exec(jt, "CREATE TABLE BDST_APP_PAGE_CONFIG ("
                + "APP_ID VARCHAR(64) NOT NULL, CONFIG_JSON CLOB, VERSION VARCHAR(32), "
                + "STATUS VARCHAR(16), LAST_UPDATED_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_APP_PAGE_CONFIG PRIMARY KEY (APP_ID))");
        exec(jt, "CREATE TABLE BDST_APP_CHANGELOG ("
                + "ID VARCHAR(64) NOT NULL, APP_ID VARCHAR(64), VERSION VARCHAR(32), ACTION_TEXT VARCHAR(64), "
                + "OPERATOR VARCHAR(64), NOTE VARCHAR(2000), SNAPSHOT_JSON CLOB, CREATED_AT TIMESTAMP, "
                + "CONSTRAINT PK_BDST_APP_CHANGELOG PRIMARY KEY (ID))");
        exec(jt, "CREATE TABLE BDST_INSIGHT_TASK ("
                + "TASK_ID VARCHAR(64) NOT NULL, TASK_NAME VARCHAR(200), ANALYSIS_TYPE VARCHAR(32), "
                + "DATASET_ID VARCHAR(64), MIN_CONFIDENCE INT, FORECAST_PERIODS INT, SCHEDULE VARCHAR(64), "
                + "STATUS VARCHAR(16), SUMMARY VARCHAR(2000), RESULT_JSON CLOB, "
                + "LAST_RUN_AT TIMESTAMP, CREATION_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_INSIGHT_TASK PRIMARY KEY (TASK_ID))");
        exec(jt, "CREATE TABLE BDST_DECISION_RECORD ("
                + "DECISION_ID VARCHAR(64) NOT NULL, SOURCE_TYPE VARCHAR(128), SOURCE_APP_ID VARCHAR(64), "
                + "DATASET_NAME VARCHAR(200), PRIORITY VARCHAR(16), TARGET_UNIT VARCHAR(200), "
                + "ACTION_TEXT VARCHAR(2000), SIGNAL VARCHAR(2000), IMPACT VARCHAR(2000), STATUS VARCHAR(32), "
                + "TICKET_NO VARCHAR(64), SLA_HOURS INT, SLA_DEADLINE TIMESTAMP, VERDICT VARCHAR(32), "
                + "MEASURED_VALUE VARCHAR(200), REVIEW_NOTE VARCHAR(2000), CREATION_DATE TIMESTAMP, "
                + "CLOSED_AT TIMESTAMP, CONSTRAINT PK_BDST_DECISION_RECORD PRIMARY KEY (DECISION_ID))");
        exec(jt, "CREATE TABLE BDST_ALERT_EVENT ("
                + "ID VARCHAR(64) NOT NULL, ALERT_LEVEL VARCHAR(16), SOURCE_TYPE VARCHAR(64), TITLE VARCHAR(500), "
                + "DETAIL VARCHAR(2000), TARGET_OBJ_ID VARCHAR(64), ACKNOWLEDGED CHAR(1), "
                + "LINKED_DECISION_ID VARCHAR(64), CREATED_AT TIMESTAMP, "
                + "CONSTRAINT PK_BDST_ALERT_EVENT PRIMARY KEY (ID))");
        exec(jt, "CREATE TABLE BDST_RULE_ASSET ("
                + "ID VARCHAR(64) NOT NULL, NAME VARCHAR(200), BIZ_DOMAIN VARCHAR(64), EXPR VARCHAR(2000), "
                + "VERSION VARCHAR(32), ACCURACY VARCHAR(32), COVERAGE VARCHAR(32), STATUS VARCHAR(16), "
                + "FLOW_ID VARCHAR(64), CREATION_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_RULE_ASSET PRIMARY KEY (ID))");
        exec(jt, "CREATE TABLE BDST_TAG_ASSET ("
                + "CODE VARCHAR(64) NOT NULL, NAME VARCHAR(200), TAG_TYPE VARCHAR(32), TAG_LEVEL VARCHAR(64), "
                + "VERSION VARCHAR(32), OWNER VARCHAR(64), COUNT_VALUE BIGINT, STATUS VARCHAR(16), "
                + "RULE_EXPR VARCHAR(2000), CREATION_DATE TIMESTAMP, "
                + "CONSTRAINT PK_BDST_TAG_ASSET PRIMARY KEY (CODE))");
    }

    private void exec(JdbcTemplate jt, String sql) {
        try {
            jt.execute(sql);
        } catch (Exception e) {
            // 表已存在时忽略
        }
    }

    /** 洞察任务补充真实数据表与字段口径列（幂等） */
    private void ensureInsightColumns(JdbcTemplate jt) {
        exec(jt, "ALTER TABLE BDST_INSIGHT_TASK ADD DATASET_TABLE VARCHAR(200)");
        exec(jt, "ALTER TABLE BDST_INSIGHT_TASK ADD ANALYSIS_FIELDS VARCHAR(1000)");
    }

    private void seedComponents(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_WIDGET_COMPONENT", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        insertComponent(jt, "cmp_rd_kpi", "研发任务运行基线 KPI 总览", "指标总览", "研发过程管理域",
                "ds_rd_proc_v1", List.of("计划节点", "任务类型", "超期天数"), List.of("任务类型"),
                List.of("kpi", "bar", "line"), "kpi", "standard",
                "以 4 张指标卡呈现有效任务规模、按期完成率、平均超期天数与高风险对象数，并给出任务类型占比。", 1);
        insertComponent(jt, "cmp_rd_overdue", "高风险任务对象与阈值预警", "对象锁定", "研发过程管理域",
                "ds_rd_proc_v1", List.of("综合风险分", "风险等级", "任务聚类标签"), List.of("综合风险分"),
                List.of("table", "list"), "table", "standard",
                "按综合风险分阈值锁定高风险任务对象，支持按评分/规则命中/最近异常日期排序，并联动任务清单。", 2);
        insertComponent(jt, "cmp_cross_heatmap", "维度交叉密度矩阵", "偏差与分布", "研发过程管理域",
                "ds_rd_proc_v1", List.of("计划节点", "任务类型", "超期天数"), List.of("计划节点", "任务类型"),
                List.of("heatmap"), "heatmap", "contract",
                "以计划节点 × 任务类型交叉热力矩阵定位超期密度最高的业务区域，并输出热点解读。", 3);
        insertComponent(jt, "cmp_rd_trend", "按期率趋势与结构诊断决策卡", "趋势研判", "研发过程管理域",
                "ds_rd_proc_v1", List.of("计划节点", "任务类型", "超期天数"), List.of("计划完成日期"),
                List.of("line", "area"), "line", "standard",
                "输出任务按期完成率趋势、任务结构演变与结构性诊断结论，并联动 What-If 优化推演。", 4);
    }

    private void insertComponent(JdbcTemplate jt, String id, String name, String category, String domain,
            String datasetId, List<String> metadata, List<String> required, List<String> charts,
            String defaultChart, String renderMode, String desc, int sort) {
        try {
            jt.update("INSERT INTO BDST_WIDGET_COMPONENT (ID, NAME, CATEGORY, BIZ_DOMAIN, DEFAULT_DATASET_ID, "
                            + "DEFAULT_METADATA_JSON, REQUIRED_FIELDS_JSON, CHART_OPTIONS_JSON, DEFAULT_CHART_TYPE, "
                            + "RENDER_MODE, API_PATH, DESCRIPTION, STATUS, SORT_NO, CREATION_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, name, category, domain, datasetId, json(metadata), json(required), json(charts),
                    defaultChart, renderMode, "/api/widgets/" + id, desc, "20", sort,
                    new java.sql.Timestamp(System.currentTimeMillis()));
        } catch (Exception e) {
            log.warn("初始化组件失败 {}: {}", id, e.getMessage());
        }
    }

    private void seedFlows(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_DATA_FLOW", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        seedFlow(jt, "flow_rd_kpi", "研发任务 KPI 基线流程", "cmp_rd_kpi", "KPI 结果");
        seedFlow(jt, "flow_rd_overdue", "高风险任务对象识别流程", "cmp_rd_overdue", "风险对象清单");
        seedFlow(jt, "flow_rd_heatmap", "节点×类型超期密度流程", "cmp_cross_heatmap", "热力矩阵");
        seedFlow(jt, "flow_rd_trend", "按期率趋势与结构诊断流程", "cmp_rd_trend", "趋势诊断");
    }

    private void seedFlow(JdbcTemplate jt, String id, String name, String componentId, String outputLabel) {
        try {
            Map<String, Object> flow = new LinkedHashMap<>();
            List<Map<String, Object>> nodes = new ArrayList<>();
            nodes.add(node("start", "start", "开始", 100, 120));
            nodes.add(node("source", "source", "研发任务基线数据集", 300, 120));
            nodes.add(node("compute", "compute", "指标计算 / 规则判定", 520, 120));
            nodes.add(node("output", "output", outputLabel, 740, 120));
            List<Map<String, Object>> edges = new ArrayList<>();
            edges.add(edge("start", "source"));
            edges.add(edge("source", "compute"));
            edges.add(edge("compute", "output"));
            flow.put("nodes", nodes);
            flow.put("edges", edges);
            Map<String, Object> schema = new LinkedHashMap<>();
            schema.put("componentId", componentId);
            schema.put("outputKey", componentId.replace("cmp_", "") + "_result");
            schema.put("fields", List.of("taskId", "planNode", "taskType", "riskScore", "overdueDays"));
            jt.update("INSERT INTO BDST_DATA_FLOW (FLOW_ID, FLOW_NAME, BIZ_DOMAIN, FLOW_TYPE, DATASET_ID, FLOW_JSON, "
                            + "OUTPUT_SCHEMA_JSON, STATUS, VERSION, DESCRIPTION, CREATION_DATE, LAST_UPDATED_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, name, "研发过程管理域", componentId, "ds_rd_proc_v1", json(flow), json(schema),
                    "已发布", "v1.0", "智慧应用中心默认数据编排流程", ts(), ts());
        } catch (Exception e) {
            log.warn("初始化数据流程失败 {}: {}", id, e.getMessage());
        }
    }

    private Map<String, Object> node(String id, String type, String label, int x, int y) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("type", type);
        m.put("label", label);
        m.put("x", x);
        m.put("y", y);
        return m;
    }

    private Map<String, Object> edge(String source, String target) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", source + "_" + target);
        m.put("source", source);
        m.put("target", target);
        return m;
    }

    private void seedApp(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_APP", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        try {
            jt.update("INSERT INTO BDST_APP (APP_ID, APP_NAME, CATEGORY, APP_TYPE, BIZ_DOMAIN, DATASET_ID, VERSION, "
                            + "STATUS, TEST_PASSED, OWNER, DESCRIPTION, VISITS, CREATION_DATE, LAST_UPDATED_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    "app_rd_process", "研发过程运行趋势分析", "研发过程管理", "dashboard", "研发过程管理域",
                    "ds_rd_proc_v1", "v1.0", "已发布", "1", "张工",
                    "研发计划节点执行监测、任务超期识别与责任单位履约分析", 1842L, ts(), ts());

            Map<String, Object> config = new LinkedHashMap<>();
            config.put("datasetId", "ds_rd_proc_v1");
            List<Map<String, Object>> slots = new ArrayList<>();
            slots.add(slot("slot_1", "区块 A · 左上槽位 (12列)", 12, "cmp_rd_kpi", "flow_rd_kpi"));
            slots.add(slot("slot_2", "区块 B · 右上槽位 (12列)", 12, "cmp_rd_overdue", "flow_rd_overdue"));
            slots.add(slot("slot_3", "区块 C · 中部全宽槽位 (24列)", 24, "cmp_cross_heatmap", "flow_rd_heatmap"));
            slots.add(slot("slot_4", "区块 D · 底部全宽槽位 (24列)", 24, "cmp_rd_trend", "flow_rd_trend"));
            Map<String, Object> form = new LinkedHashMap<>();
            form.put("fields", List.of(
                    field("planNodes", "计划节点", "checkbox", List.of("方案", "初样", "详细设计", "试制", "验证", "鉴定"), List.of("方案", "初样", "详细设计", "试制", "验证", "鉴定")),
                    field("taskTypes", "任务类型", "checkbox", List.of("设计", "仿真", "试验", "评审", "文档"), List.of("设计", "仿真", "试验", "评审", "文档")),
                    field("dateWindow", "统计时间窗口", "radio", List.of("近3个月", "近6个月", "近12个月"), "近12个月"),
                    field("threshold", "综合风险分阈值", "slider", List.of(), 75),
                    field("metadata", "输出元数据字段", "metadata", List.of(), List.of("计划节点", "任务类型", "超期天数"))
            ));
            config.put("form", form);
            List<Map<String, Object>> steps = new ArrayList<>();
            steps.add(step(1, "选择分析范围", "按业务维度筛选本次分析的数据范围与时间窗口。",
                    List.of("planNodes", "taskTypes", "dateWindow"), false));
            steps.add(step(2, "确认阈值与输出口径", "调整风险阈值与输出字段，可直接跳过使用默认口径。",
                    List.of("threshold", "metadata"), true));
            config.put("steps", steps);
            Map<String, Object> outputs = new LinkedHashMap<>();
            outputs.put("dashboard", true);
            outputs.put("api", Map.of("enabled", true, "path", "/data/AppAnalyze.json"));
            outputs.put("report", Map.of("enabled", true, "template", "研发过程运行趋势分析报告", "exportable", true));
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("templateId", "tpl_four_zone");
            result.put("slots", slots);
            result.put("outputs", outputs);
            config.put("result", result);

            jt.update("INSERT INTO BDST_APP_PAGE_CONFIG (APP_ID, CONFIG_JSON, VERSION, STATUS, LAST_UPDATED_DATE) "
                    + "VALUES (?,?,?,?,?)", "app_rd_process", json(config), "v1.0", "已发布", ts());
            jt.update("INSERT INTO BDST_APP_CHANGELOG (ID, APP_ID, VERSION, ACTION_TEXT, OPERATOR, NOTE, SNAPSHOT_JSON, CREATED_AT) "
                            + "VALUES (?,?,?,?,?,?,?,?)",
                    "CHG-" + System.currentTimeMillis(), "app_rd_process", "v1.0", "发布", "system",
                    "初始化页面配置", json(config), ts());
        } catch (Exception e) {
            log.warn("初始化应用页面配置失败: {}", e.getMessage());
        }
    }

    private Map<String, Object> slot(String key, String label, int span, String componentId, String flowId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("slotKey", key);
        m.put("slotLabel", label);
        m.put("span", span);
        m.put("componentId", componentId);
        m.put("flowId", flowId);
        m.put("flowVersion", "v1.0");
        m.put("outputKey", componentId.replace("cmp_", "") + "_result");
        m.put("datasetId", "ds_rd_proc_v1");
        m.put("metadataKeys", List.of("计划节点", "任务类型", "超期天数"));
        m.put("config", Map.of("threshold", 75, "sortBy", "riskScore"));
        return m;
    }

    private Map<String, Object> field(String key, String label, String type, List<String> options, Object def) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("type", type);
        m.put("options", options);
        m.put("default", def);
        m.put("required", !"metadata".equals(type));
        m.put("targetSlots", List.of());
        return m;
    }

    private Map<String, Object> step(int no, String title, String desc, List<String> fields, boolean skippable) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("no", no);
        m.put("title", title);
        m.put("desc", desc);
        m.put("fieldKeys", fields);
        m.put("skippable", skippable);
        return m;
    }

    private void seedInsights(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_INSIGHT_TASK", Integer.class);
        if (count == null || count == 0) {
            insertInsight(jt, "INS-2026-001", "研发过程任务超期隐含模式挖掘", "模式挖掘", "ds_rd_proc_v1", 80, 3,
                    "单次手动运行", "已完成", "命中 3 条高风险模式（验证阶段试验、跨单位协同、评审文档堆积）",
                    null, null);
            insertInsight(jt, "INS-2026-002", "工程更改单评审闭环时长趋势预测", "趋势预测", "ds_eng_review_v1", 85, 3,
                    "每周一 02:00 定时巡检", "已完成", "已突破 5.0 天红线，预计未来 3 期继续攀升",
                    null, null);
            insertInsight(jt, "INS-2026-003", "门户夜间异常访问与低活模块模式识别", "模式挖掘", "ds_portal_log_v1", 90, 3,
                    "单次手动运行", "已完成", "识别夜间高频异常会话与低活跃模块",
                    null, null);
            insertInsight(jt, "INS-2026-004", "研发任务按期完成率基线偏离趋势预测", "趋势预测", "ds_rd_proc_v1", 80, 6,
                    "每月 1 日 03:00 定时巡检", "已完成", "连续 6 期低于 80% 考核基线",
                    null, null);
        }
        seedFlightInsights(jt);
    }

    /** 飞控遥测表的真实洞察任务（按任务编号幂等补齐） */
    private void seedFlightInsights(JdbcTemplate jt) {
        insertInsightIfAbsent(jt, "INS-FC-001", "飞控遥测电池与告警模式挖掘", "模式挖掘", "flight_control_data", 80, 3,
                "单次手动运行", "草稿", "基于 FLIGHT_CONTROL_DATA 挖掘低电压、告警码与弱链路模式",
                "FLIGHT_CONTROL_DATA", "bat_volt,warn_code,link_rssi,gps_fix,flight_mode");
        insertInsightIfAbsent(jt, "INS-FC-002", "飞控电池余量趋势预测", "趋势预测", "flight_control_data", 80, 3,
                "每周一 02:00 定时巡检", "草稿", "按遥测帧序列预测电池余量变化趋势",
                "FLIGHT_CONTROL_DATA", "bat_volt,bat_remain,data_ts,flight_no");
    }

    private void insertInsightIfAbsent(JdbcTemplate jt, String id, String name, String type, String datasetId,
            int minConfidence, int periods, String schedule, String status, String summary,
            String datasetTable, String analysisFields) {
        try {
            Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_INSIGHT_TASK WHERE TASK_ID = ?",
                    Integer.class, id);
            if (count != null && count > 0) {
                return;
            }
            jt.update("INSERT INTO BDST_INSIGHT_TASK (TASK_ID, TASK_NAME, ANALYSIS_TYPE, DATASET_ID, MIN_CONFIDENCE, "
                            + "FORECAST_PERIODS, SCHEDULE, STATUS, SUMMARY, RESULT_JSON, LAST_RUN_AT, CREATION_DATE, "
                            + "DATASET_TABLE, ANALYSIS_FIELDS) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, name, type, datasetId, minConfidence, periods, schedule, status, summary, null, null, ts(),
                    datasetTable, analysisFields);
        } catch (Exception e) {
            log.warn("初始化飞控洞察任务失败 {}: {}", id, e.getMessage());
        }
    }

    private void insertInsight(JdbcTemplate jt, String id, String name, String type, String datasetId,
            int minConfidence, int periods, String schedule, String status, String summary,
            String datasetTable, String analysisFields) {
        try {
            jt.update("INSERT INTO BDST_INSIGHT_TASK (TASK_ID, TASK_NAME, ANALYSIS_TYPE, DATASET_ID, MIN_CONFIDENCE, "
                            + "FORECAST_PERIODS, SCHEDULE, STATUS, SUMMARY, RESULT_JSON, LAST_RUN_AT, CREATION_DATE, "
                            + "DATASET_TABLE, ANALYSIS_FIELDS) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, name, type, datasetId, minConfidence, periods, schedule, status, summary, null, ts(), ts(),
                    datasetTable, analysisFields);
        } catch (Exception e) {
            log.warn("初始化洞察任务失败 {}: {}", id, e.getMessage());
        }
    }

    private void seedAlerts(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_ALERT_EVENT", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        insertAlert(jt, "ALT-2026-001", "danger", "阈值预警（研发过程）",
                "验证阶段设计类任务超期密度突破红线",
                "计划节点=验证 且 任务类型=设计 的组合超期率 42.6%，超过 35% 阈值", "TASK-VERIFY-DESIGN");
        insertAlert(jt, "ALT-2026-002", "warning", "阈值预警（研发过程）",
                "跨单位协同任务长尾滞留超过 14 天",
                "结构强度研究所履约任务平均滞留 16.2 天，超过 14 天预警线", "UNIT-STRENGTH");
        insertAlert(jt, "ALT-2026-003", "danger", "阈值预警（运行监控）",
                "按期完成率连续三期低于 80% 考核基线",
                "近 3 个月按期完成率 77.0% / 78.2% / 76.5%，均低于 80% 基线", "KPI-ONTIME");
    }

    private void insertAlert(JdbcTemplate jt, String id, String level, String sourceType, String title,
            String detail, String targetObjId) {
        try {
            jt.update("INSERT INTO BDST_ALERT_EVENT (ID, ALERT_LEVEL, SOURCE_TYPE, TITLE, DETAIL, TARGET_OBJ_ID, "
                            + "ACKNOWLEDGED, LINKED_DECISION_ID, CREATED_AT) VALUES (?,?,?,?,?,?,?,?,?)",
                    id, level, sourceType, title, detail, targetObjId, "0", null, ts());
        } catch (Exception e) {
            log.warn("初始化预警事件失败 {}: {}", id, e.getMessage());
        }
    }

    private void seedDecisions(JdbcTemplate jt) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_DECISION_RECORD", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        insertDecision(jt, "DEC-20261201-01", "自动化流程触发（运行态）", "app_rd_process", "研发过程_计划与任务_治理v2",
                "高", "飞控系统研究所", "对 FMC-200、IMA-800 验证阶段试验与评审任务开展专项排期复核",
                "验证阶段×试验任务超期率 2.4 倍", "预计提前拦截 35% 以上节点延期风险", "待督办落实", null, null, null, null, null);
        insertDecision(jt, "DEC-20261128-02", "应用结果页下发（运行态）", "app_rd_process", "研发过程_计划与任务_治理v2",
                "高", "机电事业部 / 座舱显示研究所", "跨单位协同任务启用 T+5 天自动督办，压缩长尾滞留",
                "跨单位任务平均滞留 14 天", "长尾滞留缩短约 40%", "已下发执行", "SUP-20261128-02", 72, null, null, null);
        insertDecision(jt, "DEC-20261126-03", "自动化流程触发（运行态）", "app_eng_review", "工程管理_评审与变更_治理v1",
                "中", "工程管理部 / 质量与适航部", "机载软件类更改评审前置检查单补齐",
                "机载软件类更改评审前置检查完成率 61%", "评审一次通过率提升 8pct", "已完成闭环", "SUP-20261126-03", 72,
                "达标", "一次通过率 78%", "已补齐检查单并完成复盘");
        insertDecision(jt, "DEC-20261124-04", "阈值预警确认（门户）", "app_portal_ops", "研发协同工具_调用与活跃日志_治理v1",
                "低", "平台运营 / 机电事业部", "按单位画像向低活跃单位定向推广试验数据管理模块",
                "模块月活低于 200 次", "低活跃模块覆盖率提升 20%", "待督办落实", null, null, null, null, null);
    }

    private void insertDecision(JdbcTemplate jt, String id, String sourceType, String appId, String datasetName,
            String priority, String targetUnit, String action, String signal, String impact, String status,
            String ticketNo, Integer slaHours, String verdict, String measured, String reviewNote) {
        try {
            jt.update("INSERT INTO BDST_DECISION_RECORD (DECISION_ID, SOURCE_TYPE, SOURCE_APP_ID, DATASET_NAME, "
                            + "PRIORITY, TARGET_UNIT, ACTION_TEXT, SIGNAL, IMPACT, STATUS, TICKET_NO, SLA_HOURS, "
                            + "SLA_DEADLINE, VERDICT, MEASURED_VALUE, REVIEW_NOTE, CREATION_DATE, CLOSED_AT) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, sourceType, appId, datasetName, priority, targetUnit, action, signal, impact, status,
                    ticketNo, slaHours, null, verdict, measured, reviewNote, ts(), ts());
        } catch (Exception e) {
            log.warn("初始化决策记录失败 {}: {}", id, e.getMessage());
        }
    }

    public static String json(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parse(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return MAPPER.readValue(json, LinkedHashMap.class);
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    public static String str(Object value) {
        return value == null ? "" : value.toString();
    }

    public static java.sql.Timestamp ts() {
        return new java.sql.Timestamp(System.currentTimeMillis());
    }

    public static String clob(ResultSet rs, String column) {
        try {
            Clob c = rs.getClob(column);
            if (c == null) {
                return "";
            }
            return c.getSubString(1, (int) c.length());
        } catch (Exception e) {
            try {
                return rs.getString(column);
            } catch (Exception ex) {
                return "";
            }
        }
    }

    public static Map<String, Object> row(ResultSet rs) {
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            ResultSetMetaData md = rs.getMetaData();
            for (int i = 1; i <= md.getColumnCount(); i++) {
                String label = md.getColumnLabel(i);
                Object value = rs.getObject(i);
                if (value instanceof Clob c) {
                    value = c.getSubString(1, (int) c.length());
                }
                m.put(label.toLowerCase(), value);
            }
            return m;
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }
}
