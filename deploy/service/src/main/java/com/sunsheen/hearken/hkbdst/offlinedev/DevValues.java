package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.scheduling.support.CronExpression;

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
    private static final DateTimeFormatter SECOND_BATCH =
            DateTimeFormatter.ofPattern(DevNodeConstants.BATCH_SECOND_PATTERN);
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
     * 生成执行时次 {@code run_batch}（手工运行、以及直接调用运行接口且未传时次时的兜底）。
     *
     * <p><b>定时运行不用本方法</b>：调度器按 cron 命中秒生成 {@link #scheduledBatch(LocalDateTime)}，
     * 因此秒级调度上线后 {@code cycle} 不再参与时次计算（否则一分钟内的多次命中会被压成同一个时次，
     * 被 {@code uk_dev_flow_run(flow_id, run_batch)} 去重成 1 次）。
     *
     * @param now    触发时刻
     * @param manual 是否手工运行（false 时按秒级时次兜底）
     */
    public static String runBatch(LocalDateTime now, boolean manual) {
        LocalDateTime time = now == null ? LocalDateTime.now() : now;
        return manual ? time.format(MANUAL_BATCH) : scheduledBatch(time);
    }

    /**
     * 定时运行时次：取 <b>cron 命中秒</b>（{@code yyyyMMdd_HHmmss}），不是触发时刻。
     *
     * <p>命中秒固定，调度扫描抖动、重复扫描、多入口命中同一时刻都会得到同一个时次，
     * 靠进程内去重 + {@code uk_dev_flow_run(flow_id, run_batch)} 兜底为 1 次运行。
     */
    public static String scheduledBatch(LocalDateTime fireTime) {
        LocalDateTime time = fireTime == null ? LocalDateTime.now() : fireTime;
        return time.withNano(0).format(SECOND_BATCH);
    }

    /**
     * 解析调度 cron：必须是 6 段「秒 分 时 日 月 周」（兼容 Quartz 风格的 {@code ?}）。
     *
     * <p>与调度器同一口径：Spring 的 {@link CronExpression} 只接受 6 段，5 段会直接报错。
     */
    public static CronExpression parseScheduleCron(String cron) {
        String text = str(cron);
        if (text.split("\\s+").length != 6) {
            throw new RuntimeException("Cron 表达式需为 6 段「秒 分 时 日 月 周」，当前为「" + text + "」");
        }
        try {
            return CronExpression.parse(text.replace('?', '*'));
        } catch (RuntimeException e) {
            throw new RuntimeException("Cron 表达式不合法：" + text + "（" + e.getMessage() + "）");
        }
    }

    /**
     * 调度可行性校验：未来必须还有命中；连续两次命中的间隔不得小于允许的最小间隔。
     *
     * <p>最小间隔是「防误配写入数据库」的闸门（{@code dev.flow.schedule-min-interval-sec}）：
     * 秒级调度下 1 秒一次的流程一天会产生 8.6 万个时次，误配一次就够库难受很久。
     */
    public static void checkScheduleInterval(CronExpression expression, String cron, int minIntervalSec) {
        LocalDateTime base = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime first = expression.next(base);
        if (first == null) {
            throw new RuntimeException("Cron 表达式未来不会触发：" + cron + "，请检查日期/星期配置");
        }
        LocalDateTime second = expression.next(first);
        if (second == null) {
            // 极低频表达式（如闰日）算不出第二次命中：不因「算不出来」而拒绝
            return;
        }
        long gap = ChronoUnit.SECONDS.between(first, second);
        if (minIntervalSec > 0 && gap < minIntervalSec) {
            throw new RuntimeException("Cron 最小触发间隔为 " + gap + " 秒，小于允许的最小间隔 "
                    + minIntervalSec + " 秒（dev.flow.schedule-min-interval-sec）：" + cron);
        }
    }

    /** 业务日期 yyyyMMdd：取时次的日期部分（时次形如 20260916_0100 / 20260916_010000 / 20260916_010030） */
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
}
