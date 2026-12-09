package com.hkbdst.rule.fq;

import java.util.Map;

/** 飞控规则公共取值工具（每个规则 jar 需一并打包本类） */
public final class FqRuleSupport {

    private FqRuleSupport() {
    }

    public static Object value(Map<String, Object> row, String key) {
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

    public static String str(Map<String, Object> row, String key) {
        Object v = value(row, key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    public static double num(Map<String, Object> row, String key) {
        return num(row, key, 0);
    }

    public static double num(Map<String, Object> row, String key, double defaultValue) {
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

    public static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
