package com.example.clean;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 飞控数据复杂清洗示例规则：
 * 1. 格式转换：字符串字段去首尾空格，data_ts 统一转为 long；
 * 2. 异常检测：过滤缺少设备号/时间戳、经纬度越界、高度异常的记录；
 * 3. 去重：同一 device_sn 仅保留 data_ts 最早的一条。
 */
public class FlightDataDemoCleanRule implements FlightControlCleanRule {

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> normalized = new ArrayList<>();
        int anomaly = 0;
        for (Map<String, Object> raw : rows) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Object value = entry.getValue();
                row.put(entry.getKey(), value instanceof String text ? text.trim() : value);
            }
            String deviceSn = str(row.get("device_sn"));
            Long dataTs = toLong(row.get("data_ts"));
            if (deviceSn.isEmpty() || dataTs == null) {
                anomaly++;
                continue;
            }
            row.put("device_sn", deviceSn);
            row.put("data_ts", dataTs);
            Double lat = toDouble(row.get("lat"));
            Double lon = toDouble(row.get("lon"));
            if ((lat != null && (lat < -90 || lat > 90))
                    || (lon != null && (lon < -180 || lon > 180))) {
                anomaly++;
                continue;
            }
            Double alt = toDouble(row.get("alt"));
            if (alt != null && (alt < -1000 || alt > 50000)) {
                anomaly++;
                continue;
            }
            normalized.add(row);
        }

        Map<String, Map<String, Object>> dedup = new LinkedHashMap<>();
        for (Map<String, Object> row : normalized) {
            String key = str(row.get("device_sn"));
            Map<String, Object> kept = dedup.get(key);
            if (kept == null || toLong(row.get("data_ts")) < toLong(kept.get("data_ts"))) {
                dedup.put(key, row);
            }
        }
        System.out.println("[FlightDataDemoCleanRule] 输入 " + rows.size() + " 条，异常过滤 "
                + anomaly + " 条，按 device_sn 去重后 " + dedup.size() + " 条");
        return new ArrayList<>(dedup.values());
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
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

    private Double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? null : Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }
}
