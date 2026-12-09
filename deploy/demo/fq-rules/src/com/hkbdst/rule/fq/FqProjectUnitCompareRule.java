package com.hkbdst.rule.fq;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 组件2：型号与承研单位试飞进度及风险对比。
 *
 * <p>输入 DWS_FLIGHT_RND_QUALITY 明细行，按型号 / 承研单位 / 计划节点分组，
 * 输出 ADS_FQ_PROJECT_UNIT_COMPARE 行。
 */
public class FqProjectUnitCompareRule implements FlightControlCleanRule {

    private static final String[][] DIMS = {
            {"PROJECT", "PROJECT_CODE"},
            {"UNIT", "RESP_UNIT"},
            {"PLAN_NODE", "PLAN_NODE"},
    };

    /** 各维度分组的展示顺序（与页面文档一致） */
    private static final java.util.Map<String, String[]> DIM_ORDER = new java.util.HashMap<>();

    static {
        DIM_ORDER.put("PROJECT", new String[]{"HUD-60", "DAU-50", "IMA-800", "TMS-70"});
        DIM_ORDER.put("UNIT", new String[]{"航电研发中心", "机电事业部", "系统总体部", "座舱显示研究所"});
        DIM_ORDER.put("PLAN_NODE", new String[]{"验证", "鉴定"});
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
        for (String[] dim : DIMS) {
            String dimType = dim[0];
            String field = dim[1];
            Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
            String[] order = DIM_ORDER.getOrDefault(dimType, new String[0]);
            for (String name : order) {
                groups.put(name, new ArrayList<>());
            }
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    String name = FqRuleSupport.str(row, field);
                    if (name.isEmpty()) {
                        name = "其他";
                    }
                    groups.computeIfAbsent(name, key -> new ArrayList<>()).add(row);
                }
            }
            for (Map.Entry<String, List<Map<String, Object>>> group : groups.entrySet()) {
                if (group.getValue().isEmpty()) {
                    continue;
                }
                List<Map<String, Object>> list = group.getValue();
                int flights = list.size();
                int high = 0;
                int faultAnom = 0;
                int onTime = 0;
                int fault = 0;
                int anomaly = 0;
                double riskSum = 0;
                for (Map<String, Object> row : list) {
                    if ("高风险".equals(FqRuleSupport.str(row, "RISK_LEVEL"))) {
                        high++;
                    }
                    boolean rowFault = FqRuleSupport.num(row, "FAULT_CODE_MAX") > 0;
                    boolean rowAnom = !FqRuleSupport.str(row, "ANOMALY_TYPE_DETECT").isEmpty();
                    if (rowFault || rowAnom) {
                        faultAnom++;
                    }
                    if (rowFault) {
                        fault++;
                    }
                    if (rowAnom) {
                        anomaly++;
                    }
                    if (FqRuleSupport.num(row, "OVERDUE_DAYS") == 0) {
                        onTime++;
                    }
                    riskSum += FqRuleSupport.num(row, "RISK_SCORE");
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("DIM_TYPE", dimType);
                item.put("DIM_NAME", group.getKey());
                item.put("FLIGHT_CNT", flights);
                item.put("HIGH_RISK_CNT", high);
                item.put("FAULT_ANOM_CNT", faultAnom);
                item.put("ON_TIME_RATE", flights == 0 ? 0 : FqRuleSupport.round1(onTime * 100.0 / flights));
                item.put("AVG_RISK_SCORE", flights == 0 ? 0 : FqRuleSupport.round1(riskSum / flights));
                item.put("FAULT_CNT", fault);
                item.put("ANOM_CNT", anomaly);
                item.put("SORT_NO", sortNo++);
                item.put("ETL_BATCH_ID", batchId);
                item.put("ETL_TIME", etlTime);
                out.add(item);
            }
        }
        return out;
    }
}
