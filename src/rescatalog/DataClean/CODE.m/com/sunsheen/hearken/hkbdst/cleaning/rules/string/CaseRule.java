package com.sunsheen.hearken.hkbdst.cleaning.rules.string;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;

/**
 * 【数据清洗 - 字符串清洗】大小写归一（{@code case}）。 
 *
 * 移植自 DataX 抽取版的 {@code dx_case}（DataX 原生未提供，属补充规则）。
 *
 * 参数（共 2 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = upper | lower | capitalize
 * </pre>
 *
 * 字段为 NULL 时原样返回；空串不做 capitalize 处理，避免越界。
 */
public class CaseRule extends Transformer {

    public static final String NAME = "case";

    private static final String UPPER = "upper";
    private static final String LOWER = "lower";
    private static final String CAPITALIZE = "capitalize";

    public CaseRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String mode;

        try {
            if (null == paras || paras.length != 2) {
                throw new RuntimeException("case 参数个数必须为 2");
            }
            columnIndex = (Integer) paras[0];
            mode = null == paras[1] ? "" : String.valueOf(paras[1]).trim().toLowerCase();
            if (!UPPER.equals(mode) && !LOWER.equals(mode) && !CAPITALIZE.equals(mode)) {
                throw new RuntimeException("case 的 mode 必须是 upper/lower/capitalize，当前为 " + mode);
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
            if (UPPER.equals(mode)) {
                newValue = ori.toUpperCase();
            } else if (LOWER.equals(mode)) {
                newValue = ori.toLowerCase();
            } else {
                newValue = capitalize(ori);
            }
            record.setColumn(columnIndex, new StringColumn(newValue));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }

    /**
     * 首字母大写、其余小写。空串原样返回。
     */
    private static String capitalize(String str) {
        if (str.isEmpty()) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1).toLowerCase();
    }
}
