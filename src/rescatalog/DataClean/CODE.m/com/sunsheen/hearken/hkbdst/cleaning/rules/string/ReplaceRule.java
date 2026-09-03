package com.sunsheen.hearken.hkbdst.cleaning.rules.string;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;

/**
 * 【数据清洗 - 字符串清洗】按位置替换（常用于脱敏）。逐行移植自 DataX 
 * {@code com.alibaba.datax.core.transport.transformer.ReplaceTransformer}（UDF 名 {@code dx_replace}）。
 *
 * 参数（共 4 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = 起始下标（含）；&gt; 字符串长度时抛异常 → 脏数据
 *   paras[2] = 被替换的长度；超出尾部则截到末尾后拼接
 *   paras[3] = 替换串
 * </pre>
 *
 * 字段为 NULL 时原样返回。注意这是按位置替换，不是正则替换；
 * 需要正则请用 {@link RegexReplaceRule}。
 *
 * <pre>{@code replace(start=2, length=4, text="****")  "dataxTest" => "da****est" }</pre>
 */
public class ReplaceRule extends Transformer {

    public static final String NAME = "replace";

    public ReplaceRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        int startIndex;
        int length;
        String replaceString;

        try {
            if (null == paras || paras.length != 4) {
                throw new RuntimeException("replace 参数个数必须为 4");
            }
            columnIndex = (Integer) paras[0];
            startIndex = Integer.parseInt(String.valueOf(paras[1]));
            length = Integer.parseInt(String.valueOf(paras[2]));
            replaceString = null == paras[3] ? "" : String.valueOf(paras[3]);
            if (startIndex < 0 || length < 0) {
                throw new RuntimeException("replace 的 start/length 不能为负数");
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
                throw new RuntimeException(String.format("replace 起始下标(%s)越界(字符串长度%s)",
                        startIndex, oriValue.length()));
            }
            String newValue;
            if (startIndex + length >= oriValue.length()) {
                newValue = oriValue.substring(0, startIndex) + replaceString;
            } else {
                newValue = oriValue.substring(0, startIndex) + replaceString
                        + oriValue.substring(startIndex + length, oriValue.length());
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
