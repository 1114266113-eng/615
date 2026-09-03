package com.sunsheen.hearken.hkbdst.cleaning.rules.format;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Arrays;

/**
 * 【数据清洗 - 格式标准化】数值格式归一（{@code number_format}）。 
 *
 * 移植自 DataX 抽取版的 {@code dx_number_format}（DataX 原生未提供，属补充规则）。
 * 用于统一小数位、舍入模式、千分位与空值占位。
 *
 * 参数（共 3 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = DecimalFormat 模式，如 "#.00"、"0.0000"、"#,##0.00"（必填）
 *   paras[2] = 舍入模式：UP/DOWN/CEILING/FLOOR/HALF_UP/HALF_DOWN/HALF_EVEN，默认 HALF_UP
 *   paras[3] = 空值占位串（可选），为空时 NULL 原样返回
 * </pre>
 *
 * 输出固定为 {@link StringColumn}。
 */
public class NumberFormatRule extends Transformer {

    public static final String NAME = "number_format";

    public NumberFormatRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String pattern;
        RoundingMode roundingMode = RoundingMode.HALF_UP;
        String nullAs = null;

        try {
            if (null == paras || paras.length != 4) {
                throw new RuntimeException("number_format 参数个数必须为 4");
            }
            columnIndex = (Integer) paras[0];
            pattern = null == paras[1] ? null : String.valueOf(paras[1]).trim();
            if (null == pattern || pattern.isEmpty()) {
                throw new RuntimeException("number_format 的 pattern 不能为空");
            }
            if (null != paras[2] && !String.valueOf(paras[2]).trim().isEmpty()) {
                roundingMode = RoundingMode.valueOf(String.valueOf(paras[2]).trim().toUpperCase());
            }
            if (null != paras[3]) {
                nullAs = String.valueOf(paras[3]);
            }
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        try {
            if (column.getRawData() == null) {
                if (null != nullAs) {
                    record.setColumn(columnIndex, new StringColumn(nullAs));
                }
                return record;
            }
            BigDecimal decimal = column.asBigDecimal();
            if (null == decimal) {
                return record;
            }
            DecimalFormat df = new DecimalFormat(pattern);
            df.setRoundingMode(roundingMode);
            record.setColumn(columnIndex, new StringColumn(df.format(decimal)));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }
}
