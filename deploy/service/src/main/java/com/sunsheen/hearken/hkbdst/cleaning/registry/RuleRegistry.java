package com.sunsheen.hearken.hkbdst.cleaning.registry;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleType;
import com.sunsheen.hearken.hkbdst.cleaning.rules.filter.FilterRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.format.DateTimeFormatRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.format.NumberFormatRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.format.PadRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.string.CaseRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.string.RegexReplaceRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.string.ReplaceRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.string.SubstrRule;
import com.sunsheen.hearken.hkbdst.cleaning.rules.string.TrimRule;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 规则注册中心。移植自 DataX {@code TransformerRegistry}。
 *
 * 内置规则清单（9 条，覆盖三个维度）：
 * <table border="1">
 *   <tr><th>维度</th><th>规则名</th></tr>
 *   <tr><td>条件过滤</td><td>filter</td></tr>
 *   <tr><td>格式标准化</td><td>pad / datetime_format / number_format</td></tr>
 *   <tr><td>字符串清洗</td><td>trim / case / substr / replace / regex_replace</td></tr>
 * </table>
 *
 * 相对 DataX 的改造：
 * <ul>
 *   <li>注册中心改为 {@link ConcurrentHashMap}（DataX 用 HashMap 靠 synchronized 保护）；</li>
 *   <li>去掉 {@code dx_} 前缀约束与 {@code nativeRule} 内外部分类（本平台无外部 jar 规则）；</li>
 *   <li>去掉 {@code registerComplex} 与 {@code ComplexTransformerProxy}（裁掉了有状态规则）；</li>
 *   <li>去掉 {@code dx_groovy}、{@code dx_digest}、{@code dx_exact_dedup}、{@code dx_fuzzy_dedup}。</li>
 * </ul>
 */
public final class RuleRegistry {

    private static final Map<String, RuleInfo> REGISTERED = new ConcurrentHashMap<String, RuleInfo>();

    static {
        // 条件过滤
        register(new FilterRule());
        // 格式标准化
        register(new PadRule());
        register(new DateTimeFormatRule());
        register(new NumberFormatRule());
        // 字符串清洗
        register(new SubstrRule());
        register(new ReplaceRule());
        register(new RegexReplaceRule());
        register(new TrimRule());
        register(new CaseRule());
    }

    private RuleRegistry() {
    }

    /**
     * 注册规则实现。规则名取自 {@link Transformer#getRuleName()}，须与 {@link RuleType} 的 code 一致。
     */
    public static synchronized void register(Transformer rule) {
        String name = null == rule ? null : rule.getRuleName();
        if (null == name || name.trim().isEmpty()) {
            throw CleaningException.as(RuleErrorCode.RULE_NAME_ERROR, "规则名不能为空");
        }
        String code = name.trim();
        if (null == RuleType.of(code)) {
            throw CleaningException.as(RuleErrorCode.RULE_NAME_ERROR,
                    "规则名[" + name + "]不是受支持的类型");
        }
        if (REGISTERED.containsKey(code)) {
            throw CleaningException.as(RuleErrorCode.RULE_DUPLICATE_ERROR, "name=" + name);
        }
        REGISTERED.put(code, new RuleInfo(rule));
    }

    public static RuleInfo get(String ruleName) {
        return null == ruleName ? null : REGISTERED.get(ruleName);
    }

    public static List<String> allRules() {
        return Collections.unmodifiableList(new ArrayList<String>(REGISTERED.keySet()));
    }

    /**
     * 按维度分组打印规则清单，便于接入方自检。
     */
    public static String dump() {
        StringBuilder sb = new StringBuilder();
        for (RuleType.Category category : RuleType.Category.values()) {
            sb.append(category.getLabel()).append(" : ");
            boolean first = true;
            for (RuleType type : RuleType.values()) {
                if (type.getCategory() != category) {
                    continue;
                }
                if (!first) {
                    sb.append(", ");
                }
                sb.append(type.getCode());
                first = false;
            }
            sb.append('\n');
        }
        sb.append("已注册总数 : ").append(REGISTERED.size()).append('\n');
        return sb.toString();
    }
}
