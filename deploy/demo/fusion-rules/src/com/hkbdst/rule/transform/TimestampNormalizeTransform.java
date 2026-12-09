package com.hkbdst.rule.transform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 时间戳统一转换构建：
 * 1. 所有字符串字段去首尾空格；
 * 2. data_ts 统一转为 long（毫秒时间戳）。
 */
public class TimestampNormalizeTransform implements FlightControlCleanRule {

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> raw : rows) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Object value = entry.getValue();
                row.put(entry.getKey(), value instanceof String text ? text.trim() : value);
            }
            Long dataTs = toLong(row.get("data_ts"));
            if (dataTs != null) {
                row.put("data_ts", dataTs);
            }
            result.add(row);
        }
        return result;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? null : Long.parseLong(value.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }
}
