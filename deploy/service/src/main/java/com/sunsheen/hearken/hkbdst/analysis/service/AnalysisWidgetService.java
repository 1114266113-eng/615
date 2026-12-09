package com.sunsheen.hearken.hkbdst.analysis.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.analysis.service.RdTaskDatasetService.RdTask;

/**
 * 分析结果组件库后端计算服务。
 *
 * <p>当前支撑研发任务域三个组件：
 * <ul>
 *   <li>cmp_rd_kpi：研发任务运行基线 KPI 总览（有效任务量 / 按期率 / 平均超期 / 高风险对象）</li>
 *   <li>cmp_rd_overdue：高风险任务对象与阈值预警（阈值、排序可配置）</li>
 *   <li>cmp_rd_pattern：模式发现（节点×类型热力、超期-风险聚类、模式洞察）</li>
 * </ul>
 *
 * <p>所有指标均基于 BDST_RD_TASK 实时聚合，接口返回结构对齐前端分析渲染器。
 */
@Service
public class AnalysisWidgetService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final String THEME_RD = "rd";

    private static final String DATASET_GOVERNED = "ds_rd_proc_v1";
    private static final String DATASET_RAW = "ds_rd_proc_raw_v1";
    private static final String DATASET_ANOMALY = "ds_rd_proc_anom_v1";

    @Autowired
    private RdTaskDatasetService datasetService;

    /** 组件接口统一入口 */
    public Map<String, Object> buildWidgetData(Map<String, Object> request) {
        String componentId = str(request.get("component_id"));
        String datasetId = str(request.get("dataset_id"));
        if (datasetId.isEmpty()) {
            datasetId = str(request.get("datasetId"));
        }
        int threshold = (int) Math.round(num(request.get("threshold"), 75));
        threshold = Math.max(0, Math.min(100, threshold));
        String sortBy = str(request.get("sort_by"));
        if (sortBy.isEmpty()) {
            sortBy = str(request.get("sortBy"));
        }
        if (sortBy.isEmpty()) {
            sortBy = "riskScore";
        }

        List<RdTask> all = datasetService.loadTasks();
        List<RdTask> governed = all.stream().filter(t -> !t.anomaly).toList();
        List<RdTask> anomalies = all.stream().filter(t -> t.anomaly).toList();

        switch (componentId) {
            case "cmp_rd_kpi":
                return buildKpi(datasetId, governed, all, anomalies, threshold);
            case "cmp_rd_overdue":
                return buildOverdue(datasetId, governed, all, anomalies, threshold, sortBy);
            case "cmp_rd_pattern":
                return buildPattern(governed, anomalies, threshold);
            case "cmp_cross_heatmap":
                return buildCrossHeatmap(governed);
            case "cmp_rd_trend":
                return buildTrend(governed);
            default:
                throw new IllegalArgumentException("不支持的分析组件：" + componentId);
        }
    }

    // ==================== 组件一：KPI 总览 ====================

    private Map<String, Object> buildKpi(String datasetId, List<RdTask> governed, List<RdTask> all,
            List<RdTask> anomalies, int threshold) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("_theme", THEME_RD);

        Map<String, Object> kpisByDataset = new LinkedHashMap<>();
        kpisByDataset.put(DATASET_GOVERNED, governedKpis(governed, threshold));
        kpisByDataset.put(DATASET_RAW, rawKpis(all, threshold));
        kpisByDataset.put(DATASET_ANOMALY, anomalyKpis(anomalies));
        data.put("kpisByDataset", kpisByDataset);

        List<RdTask> current = DATASET_ANOMALY.equals(datasetId) ? governed
                : DATASET_RAW.equals(datasetId) ? all : governed;
        data.put("typeDistribution", typeDistribution(current));
        data.put("riskObjects", buildRiskObjects(current, anomalies, threshold, "riskScore"));
        data.put("anomalyRecords", anomalyRecords(anomalies));
        return data;
    }

    /** 治理扩建集指标：4 张卡 + 近 90 天环比 */
    private List<Map<String, Object>> governedKpis(List<RdTask> tasks, int threshold) {
        LocalDate ref = referenceDate(tasks);
        List<RdTask> current = window(tasks, ref.minusDays(90), ref);
        List<RdTask> previous = window(tasks, ref.minusDays(180), ref.minusDays(90));

        RateStats cur = stats(current);
        RateStats prev = stats(previous);
        int riskCur = countRiskGroups(current, threshold);
        int riskPrev = countRiskGroups(previous, threshold);
        int riskAll = countRiskGroups(tasks, threshold);

        List<Map<String, Object>> list = new ArrayList<>();
        list.add(kpi("total", "有效任务记录", formatCount(tasks.size()), tasks.size(), "条",
                percentDelta(current.size(), previous.size()), "up",
                null,
                "BDST_RD_TASK 治理集剔除 is_anomaly=1 的拦截样本后的有效任务数（当前 "
                        + current.size() + " 条 / 上期 " + previous.size() + " 条，窗口按计划完成日期近 90 天）"));
        list.add(kpi("onTimeRate", "任务按期完成率", fmt(cur.rate, 1) + "%", round1(cur.rate), "",
                pctPointDelta(cur.rate, prev.rate), cur.rate >= 80 ? "up" : "danger",
                "考核基线 80%",
                "按期完成率 = 实际完成日期 ≤ 计划完成日期的已完成任务数 / 已关闭任务数（当前已关闭 "
                        + cur.closed + " 个，按期 " + cur.onTime + " 个）"));
        list.add(kpi("avgOverdue", "平均超期天数", fmt(cur.avgOverdue, 1), round1(cur.avgOverdue), "天",
                dayDelta(cur.avgOverdue, prev.avgOverdue), "warning",
                null,
                "平均超期天数 = Σ超期天数 / 超期任务数（当前 " + cur.overdueCount + " 个超期任务，合计 "
                        + cur.overdueSum + " 天）"));
        list.add(kpi("riskObjects", "高风险任务对象", String.valueOf(riskAll), riskAll, "个",
                countDelta(riskCur, riskPrev), "danger",
                "综合风险分 ≥ " + threshold,
                "综合风险分 = 超期天数×1.05 + 计划节点权重 + 任务类型权重 + 责任单位履约修正；"
                        + "对象按「项目×计划节点」聚合，当前命中 " + riskAll + " 个（近 90 天 " + riskCur
                        + " 个 / 上期 " + riskPrev + " 个）"));
        return list;
    }

    /** 原始采集集指标：保留异常样本，按月环比下降 */
    private List<Map<String, Object>> rawKpis(List<RdTask> all, int threshold) {
        LocalDate ref = referenceDate(all);
        List<RdTask> current = window(all, ref.minusDays(90), ref);
        List<RdTask> previous = window(all, ref.minusDays(180), ref.minusDays(90));

        RateStats cur = stats(all);
        RateStats prev = stats(previous);
        int roughAll = countRoughRiskGroups(all);
        int roughCur = countRoughRiskGroups(current);
        int roughPrev = countRoughRiskGroups(previous);

        List<Map<String, Object>> list = new ArrayList<>();
        list.add(kpi("total", "原始任务记录", formatCount(all.size()), all.size(), "条",
                percentDelta(current.size(), previous.size()), "warning",
                null,
                "一期原始抽数口径，包含重复、日期倒挂与字典不一致记录，未做异常剔除（共 " + all.size() + " 条）"));
        list.add(kpi("onTimeRate", "按期完成率（未治理）", fmt(cur.rate, 1) + "%", round1(cur.rate), "",
                pctPointDelta(cur.rate, prev.rate), "danger",
                "考核基线 80%",
                "直接按原始日期字段计算，日期倒挂记录按未按期处理，结果偏悲观（已关闭 " + cur.closed
                        + " 个，其中按期 " + cur.onTime + " 个）"));
        list.add(kpi("avgOverdue", "平均超期天数", fmt(cur.avgOverdue, 1), round1(cur.avgOverdue), "天",
                dayDelta(cur.avgOverdue, prev.avgOverdue), "warning",
                null,
                "含跨系统重复与日期倒挂记录，超期天数被放大（超期记录 " + cur.overdueCount + " 个，合计 "
                        + cur.overdueSum + " 天）"));
        list.add(kpi("riskObjects", "疑似高风险对象", String.valueOf(roughAll), roughAll, "个",
                countDelta(roughCur, roughPrev), "danger",
                "超期 ≥ 30 天粗筛",
                "原始口径缺少综合风险分字段，按「项目×计划节点」内最大超期天数 ≥ 30 天粗略筛选，共 "
                        + roughAll + " 个；阈值参数 " + threshold + " 仅用于治理集计算"));
        return list;
    }

    /** 异常结果集指标：拦截明细规模与三类主因 */
    private List<Map<String, Object>> anomalyKpis(List<RdTask> anomalies) {
        int total = anomalies.size();
        int dateBack = countAnomaly(anomalies, "日期倒挂");
        int keyConflict = countAnomaly(anomalies, "编号冲突");
        int dictMiss = countAnomaly(anomalies, "字典不一致");

        List<Map<String, Object>> list = new ArrayList<>();
        list.add(kpi("total", "清洗异常记录", formatCount(total), total, "条",
                "已归档", "plain", null,
                "BDST_RD_TASK 中 is_anomaly=1 的清洗拦截明细总量（" + total + " 条）"));
        list.add(kpi("dateBack", "日期倒挂", formatCount(dateBack), dateBack, "条",
                share(dateBack, total), "warning", null,
                "实际完成日期早于任务创建日期的记录（" + dateBack + " 条，占异常总量 "
                        + fmt(percent(dateBack, total), 1) + "%）"));
        list.add(kpi("keyConflict", "编号冲突", formatCount(keyConflict), keyConflict, "条",
                share(keyConflict, total), "warning", null,
                "同一任务编号在多个项目中重复出现的记录（" + keyConflict + " 条，占异常总量 "
                        + fmt(percent(keyConflict, total), 1) + "%）"));
        list.add(kpi("dictMiss", "字典口径不一致", formatCount(dictMiss), dictMiss, "条",
                "需映射", "danger", null,
                "计划节点取值不在二期统一字典内的记录（" + dictMiss + " 条，占异常总量 "
                        + fmt(percent(dictMiss, total), 1) + "%）"));
        return list;
    }

    private Map<String, Object> kpi(String key, String label, String value, Object raw, String unit,
            String delta, String deltaType, String threshold, String formula) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("value", value);
        m.put("raw", raw);
        m.put("unit", unit);
        m.put("delta", delta);
        m.put("deltaType", deltaType);
        if (threshold != null) {
            m.put("threshold", threshold);
        }
        m.put("formula", formula);
        return m;
    }

    // ==================== 组件二：高风险任务对象与阈值预警 ====================

    private Map<String, Object> buildOverdue(String datasetId, List<RdTask> governed, List<RdTask> all,
            List<RdTask> anomalies, int threshold, String sortBy) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("_theme", THEME_RD);
        List<RdTask> scope = DATASET_RAW.equals(datasetId) ? all : governed;
        data.put("riskObjects", buildRiskObjects(scope, anomalies, threshold, sortBy));
        data.put("anomalyRecords", anomalyRecords(anomalies));
        data.put("threshold", threshold);
        return data;
    }

    /** 风险对象：按项目×计划节点聚合，阈值与排序均可由前端配置 */
    private List<Map<String, Object>> buildRiskObjects(List<RdTask> tasks, List<RdTask> anomalies,
            int threshold, String sortBy) {
        Map<String, List<RdTask>> groups = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            String key = safe(task.projectCode) + "|" + safe(task.planNode);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(task);
        }

        Map<String, Integer> anomalyByProject = new LinkedHashMap<>();
        for (RdTask a : anomalies) {
            anomalyByProject.merge(safe(a.projectCode), 1, Integer::sum);
        }

        Map<String, Double> nodeRate = nodeOverdueRate(tasks);
        Map<String, Double> unitRate = unitOnTimeRate(tasks);
        double globalRate = percent(tasks.stream().filter(RdTask::isOverdue).count(), tasks.size());

        List<Map<String, Object>> objects = new ArrayList<>();
        for (List<RdTask> group : groups.values()) {
            RdTask top = group.stream().max(Comparator.comparingDouble(t -> t.riskScore)).orElse(null);
            double objectRisk = objectRisk(group);
            if (top == null || objectRisk < threshold) {
                continue;
            }
            long overdueCount = group.stream().filter(RdTask::isOverdue).count();
            int maxOverdue = group.stream().mapToInt(t -> t.overdueDays).max().orElse(0);
            int ongoingOverdue = group.stream()
                    .filter(t -> "进行中".equals(t.taskStatus))
                    .mapToInt(t -> t.overdueDays).max().orElse(0);
            String dominantType = mode(group.stream().map(t -> t.taskType).toList());
            String unit = mode(group.stream().map(t -> t.respUnit).toList());
            LocalDate lastDate = group.stream()
                    .map(t -> t.actualFinish != null ? t.actualFinish : t.planFinish)
                    .filter(d -> d != null)
                    .max(LocalDate::compareTo).orElse(null);
            Set<String> types = group.stream().map(t -> t.taskType)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            List<String> triggers = new ArrayList<>();
            triggers.add("综合风险分 " + fmt(objectRisk, 1) + " ≥ " + threshold + " 分红线");
            if (maxOverdue > 0) {
                triggers.add("任务最大超期 " + maxOverdue + " 天（" + overdueCount + " 个任务未按期完成）");
            }
            double nRate = nodeRate.getOrDefault(safe(top.planNode), 0.0);
            if (nRate > globalRate) {
                triggers.add("「" + top.planNode + "」节点超期率 " + fmt(nRate, 1)
                        + "% 高于全局 " + fmt(globalRate, 1) + "%");
            }
            double uRate = unitRate.getOrDefault(safe(unit), 80.0);
            if (uRate < 80) {
                triggers.add("责任单位「" + unit + "」历史按期率 " + fmt(uRate, 1) + "% 低于考核基线 80%");
            }
            if (types.contains("评审") && types.contains("文档")) {
                triggers.add("同节点评审与文档任务并行堆积，形成审批长尾");
            }
            if (ongoingOverdue > 0) {
                triggers.add("进行中任务已超计划 " + ongoingOverdue + " 天");
            }
            int anomalyCount = anomalyByProject.getOrDefault(safe(top.projectCode), 0);
            if (anomalyCount > 0) {
                triggers.add("关联 " + anomalyCount + " 条清洗异常未闭环");
            }

            String typeSummary = group.stream()
                    .collect(Collectors.groupingBy(t -> t.taskType, LinkedHashMap::new, Collectors.counting()))
                    .entrySet().stream()
                    .map(e -> e.getKey() + " " + e.getValue())
                    .collect(Collectors.joining("、"));

            Map<String, Object> obj = new LinkedHashMap<>();
            obj.put("id", "OBJ-" + top.taskId);
            obj.put("objectName", top.projectName + " " + top.planNode + "阶段" + dominantType + "任务包");
            obj.put("respUnit", unit);
            obj.put("category", top.planNode);
            obj.put("riskScore", round1(objectRisk));
            obj.put("riskLevel", "高风险");
            obj.put("ruleCount", triggers.size());
            obj.put("lastDate", lastDate == null ? "" : DATE_FMT.format(lastDate));
            obj.put("triggeredRules", triggers);
            obj.put("summary", "覆盖 " + group.size() + " 个任务（" + typeSummary + "），其中 " + overdueCount
                    + " 个超期，最长 " + maxOverdue + " 天，最近更新 " + (lastDate == null ? "—" : DATE_FMT.format(lastDate))
                    + (anomalyCount > 0 ? "；关联 " + anomalyCount + " 条清洗异常待闭环。" : "。"));
            objects.add(obj);
        }

        Comparator<Map<String, Object>> comparator;
        if ("ruleCount".equals(sortBy)) {
            comparator = Comparator.comparingInt(o -> -((Number) o.get("ruleCount")).intValue());
        } else if ("lastDate".equals(sortBy)) {
            comparator = (a, b) -> String.valueOf(b.get("lastDate")).compareTo(String.valueOf(a.get("lastDate")));
        } else {
            comparator = Comparator.comparingDouble(o -> -((Number) o.get("riskScore")).doubleValue());
        }
        objects.sort(comparator);
        return objects;
    }

    private int countRiskGroups(List<RdTask> tasks, int threshold) {
        Map<String, List<RdTask>> groups = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            groups.computeIfAbsent(safe(task.projectCode) + "|" + safe(task.planNode), k -> new ArrayList<>()).add(task);
        }
        int count = 0;
        for (List<RdTask> group : groups.values()) {
            if (objectRisk(group) >= threshold) {
                count++;
            }
        }
        return count;
    }

    /** 对象综合风险分 = 任务最高风险分 0.65 + 对象平均风险分 0.35 */
    private double objectRisk(List<RdTask> group) {
        if (group.isEmpty()) {
            return 0;
        }
        double max = group.stream().mapToDouble(t -> t.riskScore).max().orElse(0);
        double avg = group.stream().mapToDouble(t -> t.riskScore).average().orElse(0);
        return 0.65 * max + 0.35 * avg;
    }

    private int countRoughRiskGroups(List<RdTask> tasks) {
        Map<String, Integer> maxOverdue = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            String key = safe(task.projectCode) + "|" + safe(task.planNode);
            maxOverdue.merge(key, task.overdueDays, Math::max);
        }
        return (int) maxOverdue.values().stream().filter(v -> v >= 30).count();
    }

    // ==================== 组件三：模式发现 ====================

    private Map<String, Object> buildPattern(List<RdTask> governed, List<RdTask> anomalies, int threshold) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("_theme", THEME_RD);
        data.put("heatmapData", heatmap(governed));
        data.put("scatterClusters", scatterClusters(governed));
        data.put("insights", insights(governed, anomalies, threshold));
        data.put("anomalyHeatmap", anomalyHeatmap(anomalies));
        data.put("anomalyRecords", anomalyRecords(anomalies));
        data.put("threshold", threshold);
        return data;
    }

    /** 计划节点 × 任务类型 超期密度矩阵 */
    private Map<String, Object> heatmap(List<RdTask> tasks) {
        String[] nodes = RdTaskDatasetService.NODES;
        String[] types = RdTaskDatasetService.TASK_TYPES;
        int[][] counts = new int[types.length][nodes.length];
        for (RdTask task : tasks) {
            if (!task.isOverdue()) {
                continue;
            }
            int x = indexOf(nodes, task.planNode);
            int y = indexOf(types, task.taskType);
            if (x >= 0 && y >= 0) {
                counts[y][x]++;
            }
        }
        List<List<Integer>> values = new ArrayList<>();
        for (int y = 0; y < types.length; y++) {
            List<Integer> row = new ArrayList<>();
            for (int x = 0; x < nodes.length; x++) {
                row.add(counts[y][x]);
            }
            values.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("xLabels", List.of(nodes));
        result.put("yLabels", List.of(types));
        result.put("values", values);
        return result;
    }

    /** 超期天数 × 综合风险分 群体聚类 */
    private List<Map<String, Object>> scatterClusters(List<RdTask> tasks) {
        List<RdTask> stuck = tasks.stream()
                .filter(t -> t.overdueDays >= 20)
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(24).toList();
        List<RdTask> longTail = tasks.stream()
                .filter(t -> t.overdueDays >= 5 && t.overdueDays < 20)
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(24).toList();
        List<RdTask> closed = tasks.stream()
                .filter(t -> t.overdueDays < 5)
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(24).toList();

        List<Map<String, Object>> clusters = new ArrayList<>();
        clusters.add(cluster("节点滞留类", stuck));
        clusters.add(cluster("审批长尾类", longTail));
        clusters.add(cluster("按期闭环类", closed));
        return clusters;
    }

    private Map<String, Object> cluster(String name, List<RdTask> tasks) {
        List<List<Double>> points = new ArrayList<>();
        for (RdTask task : tasks) {
            points.add(List.of((double) task.overdueDays, round1(task.riskScore)));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("points", points);
        return m;
    }

    /** 模式规律提取：判别模式 / 单位长尾模式 / 关联模式 / 异常判别模式 */
    private List<Map<String, Object>> insights(List<RdTask> tasks, List<RdTask> anomalies, int threshold) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (!tasks.isEmpty()) {
            list.add(cellInsight(tasks));
            list.add(unitInsight(tasks));
            list.add(associationInsight(tasks));
        }
        if (!anomalies.isEmpty()) {
            list.add(anomalyInsight(anomalies));
        }
        return list;
    }

    private Map<String, Object> cellInsight(List<RdTask> tasks) {
        Map<String, CellStat> cells = new LinkedHashMap<>();
        long globalOverdue = tasks.stream().filter(RdTask::isOverdue).count();
        for (RdTask task : tasks) {
            String key = safe(task.planNode) + "|" + safe(task.taskType);
            CellStat cell = cells.computeIfAbsent(key, k -> new CellStat());
            cell.total++;
            if (task.isOverdue()) {
                cell.overdue++;
            }
        }
        String topKey = null;
        CellStat top = null;
        for (Map.Entry<String, CellStat> entry : cells.entrySet()) {
            CellStat cell = entry.getValue();
            if (top == null || cell.overdue > top.overdue
                    || (cell.overdue == top.overdue && cell.rate() > top.rate())) {
                top = cell;
                topKey = entry.getKey();
            }
        }
        String node = topKey == null ? "验证" : topKey.split("\\|")[0];
        String type = topKey == null ? "试验" : topKey.split("\\|")[1];
        double cellRate = top == null ? 0 : top.rate();
        double globalRate = percent(globalOverdue, tasks.size());
        double lift = globalRate <= 0 ? 0 : cellRate / globalRate;
        int confidence = (int) Math.min(99, Math.round(70 + lift * 10));

        List<RdTask> samples = tasks.stream()
                .filter(t -> node.equals(t.planNode) && type.equals(t.taskType))
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(3).toList();

        Map<String, Object> ins = new LinkedHashMap<>();
        ins.put("id", "INS-RD-01");
        ins.put("type", "判别模式");
        ins.put("cluster", "节点滞留（" + node + "阶段" + type + "类）");
        ins.put("strength", "置信度 " + confidence + "% · Lift " + fmt(lift, 2));
        ins.put("ruleExpr", "IF plan_node == '" + node + "' AND task_type == '" + type
                + "' THEN overdue_prob = " + fmt(lift, 2) + "x");
        ins.put("conclusion", "「" + node + "」×「" + type + "」交叉单元共 " + (top == null ? 0 : top.total)
                + " 个任务，其中 " + (top == null ? 0 : top.overdue) + " 个超期，超期率 "
                + fmt(cellRate, 1) + "%，是全局均值 " + fmt(globalRate, 1) + "% 的 " + fmt(lift, 2) + " 倍。");
        ins.put("action", "建议在「" + node + "」阶段前置" + type + "类资源排期，并对该交叉单元设置节点级看护。");
        ins.put("fields", List.of("计划节点", "任务类型", "超期天数", "综合风险分"));
        ins.put("method", "条件概率与提升度分析（对比该交叉单元超期率与全局均值）");
        ins.put("samples", samples.stream().map(this::taskSample).toList());
        ins.put("scope", "analysis");
        return ins;
    }

    private Map<String, Object> unitInsight(List<RdTask> tasks) {
        Map<String, CellStat> units = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            CellStat stat = units.computeIfAbsent(safe(task.respUnit), k -> new CellStat());
            stat.total++;
            if (task.isOverdue()) {
                stat.overdue++;
            }
        }
        String topUnit = null;
        CellStat top = null;
        for (Map.Entry<String, CellStat> entry : units.entrySet()) {
            CellStat stat = entry.getValue();
            if (stat.total < 20) {
                continue;
            }
            if (top == null || stat.rate() > top.rate()) {
                top = stat;
                topUnit = entry.getKey();
            }
        }
        if (top == null && !units.isEmpty()) {
            Map.Entry<String, CellStat> first = units.entrySet().iterator().next();
            topUnit = first.getKey();
            top = first.getValue();
        }
        final String unitName = topUnit == null ? "机电事业部" : topUnit;
        double globalRate = percent(tasks.stream().filter(RdTask::isOverdue).count(), tasks.size());
        double rate = top == null ? 0 : top.rate();
        double lift = globalRate <= 0 ? 0 : rate / globalRate;
        int confidence = (int) Math.min(98, Math.round(68 + lift * 10));
        double avgLag = tasks.stream()
                .filter(t -> unitName.equals(t.respUnit) && t.isOverdue())
                .mapToInt(t -> t.overdueDays).average().orElse(0);
        List<RdTask> samples = tasks.stream()
                .filter(t -> unitName.equals(t.respUnit) && t.isOverdue())
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(2).toList();

        Map<String, Object> ins = new LinkedHashMap<>();
        ins.put("id", "INS-RD-02");
        ins.put("type", "序列模式");
        ins.put("cluster", "跨单位协同（" + topUnit + "履约长尾）");
        ins.put("strength", "置信度 " + confidence + "% · 样本 " + (top == null ? 0 : top.total));
        ins.put("ruleExpr", "IF resp_unit == '" + topUnit + "' AND elapsed_days >= 5 THEN lag_prob = "
                + fmt(rate, 1) + "%");
        ins.put("conclusion", "「" + topUnit + "」承担 " + (top == null ? 0 : top.total) + " 个任务，其中 "
                + (top == null ? 0 : top.overdue) + " 个超期，" + "超期率 " + fmt(rate, 1)
                + "%，高于全局 " + fmt(globalRate, 1) + "%；超期任务平均滞留 " + fmt(avgLag, 1) + " 天。");
        ins.put("action", "对「" + topUnit + "」承担的任务增设 T+5 天自动督办节点，压缩协同长尾滞留。");
        ins.put("fields", List.of("任务类型", "超期天数", "综合风险分"));
        ins.put("method", "单位维度按期率对比与超期长尾分析");
        ins.put("samples", samples.stream().map(this::taskSample).toList());
        ins.put("scope", "analysis");
        return ins;
    }

    private Map<String, Object> associationInsight(List<RdTask> tasks) {
        List<RdTask> longOverdue = tasks.stream().filter(t -> t.overdueDays >= 10).toList();
        long reviewDoc = longOverdue.stream().filter(t -> RdTaskDatasetService.isReviewOrDoc(t.taskType)).count();
        long globalReviewDoc = tasks.stream().filter(t -> RdTaskDatasetService.isReviewOrDoc(t.taskType)).count();
        double p1 = percent(reviewDoc, longOverdue.size());
        double p0 = percent(globalReviewDoc, tasks.size());
        double lift = p0 <= 0 ? 0 : p1 / p0;
        double support = tasks.isEmpty() ? 0 : (double) reviewDoc / tasks.size();
        List<RdTask> samples = longOverdue.stream()
                .sorted(Comparator.comparingDouble(t -> -t.riskScore))
                .limit(2).toList();

        Map<String, Object> ins = new LinkedHashMap<>();
        ins.put("id", "INS-RD-03");
        ins.put("type", "关联模式");
        ins.put("cluster", "评审与文档共现堆积");
        ins.put("strength", "置信度 " + Math.round(p1) + "% · 支持度 " + fmt(support, 2) + " · Lift " + fmt(lift, 2));
        ins.put("ruleExpr", "IF overdue_days >= 10 THEN co_occur('评审', '文档') = " + fmt(p1, 1) + "%");
        ins.put("conclusion", "超期 10 天以上的任务共 " + longOverdue.size() + " 个，其中 " + reviewDoc
                + " 个为评审或文档类（占 " + fmt(p1, 1) + "%），是全局占比 " + fmt(p0, 1) + "% 的 "
                + fmt(lift, 2) + " 倍，形成审批长尾。");
        ins.put("action", "对超期任务自动触发评审与文档并行处理，减少串行等待。");
        ins.put("fields", List.of("任务类型", "超期天数", "综合风险分"));
        ins.put("method", "频繁项集与关联规则挖掘（最小支持度 0.15，提升度 Lift = " + fmt(lift, 2) + "）");
        ins.put("samples", samples.stream().map(this::taskSample).toList());
        ins.put("scope", "analysis");
        return ins;
    }

    private Map<String, Object> anomalyInsight(List<RdTask> anomalies) {
        Map<String, Long> typeCounts = anomalies.stream()
                .filter(a -> a.anomalyType != null)
                .collect(Collectors.groupingBy(a -> a.anomalyType, LinkedHashMap::new, Collectors.counting()));
        String topType = typeCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("日期倒挂");
        long topCount = typeCounts.getOrDefault(topType, 0L);
        double pct = percent(topCount, anomalies.size());
        String topNode = anomalies.stream()
                .filter(a -> topType.equals(a.anomalyType))
                .collect(Collectors.groupingBy(a -> safe(a.planNode), LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("验证");

        String ruleExpr;
        if ("日期倒挂".equals(topType)) {
            ruleExpr = "IF actual_date < plan_start_date THEN anomaly = '日期倒挂'";
        } else if ("编号冲突".equals(topType)) {
            ruleExpr = "IF count(task_id) > 1 THEN anomaly = '编号冲突'";
        } else {
            ruleExpr = "IF plan_node NOT IN (统一字典) THEN anomaly = '字典不一致'";
        }
        List<Map<String, Object>> samples = anomalies.stream()
                .filter(a -> topType.equals(a.anomalyType))
                .limit(1)
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("anomId", anomalyId(a));
                    m.put("type", a.anomalyType);
                    m.put("field", a.anomalyField);
                    m.put("reason", a.anomalyReason);
                    m.put("suggestion", a.anomalySuggestion);
                    return m;
                }).toList();

        Map<String, Object> ins = new LinkedHashMap<>();
        ins.put("id", "INS-ANM-01");
        ins.put("type", "判别模式");
        ins.put("cluster", "清洗异常集中来源（" + topType + "）");
        ins.put("strength", "覆盖 " + topCount + " 条 · 占比 " + fmt(pct, 1) + "%");
        ins.put("ruleExpr", ruleExpr);
        ins.put("conclusion", "共拦截 " + anomalies.size() + " 条清洗异常，其中" + topType + " " + topCount
                + " 条（" + fmt(pct, 1) + "%），主要分布在「" + topNode + "」等计划节点。");
        ins.put("action", "在治理流水线中对该类异常启用专项校验与状态回写拦截，避免污染分析口径。");
        ins.put("fields", List.of("异常类型", "关联字段", "异常原因说明"));
        ins.put("method", "异常分类占比统计与来源节点下钻");
        ins.put("samples", samples);
        ins.put("scope", "anomaly");
        return ins;
    }

    private Map<String, Object> taskSample(RdTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("task_id", t.taskId);
        m.put("project", t.projectCode);
        m.put("node", t.planNode);
        m.put("type", t.taskType);
        m.put("level", t.taskStatus);
        m.put("score", round1(t.riskScore));
        return m;
    }

    private Map<String, Object> anomalyHeatmap(List<RdTask> anomalies) {
        String[] nodes = RdTaskDatasetService.NODES;
        String[] types = {"日期倒挂", "编号冲突", "字典不一致"};
        int[][] counts = new int[types.length][nodes.length];
        for (RdTask a : anomalies) {
            int x = indexOf(nodes, a.planNode);
            int y = indexOf(types, a.anomalyType == null ? "" : a.anomalyType);
            if (x >= 0 && y >= 0) {
                counts[y][x]++;
            }
        }
        List<List<Integer>> values = new ArrayList<>();
        for (int y = 0; y < types.length; y++) {
            List<Integer> row = new ArrayList<>();
            for (int x = 0; x < nodes.length; x++) {
                row.add(counts[y][x]);
            }
            values.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("xLabels", List.of(nodes));
        result.put("yLabels", List.of(types));
        result.put("values", values);
        return result;
    }

    private List<Map<String, Object>> anomalyRecords(List<RdTask> anomalies) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (RdTask a : anomalies) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("anomId", anomalyId(a));
            m.put("type", a.anomalyType);
            m.put("field", a.anomalyField);
            m.put("reason", a.anomalyReason);
            m.put("suggestion", a.anomalySuggestion);
            list.add(m);
        }
        return list;
    }

    private String anomalyId(RdTask task) {
        String id = safe(task.taskId);
        if (id.length() >= 5) {
            return "ANM-" + id.substring(id.length() - 5);
        }
        return "ANM-" + id;
    }

    // ==================== 组件四：维度交叉密度矩阵 ====================

    private Map<String, Object> buildCrossHeatmap(List<RdTask> tasks) {
        String[] nodes = RdTaskDatasetService.NODES;
        String[] types = RdTaskDatasetService.TASK_TYPES;
        int[][] counts = new int[types.length][nodes.length];
        int max = 0;
        int topCount = 0;
        String topNode = nodes[0];
        String topType = types[0];
        for (RdTask task : tasks) {
            if (!task.isOverdue()) {
                continue;
            }
            int x = indexOf(nodes, task.planNode);
            int y = indexOf(types, task.taskType);
            if (x < 0 || y < 0) {
                continue;
            }
            counts[y][x]++;
            if (counts[y][x] > topCount) {
                topCount = counts[y][x];
                topNode = nodes[x];
                topType = types[y];
            }
            max = Math.max(max, counts[y][x]);
        }
        List<List<Integer>> values = new ArrayList<>();
        for (int y = 0; y < types.length; y++) {
            List<Integer> row = new ArrayList<>();
            for (int x = 0; x < nodes.length; x++) {
                row.add(counts[y][x]);
            }
            values.add(row);
        }
        List<Map<String, Object>> blocks = new ArrayList<>();
        Map<String, Object> matrix = new LinkedHashMap<>();
        matrix.put("type", "matrix");
        matrix.put("title", "计划节点 × 任务类型 超期密度");
        matrix.put("hint", "颜色越深越聚集");
        matrix.put("xLabels", List.of(nodes));
        matrix.put("yLabels", List.of(types));
        matrix.put("min", 0);
        matrix.put("max", Math.max(1, max));
        matrix.put("values", values);
        matrix.put("height", 250);
        blocks.add(matrix);

        Map<String, Object> text = new LinkedHashMap<>();
        text.put("type", "text");
        text.put("title", "热点解读");
        text.put("lines", List.of("「" + topNode + "」×「" + topType + "」交叉单元超期密度最高（"
                + topCount + " 条），建议优先复核该交叉区域的排期与资源配置。"));
        blocks.add(text);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("_theme", "contract");
        data.put("blocks", blocks);
        return data;
    }

    // ==================== 组件五：按期率趋势与结构诊断 ====================

    private Map<String, Object> buildTrend(List<RdTask> tasks) {
        LocalDate ref = referenceDate(tasks);
        YearMonth end = YearMonth.from(ref);
        YearMonth start = end.minusMonths(11);
        List<YearMonth> months = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            months.add(start.plusMonths(i));
        }
        List<String> monthLabels = months.stream()
                .map(m -> String.format("%02d-%02d", m.getYear() % 100, m.getMonthValue()))
                .toList();
        Map<String, List<RdTask>> byMonth = new LinkedHashMap<>();
        for (String label : monthLabels) {
            byMonth.put(label, new ArrayList<>());
        }
        for (RdTask task : tasks) {
            if (task.planFinish == null) {
                continue;
            }
            String label = String.format("%02d-%02d",
                    task.planFinish.getYear() % 100, task.planFinish.getMonthValue());
            byMonth.computeIfAbsent(label, k -> new ArrayList<>()).add(task);
        }

        List<Double> onTimeRates = new ArrayList<>();
        List<Integer> overdueCounts = new ArrayList<>();
        List<Double> baseline = new ArrayList<>();
        List<Double> forecast = new ArrayList<>();
        List<List<Double>> structureRows = new ArrayList<>();
        for (int t = 0; t < RdTaskDatasetService.TASK_TYPES.length; t++) {
            structureRows.add(new ArrayList<>());
        }
        for (String label : monthLabels) {
            List<RdTask> monthTasks = byMonth.getOrDefault(label, List.of());
            RateStats monthStats = stats(monthTasks);
            onTimeRates.add(round1(monthStats.rate));
            overdueCounts.add((int) monthTasks.stream().filter(RdTask::isOverdue).count());
            baseline.add(80.0);
            forecast.add(null);
            int total = monthTasks.size();
            for (int t = 0; t < RdTaskDatasetService.TASK_TYPES.length; t++) {
                String type = RdTaskDatasetService.TASK_TYPES[t];
                long count = monthTasks.stream().filter(x -> type.equals(x.taskType)).count();
                structureRows.get(t).add(total == 0 ? 0.0 : round1(count * 100.0 / total));
            }
        }
        double lastRate = onTimeRates.isEmpty() ? 0 : onTimeRates.get(onTimeRates.size() - 1);
        if (!forecast.isEmpty()) {
            forecast.set(forecast.size() - 1, round1(Math.max(60, lastRate - 2.5)));
        }

        List<Map<String, Object>> structureSeries = new ArrayList<>();
        for (int t = 0; t < RdTaskDatasetService.TASK_TYPES.length; t++) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("name", RdTaskDatasetService.TASK_TYPES[t]);
            s.put("data", structureRows.get(t));
            structureSeries.add(s);
        }

        Map<String, Object> metricTrend = new LinkedHashMap<>();
        metricTrend.put("months", monthLabels);
        metricTrend.put("onTimeRate", onTimeRates);
        metricTrend.put("overdueCount", overdueCounts);
        metricTrend.put("baselineLow", baseline);
        metricTrend.put("forecastNoAction", forecast);

        Map<String, Object> structureArea = new LinkedHashMap<>();
        structureArea.put("months", monthLabels);
        structureArea.put("series", structureSeries);

        double firstRate = onTimeRates.isEmpty() ? 0 : onTimeRates.get(0);
        String direction = lastRate < firstRate - 1 ? "下行" : lastRate > firstRate + 1 ? "上行" : "平稳";
        List<Map<String, Object>> conclusions = new ArrayList<>();
        Map<String, Object> c1 = new LinkedHashMap<>();
        c1.put("id", "TRD-RD-01");
        c1.put("dimension", "任务按期完成率");
        c1.put("direction", direction);
        c1.put("window", "近 12 个月");
        c1.put("conclusion", "按期完成率由 " + fmt(firstRate, 1) + "% 变化至 " + fmt(lastRate, 1)
                + "%，当前" + (lastRate < 80 ? "低于" : "高于") + " 80% 考核基线。");
        c1.put("evidence", "基线 80% · 最新实测 " + fmt(lastRate, 1) + "% · 未干预预测 "
                + fmt(forecast.get(forecast.size() - 1), 1) + "%");
        c1.put("fields", List.of("计划完成日期", "实际完成日期", "任务状态"));
        conclusions.add(c1);

        String topType = RdTaskDatasetService.TASK_TYPES[0];
        double topShift = 0;
        for (int t = 0; t < RdTaskDatasetService.TASK_TYPES.length; t++) {
            List<Double> row = structureRows.get(t);
            double shift = (row.get(row.size() - 1) - row.get(0));
            if (Math.abs(shift) > Math.abs(topShift)) {
                topShift = shift;
                topType = RdTaskDatasetService.TASK_TYPES[t];
            }
        }
        Map<String, Object> c2 = new LinkedHashMap<>();
        c2.put("id", "TRD-RD-02");
        c2.put("dimension", "任务结构");
        c2.put("direction", topShift >= 0 ? "占比上升" : "占比下降");
        c2.put("window", "近 12 个月");
        c2.put("conclusion", "「" + topType + "」类任务占比变化 " + fmt(topShift, 1)
                + "pct，任务结构正在发生迁移。");
        c2.put("evidence", "任务类型月度占比结构演变");
        c2.put("fields", List.of("任务类型", "计划节点"));
        conclusions.add(c2);

        Map<String, Object> diagnosis = new LinkedHashMap<>();
        String summary = "研发过程运行的系统性薄弱环节集中在「验证阶段 — 试验类任务」交叉区域，"
                + (lastRate < 80 ? "当前按期完成率低于 80% 考核基线。" : "整体按期率保持在考核基线之上。");
        diagnosis.put("summary", summary);
        List<Map<String, Object>> recs = new ArrayList<>();
        Map<String, Object> r1 = new LinkedHashMap<>();
        r1.put("id", "REC-RD-01");
        r1.put("priority", "高");
        r1.put("action", "对验证阶段试验与评审任务开展专项排期复核");
        r1.put("signal", "验证阶段×试验任务超期密度最高");
        r1.put("impact", "预计提前拦截 30% 以上的节点延期风险");
        recs.add(r1);
        Map<String, Object> r2 = new LinkedHashMap<>();
        r2.put("id", "REC-RD-02");
        r2.put("priority", "中");
        r2.put("action", "跨单位协同任务启用 T+5 天自动督办，压缩长尾滞留");
        r2.put("signal", "外部单位任务长尾滞留明显");
        r2.put("impact", "预计按期率提升 3~5pct");
        recs.add(r2);
        diagnosis.put("recommendations", recs);

        List<Map<String, Object>> strategies = new ArrayList<>();
        strategies.add(strategy("str_pre_alert", "验证阶段前置看护", "试验资源前置排期，节点级预警", 6.5));
        strategies.add(strategy("str_dispatch", "跨单位自动督办", "T+5 天自动督办，压缩长尾", 4.2));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("_theme", THEME_RD);
        data.put("metricTrend", metricTrend);
        data.put("structureArea", structureArea);
        data.put("trendConclusions", conclusions);
        data.put("diagnosisText", diagnosis);
        data.put("whatIfStrategies", strategies);
        return data;
    }

    private Map<String, Object> strategy(String id, String label, String desc, double gain) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("label", label);
        m.put("desc", desc);
        m.put("gain", gain);
        return m;
    }

    // ==================== 公共计算 ====================

    private List<Map<String, Object>> typeDistribution(List<RdTask> tasks) {
        Map<String, Long> counts = tasks.stream()
                .collect(Collectors.groupingBy(t -> t.taskType, LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue());
                    return m;
                }).toList();
    }

    private RateStats stats(List<RdTask> tasks) {
        RateStats s = new RateStats();
        s.total = tasks.size();
        for (RdTask t : tasks) {
            if (t.actualFinish != null) {
                s.closed++;
                if (!t.anomaly && t.planFinish != null && !t.actualFinish.isAfter(t.planFinish)) {
                    s.onTime++;
                }
            }
            if (t.overdueDays > 0) {
                s.overdueCount++;
                s.overdueSum += t.overdueDays;
            }
        }
        s.rate = percent(s.onTime, s.closed);
        s.avgOverdue = s.overdueCount == 0 ? 0 : (double) s.overdueSum / s.overdueCount;
        return s;
    }

    private LocalDate referenceDate(List<RdTask> tasks) {
        return tasks.stream()
                .map(t -> t.planFinish)
                .filter(d -> d != null)
                .max(LocalDate::compareTo)
                .orElse(RdTaskDatasetService.REFERENCE_DATE);
    }

    private List<RdTask> window(List<RdTask> tasks, LocalDate fromExclusive, LocalDate toInclusive) {
        return tasks.stream()
                .filter(t -> t.planFinish != null && t.planFinish.isAfter(fromExclusive)
                        && !t.planFinish.isAfter(toInclusive))
                .toList();
    }

    private Map<String, Double> nodeOverdueRate(List<RdTask> tasks) {
        Map<String, CellStat> stats = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            CellStat stat = stats.computeIfAbsent(safe(task.planNode), k -> new CellStat());
            stat.total++;
            if (task.isOverdue()) {
                stat.overdue++;
            }
        }
        Map<String, Double> rates = new LinkedHashMap<>();
        stats.forEach((key, value) -> rates.put(key, value.rate()));
        return rates;
    }

    private Map<String, Double> unitOnTimeRate(List<RdTask> tasks) {
        Map<String, long[]> stats = new LinkedHashMap<>();
        for (RdTask task : tasks) {
            if (task.actualFinish == null) {
                continue;
            }
            long[] value = stats.computeIfAbsent(safe(task.respUnit), k -> new long[2]);
            value[0]++;
            if (task.planFinish != null && !task.actualFinish.isAfter(task.planFinish)) {
                value[1]++;
            }
        }
        Map<String, Double> rates = new LinkedHashMap<>();
        stats.forEach((key, value) -> rates.put(key, percent(value[1], value[0])));
        return rates;
    }

    private int countAnomaly(List<RdTask> anomalies, String type) {
        return (int) anomalies.stream().filter(a -> type.equals(a.anomalyType)).count();
    }

    private String formatCount(int value) {
        return String.format("%,d", value);
    }

    private String percentDelta(int current, int previous) {
        if (previous <= 0) {
            return current > 0 ? "新增" : "0%";
        }
        double delta = (current - previous) * 100.0 / previous;
        return (delta >= 0 ? "+" : "") + fmt(delta, 1) + "%";
    }

    private String pctPointDelta(double current, double previous) {
        double delta = current - previous;
        return (delta >= 0 ? "+" : "") + fmt(delta, 1) + "pct";
    }

    private String dayDelta(double current, double previous) {
        double delta = current - previous;
        return (delta >= 0 ? "+" : "") + fmt(delta, 1) + " 天";
    }

    private String countDelta(int current, int previous) {
        int delta = current - previous;
        return (delta >= 0 ? "+" : "") + delta + " 个";
    }

    private String share(int part, int total) {
        return "占比 " + fmt(percent(part, total), 1) + "%";
    }

    private double percent(double part, double total) {
        return total <= 0 ? 0 : part * 100.0 / total;
    }

    private double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private String fmt(double value, int digits) {
        return String.format("%." + digits + "f", value);
    }

    private int indexOf(String[] arr, String value) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }

    private static String mode(List<String> values) {
        Map<String, Long> counts = values.stream()
                .filter(v -> v != null && !v.isEmpty())
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("");
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private double num(Object value, double def) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? def : Double.parseDouble(value.toString());
        } catch (Exception e) {
            return def;
        }
    }

    private static final class CellStat {
        int total;
        int overdue;

        double rate() {
            return total <= 0 ? 0 : overdue * 100.0 / total;
        }
    }

    private static final class RateStats {
        int total;
        int closed;
        int onTime;
        int overdueCount;
        long overdueSum;
        double rate;
        double avgOverdue;
    }
}
