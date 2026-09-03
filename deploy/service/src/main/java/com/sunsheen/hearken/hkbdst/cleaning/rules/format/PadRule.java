package com.sunsheen.hearken.hkbdst.cleaning.rules.format;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;

/**
 * 【数据清洗 - 格式标准化】补齐 / 截断。逐行移植自 DataX 
 * {@code com.alibaba.datax.core.transport.transformer.PadTransformer}（UDF 名 {@code dx_pad}）。
 *
 * 参数（共 4 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = "l"（左补齐）或 "r"（右补齐），大小写不敏感
 *   paras[2] = 目标长度
 *   paras[3] = pad 字符（可多字符，循环填充）
 * </pre>
 *
 * 行为（与 DataX 完全一致）：
 * <ul>
 *   <li>原值长度 ≥ 目标长度 → {@code substring(0, length)}，一律从右侧截断；</li>
 *   <li>原值长度 &lt; 目标长度 → 按 l / r 补齐；</li>
 *   <li>原值为 NULL → 当作空字符串处理，结果全是 pad 字符。</li>
 * </ul>
 *
 * <pre>{@code pad(side="l", length=4, char="A")  "xyz" => "Axyz";  "xyzzzzz" => "xyzz" }</pre>
 */
public class PadRule extends Transformer {

    public static final String NAME = "pad";

    public PadRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String padType;
        int length;
        String padString;

        try {
            if (null == paras || paras.length != 4) {
                throw new RuntimeException("pad 参数个数必须为 4");
            }
            columnIndex = (Integer) paras[0];
            padType = String.valueOf(paras[1]);
            length = Integer.parseInt(String.valueOf(paras[2]));
            padString = String.valueOf(paras[3]);
            if (length < 0) {
                throw new RuntimeException("pad length 不能为负数");
            }
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    "paras:" + Arrays.toString(paras) + " => " + e.getMessage());
        }

        Column column = record.getColumn(columnIndex);
        try {
            String oriValue = column.asString();
            // 如果字段为空，作为空字符串处理（与 DataX 一致）
            if (null == oriValue) {
                oriValue = "";
            }
            if (!"r".equalsIgnoreCase(padType) && !"l".equalsIgnoreCase(padType)) {
                throw new RuntimeException("pad 的 side 参数仅支持 l 或 r，当前为 " + padType);
            }
            String newValue;
            if (length <= oriValue.length()) {
                newValue = oriValue.substring(0, length);
            } else {
                newValue = doPad(padType, oriValue, length, padString);
            }
            record.setColumn(columnIndex, new StringColumn(newValue));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }

    private String doPad(String padType, String oriValue, int length, String padString) {
        if (null == padString || padString.isEmpty()) {
            return oriValue;
        }
        StringBuilder finalPad = new StringBuilder();
        int needLength = length - oriValue.length();
        while (needLength > 0) {
            if (needLength >= padString.length()) {
                finalPad.append(padString);
                needLength -= padString.length();
            } else {
                finalPad.append(padString, 0, needLength);
                needLength = 0;
            }
        }
        if ("l".equalsIgnoreCase(padType)) {
            return finalPad.append(oriValue).toString();
        }
        return new StringBuilder(oriValue).append(finalPad).toString();
    }
}
