package com.hkbdst.rule.anomaly;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 关键字段缺失检测构建：按配置的字段列表过滤缺失/无效记录（默认 device_sn、data_ts）。
 */
public class RequiredFieldNullCheck implements FlightControlCleanRule {

    private static final List<String> DEFAULT_FIELDS = Arrays.asList("device_sn", "data_ts");

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        return clean(rows, null);
    }

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows, Map<String, Object> params) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> fields = resolveFields(params);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (isValid(row, fields)) {
                result.add(row);
            }
        }
        return result;
    }

    private List<String> resolveFields(Map<String, Object> params) {
        Object raw = params == null ? null : params.get("fields");
        List<String> fields = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    fields.add(String.valueOf(item).trim());
                }
            }
        } else if (raw != null) {
            for (String item : String.valueOf(raw).split(",")) {
                if (!item.trim().isEmpty()) {
                    fields.add(item.trim());
                }
            }
        }
        return fields.isEmpty() ? DEFAULT_FIELDS : fields;
    }

    private boolean isValid(Map<String, Object> row, List<String> fields) {
        for (String field : fields) {
            Object value = value(row, field);
            if (value == null || String.valueOf(value).trim().isEmpty()) {
                return false;
            }
            // 时间戳字段还要求可解析为数值
            if ("data_ts".equalsIgnoreCase(field) && toLong(value) == null) {
                return false;
            }
        }
        return true;
    }

    private Object value(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        Object direct = row.get(key);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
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
