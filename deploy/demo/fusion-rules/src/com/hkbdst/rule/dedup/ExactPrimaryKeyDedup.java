package com.hkbdst.rule.dedup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 主键精确去重构建：按 device_sn + data_ts 组合主键精确去重，保留首次出现的记录。
 */
public class ExactPrimaryKeyDedup implements FlightControlCleanRule {

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, Map<String, Object>> dedup = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String key = str(row.get("device_sn")) + "|" + str(row.get("data_ts"));
            dedup.putIfAbsent(key, row);
        }
        return new ArrayList<>(dedup.values());
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
