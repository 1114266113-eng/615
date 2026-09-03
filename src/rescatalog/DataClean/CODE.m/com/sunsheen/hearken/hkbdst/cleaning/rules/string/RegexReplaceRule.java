package com.sunsheen.hearken.hkbdst.cleaning.rules.string;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 【数据清洗 - 字符串清洗】正则替换（{@code regex_replace}）。 
 *
 * 移植自 DataX 抽取版的 {@code dx_regex_replace}（DataX 原生未提供，属补充规则）。
 * DataX 的 {@code dx_replace} 只能按位置替换，无法做模式匹配清洗。
 *
 * 参数（共 3 个）：
 * <pre>
 *   paras[0] = columnIndex
 *   paras[1] = 正则表达式（Java 语法）
 *   paras[2] = 替换串（支持 $1 分组引用）
 * </pre>
 *
 * 示例：{@code regex="[^0-9A-Za-z\u4e00-\u9fa5]"，replacement=""} 去除所有非中英文数字字符。
 *
 * 字段为 NULL 时原样返回。
 */
public class RegexReplaceRule extends Transformer {

    public static final String NAME = "regex_replace";

    public RegexReplaceRule() {
        setRuleName(NAME);
    }

    @Override
    public Record evaluate(Record record, Object... paras) {
        int columnIndex;
        String regex;
        String replacement;

        try {
            if (null == paras || paras.length != 3) {
                throw new RuntimeException("regex_replace 参数个数必须为 3");
            }
            columnIndex = (Integer) paras[0];
            regex = null == paras[1] ? null : String.valueOf(paras[1]);
            replacement = null == paras[2] ? "" : String.valueOf(paras[2]);
            if (null == regex || regex.isEmpty()) {
                throw new RuntimeException("regex_replace 的 regex 不能为空");
            }
            // 预编译，顺便校验正则合法性
            Pattern.compile(regex);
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
            record.setColumn(columnIndex, new StringColumn(ori.replaceAll(regex, replacement)));
        } catch (CleaningException e) {
            throw e;
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, e.getMessage(), e);
        }
        return record;
    }
}
