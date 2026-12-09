package com.sunsheen.hearken.hkbdst.analysis.service;

import java.sql.Date;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 研发任务基线数据集（分析结果组件库数据底座）。
 *
 * <p>三块分析组件（KPI 总览 / 高风险任务对象 / 模式发现）共用 hkbdst_db 的 BDST_RD_TASK 表。
 * 表不存在时按固定随机种子生成 1500 条研发任务样本（含 6% 清洗异常样本），
 * 后续所有指标、阈值预警、热力/聚类/模式洞察均由该表实时计算。
 */
@Service
public class RdTaskDatasetService {

    private static final Logger log = LoggerFactory.getLogger(RdTaskDatasetService.class);

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    public static final String TABLE = "BDST_RD_TASK";

    /** 数据参考日：样本计划完成日期分布在该日期之前一年内 */
    public static final LocalDate REFERENCE_DATE = LocalDate.of(2026, 11, 30);

    /** 计划节点（与二期统一字典一致） */
    public static final String[] NODES = {"方案", "初样", "详细设计", "试制", "验证", "鉴定"};
    /** 任务类型 */
    public static final String[] TASK_TYPES = {"设计", "仿真", "试验", "评审", "文档"};

    private static final String[] STATUS_DONE = {"已完成", "已延期", "进行中", "已取消"};

    private static final double[] NODE_WEIGHTS = {0.14, 0.16, 0.18, 0.16, 0.24, 0.12};
    private static final int[] NODE_POINTS = {0, 2, 4, 6, 10, 8};
    private static final double[] TYPE_WEIGHTS = {0.30, 0.18, 0.20, 0.18, 0.14};
    private static final int[] TYPE_POINTS = {2, 0, 9, 6, 3};

    private static final String[] ANOMALY_TYPES = {"日期倒挂", "编号冲突", "字典不一致"};

    private static final Project[] PROJECTS = {
            new Project("PRJ-FMC200-02", "FMC-200 飞控计算机", "飞控系统研究所", 0.86),
            new Project("PRJ-IMA800-01", "IMA-800 综合航电平台", "航电研发中心", 0.82),
            new Project("PRJ-HUD60-01", "HUD-60 平视显示器", "座舱显示研究所", 0.75),
            new Project("PRJ-DAU50-03", "DAU-50 数据采集单元", "机电事业部", 0.71),
            new Project("PRJ-APS200-01", "APS-200 大气数据系统", "传感器研究所", 0.84),
            new Project("PRJ-WCC100-04", "WCC-100 机载无线通信", "通信导航研究所", 0.80),
            new Project("PRJ-EFB30-02", "EFB-30 电子飞行包", "软件工程中心", 0.88),
            new Project("PRJ-TMS70-01", "TMS-70 任务管理系统", "系统总体部", 0.83),
    };

    /** 跨单位协同时的协作单位 */
    private static final String[] EXTRA_UNITS = {
            "飞控系统研究所", "航电研发中心", "座舱显示研究所", "机电事业部",
            "质量与适航部", "传感器研究所", "通信导航研究所", "软件工程中心",
            "系统总体部", "结构强度研究所"
    };

    private static final Map<String, Double> UNIT_RATES = new LinkedHashMap<>();
    static {
        UNIT_RATES.put("飞控系统研究所", 0.86);
        UNIT_RATES.put("航电研发中心", 0.82);
        UNIT_RATES.put("座舱显示研究所", 0.75);
        UNIT_RATES.put("机电事业部", 0.71);
        UNIT_RATES.put("质量与适航部", 0.78);
        UNIT_RATES.put("传感器研究所", 0.84);
        UNIT_RATES.put("通信导航研究所", 0.80);
        UNIT_RATES.put("软件工程中心", 0.88);
        UNIT_RATES.put("系统总体部", 0.83);
        UNIT_RATES.put("结构强度研究所", 0.76);
    }

    @Autowired
    private DynamicDataSourceConfig dataSources;

