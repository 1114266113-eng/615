package com.hkbdst.rule.fq;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 组件4：月度试飞质量趋势预测与研制优化建议。
 *
 * <p>输入 DWS_FLIGHT_RND_QUALITY 明细行，输出月度趋势、未来 3 个月线性预测
 * 与 3 条优化建议，写入 ADS_FQ_MONTHLY_TREND_ADVICE。
 */
public class FqMonthlyTrendAdviceRule implements FlightControlCleanRule {

    private static final double BASELINE = 80.0;

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        String batchId = "ETL-FQ";
        Timestamp etlTime = new Timestamp(System.currentTimeMillis());
        if (rows != null && !rows.isEmpty()) {
            String batch = FqRuleSupport.str(rows.get(0), "ETL_BATCH_ID");
            if (!batch.isEmpty()) {
                batchId = batch;
            }
            Object etl = FqRuleSupport.value(rows.get(0), "ETL_TIME");
            if (etl instanceof Timestamp) {
                etlTime = (Timestamp) etl;
            }
        }

        // 月度聚合（PLAN_FINISH_DATE 前 7 位）
        Map<String, List<Map<String, Object>>> months = new TreeMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String date = FqRuleSupport.str(row, "PLAN_FINISH_DATE");
                if (date.length() >= 7) {
                    months.computeIfAbsent(date.substring(0, 7), key -> new ArrayList<>()).add(row);
                }
            }
        }
        List<String> monthKeys = new ArrayList<>(months.keySet());
        int sortNo = 1;
        List<Double> rates = new ArrayList<>();
        for (String month : monthKeys) {
            List<Map<String, Object>> list = months.get(month);
            int flights = list.size();
            int onTime = 0;
            int fault = 0;
            int anomaly = 0;
            for (Map<String, Object> row : list) {
                if (FqRuleSupport.num(row, "OVERDUE_DAYS") == 0) {
                    onTime++;
                }
                if (FqRuleSupport.num(row, "FAULT_CODE_MAX") > 0) {
                    fault++;
                }
                if (!FqRuleSupport.str(row, "ANOMALY_TYPE_DETECT").isEmpty()) {
                    anomaly++;
                }
            }
            double onTimeRate = flights == 0 ? 0 : FqRuleSupport.round1(onTime * 100.0 / flights);
            rates.add(onTimeRate);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("PERIOD_TYPE", "MONTH");
            item.put("PERIOD_MONTH", month);
            item.put("FLIGHT_CNT", flights);
            item.put("ON_TIME_CNT", onTime);
            item.put("ON_TIME_RATE", onTimeRate);
            item.put("FAULT_ANOM_CNT", fault + anomaly);
            item.put("BASELINE_RATE", BASELINE);
            item.put("ADVICE_ID", "");
            item.put("PRIORITY", "");
            item.put("TARGET_UNIT", "");
            item.put("ACTION", "");
            item.put("DATA_SIGNAL", "");
            item.put("EXPECTED_EFFECT", "");
            item.put("SORT_NO", sortNo++);
            item.put("ETL_BATCH_ID", batchId);
            item.put("ETL_TIME", etlTime);
            out.add(item);
        }

        // 最小二乘线性回归：x=0..n-1, y=按期率
        double slope = 0;
        double intercept = 0;
        int n = rates.size();
        if (n > 1) {
            double sumX = 0;
            double sumY = 0;
            for (int i = 0; i < n; i++) {
                sumX += i;
                sumY += rates.get(i);
            }
            double meanX = sumX / n;
            double meanY = sumY / n;
            double numerator = 0;
            double denominator = 0;
            for (int i = 0; i < n; i++) {
                numerator += (i - meanX) * (rates.get(i) - meanY);
                denominator += (i - meanX) * (i - meanX);
            }
            slope = denominator == 0 ? 0 : numerator / denominator;
            intercept = meanY - slope * meanX;
        } else if (n == 1) {
            intercept = rates.get(0);
        }

        String lastMonth = monthKeys.isEmpty() ? "2026-11" : monthKeys.get(monthKeys.size() - 1);
        List<String> forecastMonths = nextMonths(lastMonth, 3);
        List<Double> forecastRates = new ArrayList<>();
        for (int i = 0; i < forecastMonths.size(); i++) {
            double rate = FqRuleSupport.round1(intercept + slope * (n + i));
            forecastRates.add(rate);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("PERIOD_TYPE", "FORECAST");
            item.put("PERIOD_MONTH", forecastMonths.get(i));
            item.put("FORECAST_RATE", rate);
            item.put("BASELINE_RATE", BASELINE);
            item.put("ADVICE_ID", "");
            item.put("PRIORITY", "");
            item.put("TARGET_UNIT", "");
            item.put("ACTION", "");
            item.put("DATA_SIGNAL", "");
            item.put("EXPECTED_EFFECT", "");
            item.put("SORT_NO", sortNo++);
            item.put("ETL_BATCH_ID", batchId);
            item.put("ETL_TIME", etlTime);
            out.add(item);
        }

        // 优化建议：按文档规则动态取数生成 3 条
        Map<String, List<Map<String, Object>>> unitGroups = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> projectGroups = new LinkedHashMap<>();
        int highRisk = 0;
        int p1 = 0;
        int thresholdAnom = 0;
        int gpsLost = 0;
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String unit = FqRuleSupport.str(row, "RESP_UNIT");
                unitGroups.computeIfAbsent(unit.isEmpty() ? "其他" : unit, key -> new ArrayList<>()).add(row);
                String project = FqRuleSupport.str(row, "PROJECT_CODE");
                projectGroups.computeIfAbsent(project.isEmpty() ? "其他" : project, key -> new ArrayList<>()).add(row);
                if ("高风险".equals(FqRuleSupport.str(row, "RISK_LEVEL"))) {
                    highRisk++;
                }
                if ("P1".equalsIgnoreCase(FqRuleSupport.str(row, "ANOMALY_LEVEL"))) {
                    p1++;
                }
                if ("threshold".equalsIgnoreCase(FqRuleSupport.str(row, "ANOMALY_TYPE_DETECT"))) {
                    thresholdAnom++;
                }
                if (FqRuleSupport.num(row, "GPS_FIX_MIN", Double.NaN) == 0) {
                    gpsLost++;
                }
            }
        }

        String lowestUnit = "航电研发中心";
        double lowestRate = 100;
        int lowestHighRisk = 0;
        for (Map.Entry<String, List<Map<String, Object>>> group : unitGroups.entrySet()) {
            int flights = group.getValue().size();
            int onTime = 0;
            int unitHigh = 0;
            for (Map<String, Object> row : group.getValue()) {
                if (FqRuleSupport.num(row, "OVERDUE_DAYS") == 0) {
                    onTime++;
                }
                if ("高风险".equals(FqRuleSupport.str(row, "RISK_LEVEL"))) {
                    unitHigh++;
                }
            }
            double rate = flights == 0 ? 0 : FqRuleSupport.round1(onTime * 100.0 / flights);
            if (rate < lowestRate) {
                lowestRate = rate;
                lowestUnit = group.getKey();
                lowestHighRisk = unitHigh;
            }
        }

        List<Map.Entry<String, List<Map<String, Object>>>> projectList =
                new ArrayList<>(projectGroups.entrySet());
        projectList.sort(Comparator.comparingInt(
                (Map.Entry<String, List<Map<String, Object>>> entry) -> faultCount(entry.getValue())).reversed());
        String faultTop1 = projectList.size() > 0 ? projectList.get(0).getKey() : "TMS-70";
        int faultTop1Cnt = projectList.size() > 0 ? faultCount(projectList.get(0).getValue()) : 0;
        String faultTop2 = projectList.size() > 1 ? projectList.get(1).getKey() : "IMA-800";
        int faultTop2Cnt = projectList.size() > 1 ? faultCount(projectList.get(1).getValue()) : 0;
        double lastForecast = forecastRates.isEmpty() ? 0 : forecastRates.get(forecastRates.size() - 1);

        int adviceSeq = 0;
        addAdvice(out, "REC-FQ-01", "高",
                "针对" + lowestUnit + "验证阶段试飞任务开展排期专项复核",
                "汇总高风险共 " + highRisk + " 架次；按承研单位按期率升序锁定最低单位（" + lowestUnit
                        + "，按期率 " + lowestRate + "%，含高风险 " + lowestHighRisk
                        + " 架次）；3 个月后趋势预测按期率 " + lastForecast + "%",
                "预计按期率提升 3~5 个百分点", lowestUnit, sortNo++, batchId, etlTime);
        addAdvice(out, "REC-FQ-02", "高",
                "开展电池欠压（bat_volt < 9.5V）与 P1 级遥测异常专项排查",
                "ANOMALY_LEVEL = P1 共 " + p1 + " 架次，其中 ANOMALY_TYPE_DETECT = threshold（电池欠压阈值异常）"
                        + "占 " + thresholdAnom + " 架次",
                "P1 异常闭环整改率提升", "航电研发中心 / 座舱显示研究所", sortNo++, batchId, etlTime);
        addAdvice(out, "REC-FQ-03", "中",
                "开展高故障型号（" + faultTop1 + " / " + faultTop2 + "）与 GPS 失锁专项核查",
                "按型号对飞控故障数降序取前两名（" + faultTop1 + " 故障 " + faultTop1Cnt + " 次、"
                        + faultTop2 + " 故障 " + faultTop2Cnt + " 次）；全主题 GPS 失锁共计 " + gpsLost + " 架次",
                "飞控故障率与失锁风险下降", "系统总体部 / 机电事业部", sortNo++, batchId, etlTime);
        return out;
    }

    private int faultCount(List<Map<String, Object>> rows) {
        int count = 0;
        for (Map<String, Object> row : rows) {
            if (FqRuleSupport.num(row, "FAULT_CODE_MAX") > 0) {
                count++;
            }
        }
        return count;
    }

    private void addAdvice(List<Map<String, Object>> out, String adviceId, String priority, String action,
                           String signal, String effect, String targetUnit, int sortNo,
                           String batchId, Timestamp etlTime) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("PERIOD_TYPE", "ADVICE");
        item.put("PERIOD_MONTH", "");
        item.put("FLIGHT_CNT", 0);
        item.put("ON_TIME_RATE", 0);
        item.put("FAULT_ANOM_CNT", 0);
        item.put("BASELINE_RATE", BASELINE);
        item.put("FORECAST_RATE", 0);
        item.put("ADVICE_ID", adviceId);
        item.put("PRIORITY", priority);
        item.put("TARGET_UNIT", targetUnit);
        item.put("ACTION", action);
        item.put("DATA_SIGNAL", signal);
        item.put("EXPECTED_EFFECT", effect);
        item.put("SORT_NO", sortNo);
        item.put("ETL_BATCH_ID", batchId);
        item.put("ETL_TIME", etlTime);
        out.add(item);
    }

    /** yyyy-MM 之后的 count 个月 */
    private List<String> nextMonths(String month, int count) {
        List<String> list = new ArrayList<>();
        int year = 2026;
        int mon = 11;
        try {
            year = Integer.parseInt(month.substring(0, 4));
            mon = Integer.parseInt(month.substring(5, 7));
        } catch (Exception ignore) {
            // 保持默认
        }
        for (int i = 0; i < count; i++) {
            mon++;
            if (mon > 12) {
                mon = 1;
                year++;
            }
            list.add(String.format("%04d-%02d", year, mon));
        }
        return list;
    }
}
