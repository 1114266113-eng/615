package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import cn.hutool.core.util.IdUtil;

/**
 * 离线开发通用取值 / 时间工具：参数归一化、时次与业务日期生成、日志截断。
 *
 * <p>这些方法在构件（请求线程）与执行引擎（异步线程）里都要用，所以做成无状态静态工具，
 * 不依赖任何 Spring 上下文。
 */
public final class DevValues {

    private static final DateTimeFormatter MANUAL_BATCH =
            DateTimeFormatter.ofPattern(DevNodeConstants.BATCH_MANUAL_PATTERN);
    private static final DateTimeFormatter MINUTE_BATCH =
            DateTimeFormatter.ofPattern(DevNodeConstants.BATCH_MINUTE_PATTERN);
    private static final DateTimeFormatter HOUR_BATCH =
            DateTimeFormatter.ofPattern(DevNodeConstants.BATCH_HOUR_PATTERN);
    private static final DateTimeFormatter DAY_BATCH =
            DateTimeFormatter.ofPattern(DevNodeConstants.BATCH_DAY_PATTERN);
    private static final DateTimeFormatter BIZ_DATE =
            DateTimeFormatter.ofPattern(DevNodeConstants.BIZ_DATE_PATTERN);

    private DevValues() {
    }

    // ==================== 取值 ====================

    /** 转字符串并去掉首尾空白（null → 空串） */
    public static String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    /** 空串转 null（落库时空值统一写 NULL，避免 '' 进数字列） */
    public static String trimToNull(String value) {
        String text = str(value);
        return text.isEmpty() ? null : text;
    }

    /** 取第一个非空值 */
    public static String firstNonEmpty(String current, Object fallback) {
        String text = str(current);
        return text.isEmpty() ? str(fallback) : text;
    }

