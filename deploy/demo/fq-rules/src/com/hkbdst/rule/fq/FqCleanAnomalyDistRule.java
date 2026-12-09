package com.hkbdst.rule.fq;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 组件3：飞控试飞异常结果与故障分布。
 *
 * <p>输入 DWS_FLIGHT_RND_QUALITY 明细行，输出按型号 / 飞行模式 / 遥测异常类型的
 * 分布行，写入 ADS_FQ_ANOMALY_FAULT_DIST。
 */
public class FqCleanAnomalyDistRule implements FlightControlCleanRule {

    private static final String[] PROJECT_ORDER = {"HUD-60", "DAU-50", "IMA-800", "TMS-70"};

    private static final Map<String, String[]> ANOMALY_LABEL = new LinkedHashMap<>();

    static {
        ANOMALY_LABEL.put("threshold", new String[]{"电池欠压阈值", "P1"});
        ANOMALY_LABEL.put("3sigma", new String[]{"过载 3σ 突变", "P2"});
        ANOMALY_LABEL.put("boxplot", new String[]{"气压箱线离群", "P1"});
        ANOMALY_LABEL.put("logic", new String[]{"未解锁高 PWM", "P1"});
        ANOMALY_LABEL.put("garbled", new String[]{"报文格式异常", "P3"});
    }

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
        int sortNo = 1;

        // 1. 按型号
        Map<String, List<Map<String, Object>>> projectGroups = new LinkedHashMap<>();
        for (String project : PROJECT_ORDER) {
            projectGroups.put(project, new ArrayList<>());
        }
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String project = FqRuleSupport.str(row, "PROJECT_CODE");
                projectGroups.computeIfAbsent(project.isEmpty() ? "其他" : project,
                        key -> new ArrayList<>()).add(row);
            }
        }
        for (Map.Entry<String, List<Map<String, Object>>> group : projectGroups.entrySet()) {
            if (group.getValue().isEmpty()) {
                continue;
            }
            sortNo = addDist(out, "PROJECT", group.getKey(), group.getKey(), "", group.getValue(),
                    sortNo, batchId, etlTime);
        }

        // 2. 按飞行模式
        Map<Integer, List<Map<String, Object>>> modeGroups = new TreeMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                int mode = (int) FqRuleSupport.num(row, "FLIGHT_MODE");
                modeGroups.computeIfAbsent(mode, key -> new ArrayList<>()).add(row);
            }
        }
        for (Map.Entry<Integer, List<Map<String, Object>>> group : modeGroups.entrySet()) {
            String name = "模式 " + group.getKey();
            sortNo = addDist(out, "MODE", name, name, "", group.getValue(), sortNo, batchId, etlTime);
        }

        // 3. 遥测异常检测类型
        Map<String, List<Map<String, Object>>> anomalyGroups = new LinkedHashMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String type = FqRuleSupport.str(row, "ANOMALY_TYPE_DETECT");
                if (!type.isEmpty()) {
                    anomalyGroups.computeIfAbsent(type, key -> new ArrayList<>()).add(row);
                }
            }
        }
        for (Map.Entry<String, List<Map<String, Object>>> group : anomalyGroups.entrySet()) {
            String type = group.getKey();
            String[] meta = ANOMALY_LABEL.getOrDefault(type, new String[]{type, "—"});
            String itemLabel = meta[0] + " (" + meta[1] + ")";
            String level = meta[1];
            if ("—".equals(level)) {
                level = FqRuleSupport.str(group.getValue().get(0), "ANOMALY_LEVEL");
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("DIST_TYPE", "ANOMALY");
            item.put("ITEM_NAME", type);
            item.put("ITEM_LABEL", itemLabel);
            item.put("ANOM_LEVEL", level);
            item.put("ANOM_CNT", group.getValue().size());
            item.put("FLIGHT_CNT", group.getValue().size());
            item.put("FAULT_CNT_REG", 0);
            item.put("WARN_CNT", 0);
            item.put("GPS_LOST_CNT", 0);
            item.put("SORT_NO", sortNo++);
            item.put("ETL_BATCH_ID", batchId);
            item.put("ETL_TIME", etlTime);
            out.add(item);
        }
        return out;
    }

    private int addDist(List<Map<String, Object>> out, String distType, String itemName, String itemLabel,
                        String anomLevel, List<Map<String, Object>> list, int sortNo,
                        String batchId, Timestamp etlTime) {
        int fault = 0;
        int warn = 0;
        int gpsLost = 0;
        for (Map<String, Object> row : list) {
            if (FqRuleSupport.num(row, "FAULT_CODE_MAX") > 0) {
                fault++;
            }
            if (FqRuleSupport.num(row, "WARN_CODE_MAX") > 0) {
                warn++;
            }
            if (FqRuleSupport.num(row, "GPS_FIX_MIN", Double.NaN) == 0) {
                gpsLost++;
            }
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("DIST_TYPE", distType);
        item.put("ITEM_NAME", itemName);
        item.put("ITEM_LABEL", itemLabel);
        item.put("ANOM_LEVEL", anomLevel);
        item.put("ANOM_CNT", 0);
        item.put("FAULT_CNT_REG", fault);
        item.put("WARN_CNT", warn);
        item.put("GPS_LOST_CNT", gpsLost);
        item.put("FLIGHT_CNT", list.size());
        item.put("SORT_NO", sortNo);
        item.put("ETL_BATCH_ID", batchId);
        item.put("ETL_TIME", etlTime);
        out.add(item);
        return sortNo + 1;
    }
}
