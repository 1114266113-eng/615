package com.hkbdst.rule.dedup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 相似度去重构建：按航班号 / 设备号 / 飞行模式构造记录签名，
 * 使用字符二元组 Jaccard 相似度聚类，相似度达到阈值（默认 0.85）视为重复，保留 data_ts 最早的一条。
 */
public class FuzzySimilarityDedup implements FlightControlCleanRule {

    private static final double DEFAULT_THRESHOLD = 0.85;

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        return clean(rows, null);
    }

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows, Map<String, Object> params) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        double threshold = resolveThreshold(params);
        List<Map<String, Object>> kept = new ArrayList<>();
        List<Set<String>> keptSignatures = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Set<String> signature = signature(row);
            int match = -1;
            for (int i = 0; i < keptSignatures.size(); i++) {
                if (jaccard(signature, keptSignatures.get(i)) >= threshold) {
                    match = i;
                    break;
                }
            }
            if (match < 0) {
                kept.add(row);
                keptSignatures.add(signature);
                continue;
            }
            // 同一相似簇保留 data_ts 最早的一条
            Map<String, Object> exist = kept.get(match);
            Long current = toLong(value(row, "data_ts"));
            Long prev = toLong(value(exist, "data_ts"));
            if (current != null && (prev == null || current < prev)) {
                kept.set(match, row);
            }
        }
        return kept;
    }

    private double resolveThreshold(Map<String, Object> params) {
        Object raw = params == null ? null : params.get("threshold");
        if (raw == null) {
            return DEFAULT_THRESHOLD;
        }
        try {
            double value = Double.parseDouble(String.valueOf(raw).trim());
            return value > 0 && value <= 1 ? value : DEFAULT_THRESHOLD;
        } catch (Exception e) {
            return DEFAULT_THRESHOLD;
        }
    }

    /** 记录签名：航班号 | 设备号 | 飞行模式，转为字符二元组集合 */
    private Set<String> signature(Map<String, Object> row) {
        String text = (str(value(row, "flight_no")) + "|"
                + str(value(row, "device_sn")) + "|"
                + str(value(row, "flight_mode"))).toLowerCase();
        Set<String> grams = new HashSet<>();
        for (int i = 0; i + 1 < text.length(); i++) {
            grams.add(text.substring(i, i + 2));
        }
        if (grams.isEmpty()) {
            grams.add(text);
        }
        return grams;
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 1;
        }
        int intersection = 0;
        for (String item : a) {
            if (b.contains(item)) {
                intersection++;
            }
        }
        int union = a.size() + b.size() - intersection;
        return union == 0 ? 0 : (double) intersection / union;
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
}
