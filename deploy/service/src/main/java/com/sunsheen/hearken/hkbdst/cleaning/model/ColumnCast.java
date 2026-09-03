package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 类型转换 / 格式化层。移植自 DataX {@code com.alibaba.datax.common.element.ColumnCast}。 
 *
 * 职责：String ↔ Date、Date → String、String ↔ Bytes 的默认格式与字符集。
 * 这是「格式标准化」的全局落点（不属于任何单条规则）。
 *
 * 相对 DataX 的改造：日期处理由 commons-lang3 的 {@code FastDateFormat}
 * 改为 JDK8 {@code java.time.format.DateTimeFormatter} —— 不可变、线程安全，
 * 且免去对 commons-lang3 的依赖。
 */
public final class ColumnCast {

    private static String datetimeFormat = "yyyy-MM-dd HH:mm:ss";
    private static String dateFormat = "yyyy-MM-dd";
    private static String timeFormat = "HH:mm:ss";
    private static List<String> extraFormats = Collections.emptyList();
    private static String timeZone = "GMT+8";
    private static String encoding = "UTF-8";

    private static ZoneId zoneId = ZoneId.of("GMT+8");
    private static DateTimeFormatter dateFormatter;
    private static DateTimeFormatter timeFormatter;
    private static DateTimeFormatter datetimeFormatter;

    static {
        bind(ColumnFormatConfig.defaults());
    }

    private ColumnCast() {
    }

    /**
     * 绑定全局格式配置（线程安全，建议在清洗任务启动前调用一次）。
     */
    public static synchronized void bind(final ColumnFormatConfig config) {
        final ColumnFormatConfig cfg = null == config ? ColumnFormatConfig.defaults() : config;
        datetimeFormat = cfg.getDatetimeFormat();
        dateFormat = cfg.getDateFormat();
        timeFormat = cfg.getTimeFormat();
        extraFormats = null == cfg.getExtraFormats()
                ? Collections.<String>emptyList() : new ArrayList<String>(cfg.getExtraFormats());
        timeZone = cfg.getTimeZone();
        encoding = cfg.getEncoding();

        zoneId = toZoneId(timeZone);
        dateFormatter = DateTimeFormatter.ofPattern(dateFormat);
        timeFormatter = DateTimeFormatter.ofPattern(timeFormat);
        datetimeFormatter = DateTimeFormatter.ofPattern(datetimeFormat);
    }

    /**
     * 时区解析容错：非法时区回退 GMT+8，避免一条配置错误让整个任务启动失败。
     */
    private static ZoneId toZoneId(String zone) {
        if (null == zone || zone.trim().isEmpty()) {
            return ZoneId.of("GMT+8");
        }
        try {
            return ZoneId.of(zone.trim());
        } catch (Exception e) {
            return ZoneId.of("GMT+8");
        }
    }

    public static ZoneId getZoneId() {
        return zoneId;
    }

    public static String getDatetimeFormat() {
        return datetimeFormat;
    }

    public static String getDateFormat() {
        return dateFormat;
    }

    public static String getTimeFormat() {
        return timeFormat;
    }

    public static List<String> getExtraFormats() {
        return extraFormats;
    }

    public static String getEncoding() {
        return encoding;
    }

    private static Charset charset() {
        try {
            return Charset.forName(encoding);
        } catch (Exception e) {
            return StandardCharsets.UTF_8;
        }
    }

    // ---------------- String → Date ----------------

    public static Date string2Date(final StringColumn column) {
        return string2Date(column, datetimeFormat);
    }

    /**
     * 按指定格式解析，失败时依次尝试 {@code extraFormats}。
     * 同时兼容「只有日期」与「日期+时间」两种形态。
     */
    public static Date string2Date(final StringColumn column, final String pattern) {
        final String value = column.asString();
        if (null == value) {
            return null;
        }
        List<String> candidates = new ArrayList<String>(extraFormats.size() + 1);
        candidates.add(pattern);
        candidates.addAll(extraFormats);

        for (String fmt : candidates) {
            if (null == fmt || fmt.trim().isEmpty()) {
                continue;
            }
            Date parsed = tryParse(value, fmt.trim());
            if (null != parsed) {
                return parsed;
            }
        }
        throw new IllegalArgumentException(String.format("String[\"%s\"]不能转为Date .", value));
    }

    public static Date tryParse(final String value, final String pattern) {
        return tryParse(value, pattern, zoneId);
    }

    /**
     * 按指定格式解析字符串，依次尝试「日期+时间」→「仅日期」→「仅年月」。
     *
     * @param zone 解析所用时区；字符串本身不含时区信息，需要显式指定才能定位到时间轴上的点
     * @return 解析成功返回 Date；失败返回 null（不抛异常，便于调用方逐个格式回退）
     *
     *         注意：三次尝试都必须捕获 {@code RuntimeException} 而不是
     *         {@code DateTimeParseException} —— 当格式缺少时间字段时，
     *         {@code LocalDateTime.parse} 抛的是 {@code DateTimeException}
     *         （{@code DateTimeParseException} 的父类之外），只捕获后者会导致解析失败被漏掉。
     */
    public static Date tryParse(final String value, final String pattern, final ZoneId zone) {
        if (null == value || null == pattern || pattern.isEmpty()) {
            return null;
        }
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(pattern);
        } catch (IllegalArgumentException e) {
            return null;
        }
        ZoneId target = null == zone ? zoneId : zone;
        try {
            LocalDateTime ldt = LocalDateTime.parse(value, formatter);
            return Date.from(ldt.atZone(target).toInstant());
        } catch (RuntimeException ignore) {
            // 格式不含时间字段，落到「仅日期」再试
        }
        try {
            LocalDate ld = LocalDate.parse(value, formatter);
            return Date.from(ld.atStartOfDay(target).toInstant());
        } catch (RuntimeException ignore) {
            // 格式不含日期字段，落到「仅年月」再试
        }
        // 仅年月（如 "2024-11" / "yyyy-MM"）：LocalDate 要求必须有「日」，
        // 月份精度的日期必须走 YearMonth，否则统一成 yyyy-MM 这类目标格式时会解析失败变脏数据。
        try {
            YearMonth ym = YearMonth.parse(value, formatter);
            return Date.from(ym.atDay(1).atStartOfDay(target).toInstant());
        } catch (RuntimeException ignore) {
            return null;
        }
    }

    // ---------------- String → Bytes ----------------

    public static byte[] string2Bytes(final StringColumn column) {
        if (null == column.asString()) {
            return null;
        }
        return column.asString().getBytes(charset());
    }

    // ---------------- Date → String ----------------

    public static String date2String(final DateColumn column) {
        if (null == column.asDate()) {
            return null;
        }
        final Instant instant = Instant.ofEpochMilli(column.asLong());
        switch (column.getSubType()) {
            case DATE:
                return dateFormatter.format(instant.atZone(zoneId));
            case TIME:
                return timeFormatter.format(instant.atZone(zoneId));
            case DATETIME:
            default:
                return datetimeFormatter.format(instant.atZone(zoneId));
        }
    }

    // ---------------- Bytes → String ----------------

    public static String bytes2String(final BytesColumn column) {
        if (null == column.asBytes()) {
            return null;
        }
        return new String(column.asBytes(), charset());
    }
}
