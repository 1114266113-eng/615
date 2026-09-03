package com.sunsheen.hearken.hkbdst.cleaning.rules.format;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.ColumnCast;
import com.sunsheen.hearken.hkbdst.cleaning.model.DateColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Date;

/**
 * 【数据清洗 - 格式标准化】日期时间格式归一（{@code datetime_format}）。
 *
 * 移植自 DataX 抽取版的 {@code dx_datetime_format}。DataX 原生只能靠顶层
 * {@code common.column.*} 做全局日期格式绑定，无法针对单列指定源格式 / 目标格式，
 * 该规则补齐了单列日期归一能力。
 *
 * 参数（共 3 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = 目标格式，如 "yyyy-MM-dd HH:mm:ss"（必填）
 *   paras[2] = 源格式（可选），多个用 '|' 分隔，如 "yyyy/MM/dd|yyyyMMdd|yyyy-MM-dd"
 *              为空时使用默认格式集 {@link #DEFAULT_SOURCE_PATTERNS}
 * </pre>
 *
 * 字段为 NULL 时原样返回。输出固定为 {@link StringColumn}。
 *
 * 相对 DataX 抽取版的改造：日期处理改用 JDK8 {@code java.time}，
 * 不再依赖 commons-lang3 的 {@code FastDateFormat}；未配置源格式时使用内置常用格式集兜底，
 * 而不再依赖可能与其他任务互相干扰的全局配置。
 */
public class DateTimeFormatRule extends Transformer {

    public static final String NAME = "datetime_format";

    /**
     * 未显式配置 sources 时的兜底解析格式（覆盖国内业务常见的日期写法）。
     */
    private static final String[] DEFAULT_SOURCE_PATTERNS = {
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd",
            "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd", "yyyyMMdd", "yyyyMMddHHmmss",
            "yyyy年MM月dd日"
    };

    public DateTimeFormatRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String targetFormat;
        String[] sourceFormats;
        ZoneId zone;

        try {
            // 注意：paras[0] 是引擎前置的 columnIndex，其后才是 options 抽取出的参数
            if (null == paras || paras.length != 4) {
                throw new RuntimeException("datetime_format 参数个数必须为 4（含引擎前置的 columnIndex）");
            }
            columnIndex = (Integer) paras[0];
            targetFormat = null == paras[1] ? null : String.valueOf(paras[1]).trim();
            if (null == targetFormat || targetFormat.isEmpty()) {
                throw new RuntimeException("datetime_format 的 target（目标格式）不能为空");
            }
            // 顺便校验目标格式合法性
            DateTimeFormatter.ofPattern(targetFormat);
            String rawSources = null == paras[2] ? null : String.valueOf(paras[2]).trim();
            sourceFormats = (null == rawSources || rawSources.isEmpty())
                    ? DEFAULT_SOURCE_PATTERNS : rawSources.split("\\|");
            // 时区（可选），为空时使用全局时区
            String rawZone = null == paras[3] ? null : String.valueOf(paras[3]).trim();
            zone = (null == rawZone || rawZone.isEmpty())
                    ? ColumnCast.getZoneId() : toZoneId(rawZone);
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        try {
            if (column.getRawData() == null) {
                return record;
            }
            Date date = toDate(column, sourceFormats, zone);
            if (null == date) {
                // 所有源格式都解析失败 → 抛异常，按 on_error 策略处理
                throw new IllegalArgumentException(
                        "字段值无法按任何源格式解析为日期：" + column.asString());
            }
            String formatted = DateTimeFormatter.ofPattern(targetFormat)
                    .format(Instant.ofEpochMilli(date.getTime()).atZone(zone));
            record.setColumn(columnIndex, new StringColumn(formatted));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }

    /**
     * 时区解析容错：非法时区回退全局时区，避免因一条配置错误让整行变成脏数据。
     */
    private static ZoneId toZoneId(String zone) {
        try {
            return ZoneId.of(zone);
        } catch (Exception e) {
            return ColumnCast.getZoneId();
        }
    }

    /**
     * 列值 → Date。
     *
     * DateColumn 本身已是时间轴上的确定时刻，直接取时间戳；
     * 字符串列则按源格式在规则指定时区下解析 —— 解析与格式化使用同一时区，
     * 保证仅做「格式归一」时墙上时间不漂移。
     */
    private Date toDate(Column column, String[] sourceFormats, ZoneId zone) {
        if (column instanceof DateColumn) {
            return column.asDate();
        }
        String value = column.asString();
        if (null == value) {
            return null;
        }
        for (String pattern : sourceFormats) {
            String fmt = null == pattern ? null : pattern.trim();
            if (null == fmt || fmt.isEmpty()) {
                continue;
            }
            Date parsed = ColumnCast.tryParse(value, fmt, zone);
            if (null != parsed) {
                return parsed;
            }
        }
        return null;
    }
}