    public static int intValue(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 数字取值，非法或空时返回 null（用于「不传即不更新」的可选列） */
    public static Integer intOrNull(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long longOrNull(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean boolValue(Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        return "1".equals(text) || "true".equalsIgnoreCase(text) || "yes".equalsIgnoreCase(text);
    }

    /** 参数是否显式传了键（用于「不传即不更新」判定，与「传了空串表示清空」区分） */
    public static boolean has(Map<?, ?> param, String key) {
        return param != null && param.containsKey(key);
    }

    /** List&lt;Map&gt; 归一化：非列表或元素非 Map 时返回空列表 */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> asMapList(Object raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (!(raw instanceof List)) {
            return result;
        }
        for (Object item : (List<?>) raw) {
            if (item instanceof Map) {
                result.add(new LinkedHashMap<>((Map<String, Object>) item));
            }
        }
        return result;
    }

    /** 字符串列表归一化（过滤空串） */
    public static List<String> asStringList(Object raw) {
        List<String> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                String text = str(item);
                if (!text.isEmpty()) {
                    result.add(text);
                }
            }
            return result;
        }
        // 兼容前端以逗号/换行分隔的字符串传入
        for (String item : str(raw).split("[,\\r\\n]")) {
            String text = item.trim();
            if (!text.isEmpty()) {
                result.add(text);
            }
        }
        return result;
    }

    /** 分布式主键（雪花ID字符串）：跨表引用同一个 ID 时由构件生成后传参 */
    public static String newId() {
        return IdUtil.getSnowflakeNextIdStr();
    }

    // ==================== 时次 / 业务日期 ====================

    /**
     * 生成执行时次 {@code run_batch}。
     *
     * <p>手工运行取触发时刻（秒级，天然唯一）；定时运行按调度周期取<b>严格时次</b>，
     * 同一周期内重复扫描得到同一个时次，靠唯一键 {@code uk_dev_flow_run(flow_id, run_batch)} 去重。
     *
     * @param now    触发时刻
     * @param cycle  调度周期（minute / hour / day / week / month），手工运行时可为空
     * @param manual 是否手工运行
     */
    public static String runBatch(LocalDateTime now, String cycle, boolean manual) {
        LocalDateTime time = now == null ? LocalDateTime.now() : now;
        if (manual) {
            return time.format(MANUAL_BATCH);
        }
        String value = str(cycle);
        if (DevNodeConstants.CYCLE_HOUR.equals(value)) {
            return time.withMinute(0).withSecond(0).withNano(0).format(HOUR_BATCH);
        }
        if (DevNodeConstants.CYCLE_DAY.equals(value) || DevNodeConstants.CYCLE_WEEK.equals(value)
                || DevNodeConstants.CYCLE_MONTH.equals(value)) {
            return time.toLocalDate().atStartOfDay().format(DAY_BATCH);
        }
        // 默认按分钟（与 cron 的最细粒度一致）
        return time.withSecond(0).withNano(0).format(MINUTE_BATCH);
    }

    /** 业务日期 yyyyMMdd：取时次的日期部分（时次形如 20260916_0100 / 20260916_010000） */
    public static String bizDateOf(String runBatch) {
        String text = str(runBatch).replace("_", "");
        if (text.length() >= 8) {
            return text.substring(0, 8);
        }
        return LocalDate.now().format(BIZ_DATE);
    }

    /** 时间列取值：兼容 Timestamp / LocalDateTime / Date / 字符串 */
    public static LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        if (value instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) value).toLocalDateTime();
        }
        if (value instanceof java.util.Date) {
            return LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), ZoneId.systemDefault());
        }
        String text = str(value);
        if (text.isEmpty()) {
            return null;
        }
        try {
            String normalized = text.replace('T', ' ');
            if (normalized.length() > 19) {
                normalized = normalized.substring(0, 19);
            }
            return LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 两时刻之间的秒数（起始为空时按 0 计） */
    public static int secondsBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null) {
            return 0;
        }
        LocalDateTime end = to == null ? LocalDateTime.now() : to;
        long seconds = ChronoUnit.SECONDS.between(from, end);
        return seconds <= 0 ? 0 : (int) seconds;
    }

    // ==================== 日志 ====================

    /**
     * 日志截断：{@code log_text} 是 LONGTEXT，但一次刷卡 SQL 的错误日志可能极大，
     * 超过上限时保留头尾（各半），中间标注被省略的字符数。
     */
    public static String cutLog(String log) {
        if (log == null) {
            return null;
        }
        if (log.length() <= DevNodeConstants.LOG_MAX_LENGTH) {
            return log;
        }
        int keep = DevNodeConstants.LOG_MAX_LENGTH / 2;
        String head = log.substring(0, keep);
        String tail = log.substring(log.length() - keep);
        return head + "\n...[日志过长，已省略 " + (log.length() - keep * 2) + " 字符]...\n" + tail;
    }

    /** 不可变空 Map（避免各处写 Collections.emptyMap() 的泛型告警） */
    public static Map<String, Object> emptyMap() {
        return Collections.emptyMap();
    }

    // ==================== 日志敏感信息脱敏 ====================

    private static final Pattern PATTERN_DICT_PASSWORD =
            Pattern.compile("(?i)([\"']?(?:password|pwd|secret|passwd)[\"']?\\s*[:=]\\s*[\"'])([^\"',\\s]+)([\"']?)");

    private static final Pattern PATTERN_KV_PASSWORD =
            Pattern.compile("(?i)(\\b[A-Za-z0-9_]*(?:password|pwd|secret|passwd)\\b\\s*=\\s*['\"]?)([^'\"\\s&,;]+)(['\"]?)");

    private static final Pattern PATTERN_URL_PASSWORD =
            Pattern.compile("(?i)(://[^:/@\\s]+:)([^/@\\s]+)(@)");

    /**
     * 日志敏感信息脱敏：将日志中的密码、秘钥等敏感凭证替换为 ******。
     *
     * <p>包含通用规则脱敏（JSON / 字典 / 环境变量键值对 / URL 内联密码），
     * 以及已知凭据明文精准替换（针对用户通过 {@code print(password)} 单独打印密码的场景）。
     *
     * @param line           单行日志文本
     * @param sensitiveWords 已知的敏感明文集合（如当前节点关联的数据源密码）
     * @return 脱敏后的日志文本
     */
    public static String maskLog(String line, Collection<String> sensitiveWords) {
        if (line == null || line.isEmpty()) {
            return line;
        }
        String result = line;
        // 1. 通用规则脱敏：JSON / 字典 / 键值对 / URL 内联密码
        result = PATTERN_DICT_PASSWORD.matcher(result).replaceAll("$1******$3");
        result = PATTERN_KV_PASSWORD.matcher(result).replaceAll("$1******$3");
        result = PATTERN_URL_PASSWORD.matcher(result).replaceAll("$1******$3");

        // 2. 精确明文替换：针对 print(cfg['password']) 这类未带键名的单独明文输出
        if (sensitiveWords != null) {
            for (String word : sensitiveWords) {
                if (word != null && word.length() >= 4) {
                    result = result.replace(word, "******");
                }
            }
        }
        return result;
    }
}
