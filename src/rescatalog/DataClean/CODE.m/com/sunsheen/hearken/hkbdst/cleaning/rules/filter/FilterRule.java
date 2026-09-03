package com.sunsheen.hearken.hkbdst.cleaning.rules.filter;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.ColumnCast;
import com.sunsheen.hearken.hkbdst.cleaning.model.DateColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.DoubleColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.LongColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;

/**
 * 【数据清洗 - 条件过滤】核心规则。 
 *
 * 移植自 DataX {@code FilterTransformer}（UDF 名 {@code dx_filter}），
 * 但针对 DataX 的两个原生缺陷做了语义重定义：
 *
 * <table border="1">
 *   <tr><th>缺陷</th><th>DataX 行为</th><th>本平台行为</th></tr>
 *   <tr>
 *     <td>数值列判空炸异常</td>
 *     <td>{@code =}/{@code !=}/{@code >}/{@code <} 对数值列执行 {@code Long.parseDouble(value)}，
 *         配 {@code value="null"} 时抛 {@code NumberFormatException} → 变脏数据</td>
 *     <td>NULL 一律不参与比较（除 {@code is_null}/{@code not_null}）；判空有专用运算符</td>
 *   </tr>
 *   <tr>
 *     <td>not like 误吞 NULL</td>
 *     <td>NULL 行被 {@code not like} 过滤掉（源码未做 NULL 判断）</td>
 *     <td>NULL 行不参与 {@code not_like} 比较，始终保留</td>
 *   </tr>
 *   <tr>
 *     <td>只能「命中即丢弃」</td>
 *     <td>条件成立 → 返回 null → 丢弃</td>
 *     <td>新增 {@code mode}：discard（命中丢弃）/ keep（命中保留）</td>
 *   </tr>
 * </table>
 *
 * 参数（共 4 个）：
 * <pre>
 *   paras[0] = columnIndex（由引擎自动前置）
 *   paras[1] = mode：discard | keep
 *   paras[2] = operator：is_null|not_null|eq|ne|gt|gte|lt|lte|like|not_like|regex|in|not_in
 *   paras[3] = value：比较值（in/not_in 用英文逗号分隔多个值）
 * </pre>
 *
 * 比较分派：DoubleColumn 比 double；LongColumn 比 BigDecimal（避免精度丢失）；
 * DateColumn 比毫秒时间戳；其余比 String 字典序。
 *
 * 数值/日期转型失败时抛异常，由流水线按该规则的 {@code on_error} 处理
 * （dirty / skip / fail），不再像 DataX 那样一律变成脏数据。
 */
public class FilterRule extends Transformer {

    public static final String NAME = "filter";

    /** discard = 命中丢弃；keep = 命中保留 */
    private static final String MODE_DISCARD = "discard";
    private static final String MODE_KEEP = "keep";

    /** 日期比较值的兜底解析格式 */
    private static final String[] DATE_PATTERNS = {
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd",
            "yyyy/MM/dd", "yyyyMMdd", "yyyy年MM月dd日"
    };

    public FilterRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String mode;
        String operator;
        String value;

        try {
            if (null == paras || paras.length != 4) {
                throw new RuntimeException("filter 参数个数必须为 4");
            }
            columnIndex = (Integer) paras[0];
            mode = String.valueOf(paras[1]).trim().toLowerCase();
            operator = String.valueOf(paras[2]).trim().toLowerCase();
            value = null == paras[3] ? "" : String.valueOf(paras[3]);
            if (!MODE_DISCARD.equals(mode) && !MODE_KEEP.equals(mode)) {
                throw new RuntimeException("filter mode 仅支持 discard/keep，当前为 " + mode);
            }
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        boolean hit;
        try {
            hit = matches(column, operator, value);
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }

        // 命中且丢弃 或 未命中且保留 → 过滤掉该行
        return hit == MODE_DISCARD.equals(mode) ? null : record;
    }

    /**
     * 判断列值是否命中条件。
     */
    private boolean matches(Column column, String operator, String value) {
        // 判空运算符只看 rawData，与列类型无关
        if ("is_null".equals(operator)) {
            return column.getRawData() == null;
        }
        if ("not_null".equals(operator)) {
            return column.getRawData() != null;
        }

        // ★ 修复 DataX 缺陷：NULL 不参与其余任何比较，该行保留
        if (column.getRawData() == null) {
            return false;
        }

        switch (operator) {
            case "eq":
                return compare(column, value) == 0;
            case "ne":
                return compare(column, value) != 0;
            case "gt":
                return compare(column, value) > 0;
            case "gte":
                return compare(column, value) >= 0;
            case "lt":
                return compare(column, value) < 0;
            case "lte":
                return compare(column, value) <= 0;
            case "like":
            case "regex":
                return regexHit(column, value);
            case "not_like":
                return !regexHit(column, value);
            case "in":
                return inList(column, value, true);
            case "not_in":
                return !inList(column, value, false);
            default:
                throw new IllegalArgumentException("filter 不支持的 operator：" + operator);
        }
    }

    /**
     * 三路比较：数值比数值、日期比时间戳、其余比字典序。
     */
    private int compare(Column column, String value) {
        if (column instanceof DoubleColumn) {
            return Double.compare(column.asDouble(), Double.parseDouble(value));
        }
        if (column instanceof LongColumn) {
            try {
                return column.asBigDecimal().compareTo(new BigDecimal(value));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        String.format("比较值[%s]不是合法数值，无法与数值列比较", value));
            }
        }
        if (column instanceof DateColumn) {
            return Long.compare(column.asLong(), parseDateToMillis(value));
        }
        String left = column.asString();
        if (null == left) {
            return null == value ? 0 : -1;
        }
        return left.compareTo(value);
    }

    /**
     * 正则命中判定（Java 全匹配语义）。NULL 视为未命中。
     */
    private boolean regexHit(Column column, String regex) {
        String text = column.asString();
        return null != text && text.matches(regex);
    }

    /**
     * 多值集合判定。in / not_in 共用：not_in 对 NULL 也视为「不在集合中」，
     * 因此取反后为空值行保留，符合「NULL 不参与比较」的整体约定。
     */
    private boolean inList(Column column, String value, boolean emptyAsFalse) {
        String text = column.asString();
        if (null == text) {
            return !emptyAsFalse;
        }
        String[] candidates = value.split(",");
        for (String candidate : candidates) {
            if (text.trim().equals(candidate.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 日期比较值 → 毫秒时间戳。先按纯数字时间戳处理，再按常见格式解析。
     */
    private long parseDateToMillis(String value) {
        String trimmed = value.trim();
        if (trimmed.matches("-?\\d+")) {
            return Long.parseLong(trimmed);
        }
        for (String pattern : DATE_PATTERNS) {
            Date parsed = ColumnCast.tryParse(trimmed, pattern);
            if (null != parsed) {
                return parsed.getTime();
            }
        }
        throw new IllegalArgumentException(
                String.format("比较值[%s]不是合法的日期或毫秒时间戳", value));
    }
}
