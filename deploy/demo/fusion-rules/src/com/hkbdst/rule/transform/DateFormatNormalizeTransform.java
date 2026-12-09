package com.hkbdst.rule.transform;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;

/**
 * 日期格式标准化构建：把日期时间字符串统一为配置的目标格式。
 *
 * <p>支持参数 dateFormat，默认 yyyy-MM-dd HH:mm:ss，可选 yyyy-MM-dd、yyyy/MM/dd、yyyyMMdd 等。
 * 源格式兼容 yyyy-MM-dd、yyyy/MM/dd、yyyy-MM-ddTHH:mm:ss、yyyy/MM/dd HH:mm:ss 等写法。
 */
public class DateFormatNormalizeTransform implements FlightControlCleanRule {

    private static final String DEFAULT_FORMAT = "yyyy-MM-dd HH:mm:ss";
    private static final List<String> ALLOWED_FORMATS = Arrays.asList(
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd", "yyyy/MM/dd", "yyyyMMdd");
    private static final Pattern DATE_LIKE = Pattern.compile(
            "^\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}([ T]\\d{1,2}:\\d{2}(:\\d{2})?)?$|^\\d{8}$");
    private static final String[] SOURCE_PATTERNS = {
            "yyyy-MM-dd HH:mm:ss", "yyyy/MM/dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm", "yyyy-MM-dd", "yyyy/MM/dd", "yyyyMMdd"
    };

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows) {
        return clean(rows, null);
    }

    @Override
    public List<Map<String, Object>> clean(List<Map<String, Object>> rows, Map<String, Object> params) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        SimpleDateFormat target = new SimpleDateFormat(resolveFormat(params));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> raw : rows) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Object value = entry.getValue();
                if (value instanceof String text) {
                    String trimmed = text.trim();
                    row.put(entry.getKey(), DATE_LIKE.matcher(trimmed).matches()
                            ? normalizeDate(trimmed, target) : trimmed);
                } else {
                    row.put(entry.getKey(), value);
                }
            }
            result.add(row);
        }
        return result;
    }

    private String resolveFormat(Map<String, Object> params) {
        Object raw = params == null ? null : params.get("dateFormat");
        if (raw == null || String.valueOf(raw).trim().isEmpty()) {
            return DEFAULT_FORMAT;
        }
        String format = String.valueOf(raw).trim();
        return ALLOWED_FORMATS.contains(format) ? format : DEFAULT_FORMAT;
    }

    private String normalizeDate(String text, SimpleDateFormat target) {
        for (String pattern : SOURCE_PATTERNS) {
            // 纯数字 8 位仅在源格式为 yyyyMMdd 时匹配
            if ("yyyyMMdd".equals(pattern) && !text.matches("^\\d{8}$")) {
                continue;
            }
            try {
                SimpleDateFormat source = new SimpleDateFormat(pattern);
                source.setLenient(false);
                Date date = source.parse(text);
                if (date != null) {
                    return target.format(date);
                }
            } catch (Exception ignore) {
                // 尝试下一个格式
            }
        }
        return text;
    }
}