    private final Object initLock = new Object();
    private volatile boolean initialized = false;

    /** 确保数据集表已存在；首次访问时建表并写入基线样本 */
    private void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (initLock) {
            if (initialized) {
                return;
            }
            JdbcTemplate jt = jdbc();
            if (!tableExists(jt)) {
                createTable(jt);
                seed(jt);
                log.info("研发任务基线数据集初始化完成：{} 条任务样本（含异常样本）", 1500);
            }
            initialized = true;
        }
    }

    /** 查询全部任务 */
    public List<RdTask> loadTasks() {
        ensureInitialized();
        String sql = "SELECT TASK_ID, PROJECT_CODE, PROJECT_NAME, TASK_NAME, PLAN_NODE, TASK_TYPE, "
                + "RESP_UNIT, DEV_ROLE, TASK_STATUS, PLAN_START_DATE, PLAN_FINISH_DATE, "
                + "ACTUAL_START_DATE, ACTUAL_FINISH_DATE, OVERDUE_DAYS, RISK_SCORE, RISK_LEVEL, "
                + "CLUSTER_LABEL, IS_ANOMALY, ANOMALY_TYPE, ANOMALY_FIELD, ANOMALY_REASON, ANOMALY_SUGGESTION "
                + "FROM " + TABLE;
        return jdbc().query(sql, (ResultSet rs, int rowNum) -> {
            RdTask t = new RdTask();
            t.taskId = rs.getString(1);
            t.projectCode = rs.getString(2);
            t.projectName = rs.getString(3);
            t.taskName = rs.getString(4);
            t.planNode = rs.getString(5);
            t.taskType = rs.getString(6);
            t.respUnit = rs.getString(7);
            t.devRole = rs.getString(8);
            t.taskStatus = rs.getString(9);
            t.planStart = toLocalDate(rs.getDate(10));
            t.planFinish = toLocalDate(rs.getDate(11));
            t.actualStart = toLocalDate(rs.getDate(12));
            t.actualFinish = toLocalDate(rs.getDate(13));
            t.overdueDays = rs.getInt(14);
            t.riskScore = rs.getDouble(15);
            t.riskLevel = rs.getString(16);
            t.clusterLabel = rs.getString(17);
            t.anomaly = "1".equals(rs.getString(18));
            t.anomalyType = rs.getString(19);
            t.anomalyField = rs.getString(20);
            t.anomalyReason = rs.getString(21);
            t.anomalySuggestion = rs.getString(22);
            return t;
        });
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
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

    private boolean tableExists(JdbcTemplate jt) {
        try {
            jt.queryForObject("SELECT COUNT(*) FROM " + TABLE, Integer.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void createTable(JdbcTemplate jt) {
        jt.execute("CREATE TABLE " + TABLE + " ("
                + "TASK_ID VARCHAR(64) NOT NULL, "
                + "PROJECT_CODE VARCHAR(64), "
                + "PROJECT_NAME VARCHAR(128), "
                + "TASK_NAME VARCHAR(255), "
                + "PLAN_NODE VARCHAR(32), "
                + "TASK_TYPE VARCHAR(32), "
                + "RESP_UNIT VARCHAR(128), "
                + "DEV_ROLE VARCHAR(32), "
                + "TASK_STATUS VARCHAR(32), "
                + "PLAN_START_DATE DATE, "
                + "PLAN_FINISH_DATE DATE, "
                + "ACTUAL_START_DATE DATE, "
                + "ACTUAL_FINISH_DATE DATE, "
                + "OVERDUE_DAYS INTEGER, "
                + "RISK_SCORE DECIMAL(5,1), "
                + "RISK_LEVEL VARCHAR(16), "
                + "CLUSTER_LABEL VARCHAR(32), "
                + "IS_ANOMALY CHAR(1), "
                + "ANOMALY_TYPE VARCHAR(32), "
                + "ANOMALY_FIELD VARCHAR(64), "
                + "ANOMALY_REASON VARCHAR(500), "
                + "ANOMALY_SUGGESTION VARCHAR(500), "
                + "CONSTRAINT PK_BDST_RD_TASK PRIMARY KEY (TASK_ID))");
        jt.execute("CREATE INDEX IDX_BDST_RD_TASK_NODE ON " + TABLE + " (PLAN_NODE, TASK_TYPE)");
        jt.execute("CREATE INDEX IDX_BDST_RD_TASK_PROJECT ON " + TABLE + " (PROJECT_CODE)");
    }

    /** 固定种子生成基线样本，保证不同环境与多次重建得到同一套数据 */
    private void seed(JdbcTemplate jt) {
        Random rnd = new Random(20261203L);
        List<Object[]> rows = new ArrayList<>();
        for (int i = 1; i <= 1500; i++) {
            Project project = PROJECTS[rnd.nextInt(PROJECTS.length)];
            String node = weighted(rnd, NODES, NODE_WEIGHTS);
            String type = weighted(rnd, TASK_TYPES, TYPE_WEIGHTS);
            String unit = rnd.nextDouble() < 0.82 ? project.unit : EXTRA_UNITS[rnd.nextInt(EXTRA_UNITS.length)];
            String role = roleOf(type);
            String taskId = String.format("TSK-2026-%05d", i);

            LocalDate planFinish = REFERENCE_DATE.minusDays(5 + rnd.nextInt(350));
            LocalDate planStart = planFinish.minusDays(10 + rnd.nextInt(50));

            String status;
            LocalDate actualStart = null;
            LocalDate actualFinish = null;
            int overdue = 0;

            // 关键节点/试验评审类任务更易延期，形成节点×类型判别模式
            double delayProb = 0.12
                    + ("验证".equals(node) ? 0.09 : 0)
                    + ("鉴定".equals(node) ? 0.05 : 0)
                    + ("试验".equals(type) ? 0.05 : 0)
                    + ("评审".equals(type) ? 0.04 : 0)
                    + ("文档".equals(type) ? 0.04 : 0);
            double cancelProb = 0.05;
            double ongoingProb = 0.20;
            double doneProb = Math.max(0.35, 1 - delayProb - cancelProb - ongoingProb);

            double r = rnd.nextDouble();
            if (r < doneProb) {
                status = STATUS_DONE[0];
                actualStart = planStart.plusDays(1 + rnd.nextInt(4));
                double onTimeProb = unitRate(unit) - nodePenalty(node) - typePenalty(type);
                boolean onTime = rnd.nextDouble() < onTimeProb;
                if (onTime) {
                    actualFinish = planFinish.minusDays(1 + rnd.nextInt(12));
                    if (actualFinish.isBefore(actualStart)) {
                        actualFinish = actualStart.plusDays(rnd.nextInt(3));
                    }
                    overdue = 0;
                } else {
                    overdue = 2 + (int) Math.round(Math.pow(rnd.nextDouble(), 2) * 30);
                    if (isReviewOrDoc(type)) {
                        overdue = (int) Math.round(overdue * 1.8);
                    }
                    actualFinish = planFinish.plusDays(overdue);
                    if (actualFinish.isAfter(REFERENCE_DATE)) {
                        actualFinish = REFERENCE_DATE;
                        overdue = (int) Math.max(0, ChronoUnit.DAYS.between(planFinish, actualFinish));
                    }
                }
            } else if (r < doneProb + delayProb) {
                status = STATUS_DONE[1];
                if (planFinish.isAfter(REFERENCE_DATE.minusDays(2))) {
                    planFinish = REFERENCE_DATE.minusDays(2 + rnd.nextInt(30));
                    planStart = planFinish.minusDays(10 + rnd.nextInt(50));
                }
                overdue = 3 + (int) Math.min(90, Math.round(-Math.log(1 - rnd.nextDouble()) * 10));
                if (isReviewOrDoc(type)) {
                    overdue = (int) Math.min(90, Math.round(overdue * 1.8));
                }
            } else if (r < doneProb + delayProb + ongoingProb) {
                status = STATUS_DONE[2];
                overdue = (int) Math.max(0, Math.min(90, ChronoUnit.DAYS.between(planFinish, REFERENCE_DATE)));
                // 进行中任务仅一部分已越过计划节点
                if (overdue > 0 && rnd.nextDouble() > 0.6) {
                    overdue = 0;
                } else if (overdue > 0 && isReviewOrDoc(type)) {
                    overdue = (int) Math.min(90, Math.round(overdue * 1.3));
                }
            } else {
                status = STATUS_DONE[3];
                overdue = 0;
            }

            // 超期影响做饱和处理（45 分封顶），避免长尾任务把风险分全部推到上限
            double overduePart = 45 * (1 - Math.exp(-overdue / 50.0));
            double score = 36 + overduePart + nodePoints(node) + typePoints(type)
                    + (1 - unitRate(unit)) * 30 + (rnd.nextDouble() * 8 - 4);
            if (STATUS_DONE[0].equals(status) && overdue == 0) {
                score -= 12;
            }
            if (STATUS_DONE[3].equals(status)) {
                score -= 8;
            }
            score = Math.max(5, Math.min(96, score));
            score = Math.round(score * 10) / 10.0;

            String cluster = overdue >= 20 ? "节点滞留类"
                    : overdue >= 5 ? (isReviewOrDoc(type) ? "审批长尾类" : "跨单位协同类")
                    : "按期闭环类";
            String riskLevel = score >= 85 ? "高风险" : score >= 60 ? "中风险" : "低风险";

            boolean anomaly = rnd.nextDouble() < 0.06;
            String anomalyType = null;
            String anomalyField = null;
            String anomalyReason = null;
            String anomalySuggestion = null;
            if (anomaly) {
                int at = rnd.nextInt(ANOMALY_TYPES.length);
                anomalyType = ANOMALY_TYPES[at];
                if (at == 0) {
                    // 日期倒挂：实际完成日期早于任务创建（计划开始）日期
                    status = STATUS_DONE[0];
                    actualStart = planStart;
                    actualFinish = planStart.minusDays(1 + rnd.nextInt(8));
                    overdue = 20 + rnd.nextInt(110);
                    anomalyField = "actual_date";
                    anomalyReason = "实际完成日期早于任务创建日期";
                    anomalySuggestion = "回溯源系统修正时序";
                } else if (at == 1) {
                    status = STATUS_DONE[1];
                    actualStart = null;
                    actualFinish = null;
                    overdue = 25 + rnd.nextInt(90);
                    anomalyField = "task_id";
                    anomalyReason = "同一任务在两个项目中重复编号";
                    anomalySuggestion = "按项目重新生成主键";
                } else {
                    status = STATUS_DONE[1];
                    actualStart = null;
                    actualFinish = null;
                    overdue = 10 + rnd.nextInt(80);
                    anomalyField = "plan_node";
                    anomalyReason = "计划节点取值不在二期统一字典内";
                    anomalySuggestion = "映射至 6 个标准节点";
                }
                score = Math.max(55, Math.min(96, 50 + 40 * (1 - Math.exp(-overdue / 55.0))
                        + rnd.nextDouble() * 8));
                score = Math.round(score * 10) / 10.0;
                riskLevel = score >= 85 ? "高风险" : "中风险";
                cluster = overdue >= 20 ? "节点滞留类" : "审批长尾类";
            }

            rows.add(new Object[]{
                    taskId,
                    project.code,
                    project.name,
                    project.name + " " + node + "阶段" + type + "任务 #" + i,
                    node,
                    type,
                    unit,
                    role,
                    status,
                    Date.valueOf(planStart),
                    Date.valueOf(planFinish),
                    actualStart == null ? null : Date.valueOf(actualStart),
                    actualFinish == null ? null : Date.valueOf(actualFinish),
                    overdue,
                    score,
                    riskLevel,
                    cluster,
                    anomaly ? "1" : "0",
                    anomalyType,
                    anomalyField,
                    anomalyReason,
                    anomalySuggestion
            });
        }
        jt.batchUpdate("INSERT INTO " + TABLE + " (TASK_ID, PROJECT_CODE, PROJECT_NAME, TASK_NAME, "
                + "PLAN_NODE, TASK_TYPE, RESP_UNIT, DEV_ROLE, TASK_STATUS, PLAN_START_DATE, PLAN_FINISH_DATE, "
                + "ACTUAL_START_DATE, ACTUAL_FINISH_DATE, OVERDUE_DAYS, RISK_SCORE, RISK_LEVEL, CLUSTER_LABEL, "
                + "IS_ANOMALY, ANOMALY_TYPE, ANOMALY_FIELD, ANOMALY_REASON, ANOMALY_SUGGESTION) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", rows);
    }

    private static LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static String weighted(Random rnd, String[] values, double[] weights) {
        double sum = 0;
        for (double w : weights) {
            sum += w;
        }
        double hit = rnd.nextDouble() * sum;
        double acc = 0;
        for (int i = 0; i < values.length; i++) {
            acc += weights[i];
            if (hit <= acc) {
                return values[i];
            }
        }
        return values[values.length - 1];
    }

    private static double unitRate(String unit) {
        Double rate = UNIT_RATES.get(unit);
        return rate == null ? 0.80 : rate;
    }

    private static int nodePoints(String node) {
        for (int i = 0; i < NODES.length; i++) {
            if (NODES[i].equals(node)) {
                return NODE_POINTS[i];
            }
        }
        return 0;
    }

    private static int typePoints(String type) {
        for (int i = 0; i < TASK_TYPES.length; i++) {
            if (TASK_TYPES[i].equals(type)) {
                return TYPE_POINTS[i];
            }
        }
        return 0;
    }

    private static double nodePenalty(String node) {
        if ("验证".equals(node)) {
            return 0.08;
        }
        if ("鉴定".equals(node)) {
            return 0.05;
        }
        return 0;
    }

    private static double typePenalty(String type) {
        if ("评审".equals(type)) {
            return 0.08;
        }
        if ("文档".equals(type)) {
            return 0.05;
        }
        if ("试验".equals(type)) {
            return 0.03;
        }
        return 0;
    }

    public static boolean isReviewOrDoc(String type) {
        return "评审".equals(type) || "文档".equals(type);
    }

    private static String roleOf(String type) {
        switch (type) {
            case "设计":
                return "设计员";
            case "仿真":
                return "仿真工程师";
            case "试验":
                return "试验工程师";
            case "评审":
                return "评审专家";
            default:
                return "文档工程师";
        }
    }

    private static final class Project {
        final String code;
        final String name;
        final String unit;
        @SuppressWarnings("unused")
        final double rate;

        Project(String code, String name, String unit, double rate) {
            this.code = code;
            this.name = name;
            this.unit = unit;
            this.rate = rate;
        }
    }

    /** 研发任务行 */
    public static class RdTask {
        public String taskId;
        public String projectCode;
        public String projectName;
        public String taskName;
        public String planNode;
        public String taskType;
        public String respUnit;
        public String devRole;
        public String taskStatus;
        public LocalDate planStart;
        public LocalDate planFinish;
        public LocalDate actualStart;
        public LocalDate actualFinish;
        public int overdueDays;
        public double riskScore;
        public String riskLevel;
        public String clusterLabel;
        public boolean anomaly;
        public String anomalyType;
        public String anomalyField;
        public String anomalyReason;
        public String anomalySuggestion;

        public boolean isClosed() {
            return actualFinish != null;
        }

        public boolean isOverdue() {
            return overdueDays > 0 && !"已取消".equals(taskStatus);
        }
    }
}
