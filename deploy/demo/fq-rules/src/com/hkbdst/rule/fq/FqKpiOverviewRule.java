package com.hkbdst.rule.fq;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 组件1：飞控研制质量总览 KPI。
 *
 * <p>输入 DWS_FLIGHT_RND_QUALITY 明细行，输出 ADS_FQ_KPI_OVERVIEW 指标行。
 */
public class FqKpiOverviewRule implements FlightControlCleanRule {

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        int total = rows == null ? 0 : rows.size();
        int verify = 0;
        int cert = 0;
        int normal = 0;
        int onTime = 0;
        int overdue = 0;
        double overdueSum = 0;
        double riskSum = 0;
        int highRisk = 0;
        int fault = 0;
        int anomaly = 0;
        int p1 = 0;
        int warn = 0;
        int gpsLost = 0;
        java.util.Set<String> tasks = new java.util.HashSet<>();
        java.util.Set<String> projects = new java.util.HashSet<>();
        String batchId = "ETL-FQ";
        Timestamp etlTime = new Timestamp(System.currentTimeMillis());

        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String planNode = str(row, "PLAN_NODE");
                if ("验证".equals(planNode)) {
                    verify++;
                } else if ("鉴定".equals(planNode)) {
                    cert++;
                }
                String taskId = str(row, "TASK_ID");
                if (!taskId.isEmpty()) {
                    tasks.add(taskId);
                }
                String project = str(row, "PROJECT_CODE");
                if (!project.isEmpty()) {
                    projects.add(project);
                }
                double faultCode = num(row, "FAULT_CODE_MAX");
                String anomalyType = str(row, "ANOMALY_TYPE_DETECT");
                double gpsFix = num(row, "GPS_FIX_MIN", Double.NaN);
                boolean isNormal = faultCode == 0 && anomalyType.isEmpty()
                        && (Double.isNaN(gpsFix) || gpsFix != 0);
                if (isNormal) {
                    normal++;
                }
                double overdueDays = num(row, "OVERDUE_DAYS");
                if (overdueDays == 0) {
                    onTime++;
                } else {
                    overdue++;
                }
                overdueSum += overdueDays;
                riskSum += num(row, "RISK_SCORE");
                if ("高风险".equals(str(row, "RISK_LEVEL"))) {
                    highRisk++;
                }
                if (faultCode > 0) {
                    fault++;
                }
                if (!anomalyType.isEmpty()) {
                    anomaly++;
                }
                if ("P1".equalsIgnoreCase(str(row, "ANOMALY_LEVEL"))) {
                    p1++;
                }
                if (num(row, "WARN_CODE_MAX") > 0) {
                    warn++;
                }
                if (!Double.isNaN(gpsFix) && gpsFix == 0) {
                    gpsLost++;
                }
                if (!str(row, "ETL_BATCH_ID").isEmpty()) {
                    batchId = str(row, "ETL_BATCH_ID");
                }
                Object etl = value(row, "ETL_TIME");
                if (etl instanceof Timestamp) {
                    etlTime = (Timestamp) etl;
                }
            }
        }

        double normalRate = total == 0 ? 0 : round1(normal * 100.0 / total);
        double onTimeRate = total == 0 ? 0 : round1(onTime * 100.0 / total);
        double avgOverdue = total == 0 ? 0 : round1(overdueSum / total);
        double avgRisk = total == 0 ? 0 : round1(riskSum / total);

        List<Map<String, Object>> out = new ArrayList<>();
        int seq = 1;
        seq = add(out, seq, "FLIGHT_TOTAL", "试飞总架次", total, "架次", "验证 " + verify + " · 鉴定 " + cert, batchId, etlTime);
        seq = add(out, seq, "VERIFY_CNT", "验证阶段架次", verify, "架次", "", batchId, etlTime);
        seq = add(out, seq, "CERT_CNT", "鉴定阶段架次", cert, "架次", "", batchId, etlTime);
        seq = add(out, seq, "TASK_CNT", "关联试验任务", tasks.size(), "项", "", batchId, etlTime);
        seq = add(out, seq, "PRODUCT_CNT", "覆盖航电产品", projects.size(), "型", "", batchId, etlTime);
        seq = add(out, seq, "NORMAL_RATE", "试飞遥测正常率", normalRate, "%",
                "正常 " + normal + " · 异常涉险 " + (total - normal), batchId, etlTime);
        seq = add(out, seq, "NORMAL_CNT", "遥测正常架次", normal, "架次", "", batchId, etlTime);
        seq = add(out, seq, "ABNORMAL_CNT", "异常涉险架次", total - normal, "架次", "", batchId, etlTime);
        seq = add(out, seq, "ONTIME_RATE", "试验任务按期率", onTimeRate, "%",
                "考核目标 80% · 超期 " + overdue + " 架次 · 均值 " + avgOverdue + " 天", batchId, etlTime);
        seq = add(out, seq, "ONTIME_CNT", "按期架次", onTime, "架次", "", batchId, etlTime);
        seq = add(out, seq, "OVERDUE_CNT", "超期架次", overdue, "架次", "", batchId, etlTime);
        seq = add(out, seq, "AVG_OVERDUE", "平均超期天数", avgOverdue, "天", "", batchId, etlTime);
        seq = add(out, seq, "HIGH_RISK_CNT", "高风险试飞架次", highRisk, "架次",
                "综合风险分 ≥ 75 · 平均风险分 " + avgRisk, batchId, etlTime);
        seq = add(out, seq, "AVG_RISK", "平均风险分", avgRisk, "分", "", batchId, etlTime);
        seq = add(out, seq, "FAULT_CNT", "飞控故障架次", fault, "架次", "", batchId, etlTime);
        seq = add(out, seq, "ANOM_CNT", "遥测异常架次", anomaly, "架次", "", batchId, etlTime);
        seq = add(out, seq, "P1_CNT", "P1 严重异常", p1, "架次", "", batchId, etlTime);
        seq = add(out, seq, "WARN_CNT", "飞控告警架次", warn, "架次", "", batchId, etlTime);
        add(out, seq, "GPS_LOST_CNT", "GPS 失锁架次", gpsLost, "架次", "", batchId, etlTime);
        return out;
    }

    private int add(List<Map<String, Object>> out, int seq, String code, String name, Object value,
                    String unit, String subText, String batchId, Timestamp etlTime) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("ITEM_CODE", code);
        item.put("ITEM_NAME", name);
        item.put("ITEM_VALUE", value);
        item.put("ITEM_UNIT", unit);
        item.put("SUB_TEXT", subText);
        item.put("SORT_NO", seq);
        item.put("ETL_BATCH_ID", batchId);
        item.put("ETL_TIME", etlTime);
        out.add(item);
        return seq + 1;
    }

    static Object value(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        Object v = row.get(key);
        if (v != null) {
            return v;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    static String str(Map<String, Object> row, String key) {
        Object v = value(row, key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    static double num(Map<String, Object> row, String key) {
        return num(row, key, 0);
    }

    static double num(Map<String, Object> row, String key, double defaultValue) {
        Object v = value(row, key);
        if (v == null) {
            return defaultValue;
        }
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(v).trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
