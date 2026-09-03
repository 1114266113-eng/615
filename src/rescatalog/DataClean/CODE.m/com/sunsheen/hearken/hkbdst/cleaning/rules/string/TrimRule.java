package com.sunsheen.hearken.hkbdst.cleaning.rules.string;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;

/**
 * 【数据清洗 - 字符串清洗】空白裁剪（{@code trim}）。 
 *
 * 移植自 DataX 抽取版的 {@code dx_trim}（DataX 原生未提供，属补充规则）。
 * DataX 官方文档要求用 {@code dx_groovy} 手写 trim，这里把最常见的用法固化下来。
 *
 * 参数（共 3 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = 模式：both（默认）/ left / right / all
 *              all = 去除字符串内部的所有空白字符（含换行、制表）
 *   paras[2] = 需要裁剪的字符集（可选），为空时裁剪空白
 * </pre>
 *
 * 字段为 NULL 时原样返回。
 */
public class TrimRule extends Transformer {

    public static final String NAME = "trim";

    private static final String MODE_BOTH = "both";
    private static final String MODE_LEFT = "left";
    private static final String MODE_RIGHT = "right";
    private static final String MODE_ALL = "all";

    public TrimRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String mode = MODE_BOTH;
        String stripChars = null;

        try {
            if (null == paras || paras.length != 3) {
                throw new RuntimeException("trim 参数个数必须为 3");
            }
            columnIndex = (Integer) paras[0];
            if (null != paras[1] && !String.valueOf(paras[1]).trim().isEmpty()) {
                mode = String.valueOf(paras[1]).trim().toLowerCase();
            }
            if (null != paras[2] && !String.valueOf(paras[2]).isEmpty()) {
                stripChars = String.valueOf(paras[2]);
            }
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        try {
            String ori = column.asString();
            if (null == ori) {
                return record;
            }
            String newValue;
            if (MODE_ALL.equals(mode)) {
                newValue = ori.replaceAll("\\s+", "");
            } else if (MODE_LEFT.equals(mode)) {
                newValue = stripStart(ori, stripChars);
            } else if (MODE_RIGHT.equals(mode)) {
                newValue = stripEnd(ori, stripChars);
            } else if (MODE_BOTH.equals(mode)) {
                newValue = strip(ori, stripChars);
            } else {
                throw new RuntimeException("trim 不支持的 mode：" + mode);
            }
            record.setColumn(columnIndex, new StringColumn(newValue));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }

    // ---------------- 裁剪实现（替代 commons-lang3 的 StringUtils.stripXxx） ----------------

    private static String stripStart(String str, String stripChars) {
        int length = str.length();
        int start = 0;
        if (null == stripChars) {
            while (start != length && Character.isWhitespace(str.charAt(start))) {
                start++;
            }
        } else if (stripChars.isEmpty()) {
            return str;
        } else {
            while (start != length && stripChars.indexOf(str.charAt(start)) >= 0) {
                start++;
            }
        }
        return str.substring(start);
    }

    private static String stripEnd(String str, String stripChars) {
        int end = str.length();
        if (null == stripChars) {
            while (end != 0 && Character.isWhitespace(str.charAt(end - 1))) {
                end--;
            }
        } else if (stripChars.isEmpty()) {
            return str;
        } else {
            while (end != 0 && stripChars.indexOf(str.charAt(end - 1)) >= 0) {
                end--;
            }
        }
        return str.substring(0, end);
    }

    private static String strip(String str, String stripChars) {
        return stripEnd(stripStart(str, stripChars), stripChars);
    }
}
