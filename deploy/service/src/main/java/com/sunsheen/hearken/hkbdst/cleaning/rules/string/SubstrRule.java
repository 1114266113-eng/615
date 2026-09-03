package com.sunsheen.hearken.hkbdst.cleaning.rules.string;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;

/**
 * 【数据清洗 - 字符串清洗】截取。逐行移植自 DataX 
 * {@code com.alibaba.datax.core.transport.transformer.SubstrTransformer}（UDF 名 {@code dx_substr}）。
 *
 * 参数（共 3 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = 起始下标（含）；&gt; 字符串长度时抛异常 → 脏数据
 *   paras[2] = 目标长度；超出尾部则截到末尾
 * </pre>
 *
 * 字段为 NULL 时原样返回。结果以 {@link StringColumn} 写回原列。
 *
 * <pre>{@code substr(start=2, length=5)   "dataxTest" => "taxTe" }</pre>
 */
public class SubstrRule extends Transformer {

    public static final String NAME = "substr";

    public SubstrRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        int startIndex;
        int length;

        try {
            if (null == paras || paras.length != 3) {
                throw new RuntimeException("substr 参数个数必须为 3");
            }
            columnIndex = (Integer) paras[0];
            startIndex = Integer.parseInt(String.valueOf(paras[1]));
            length = Integer.parseInt(String.valueOf(paras[2]));
            if (startIndex < 0 || length < 0) {
                throw new RuntimeException("substr 的 start/length 不能为负数");
            }
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        try {
            String oriValue = column.asString();
            // 字段为空则跳过
            if (null == oriValue) {
                return record;
            }
            if (startIndex > oriValue.length()) {
                throw new RuntimeException(String.format("substr 起始下标(%s)越界(字符串长度%s)",
                        startIndex, oriValue.length()));
            }
            String newValue;
            if (startIndex + length >= oriValue.length()) {
                newValue = oriValue.substring(startIndex, oriValue.length());
            } else {
                newValue = oriValue.substring(startIndex, startIndex + length);
            }
            record.setColumn(columnIndex, new StringColumn(newValue));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }
}
