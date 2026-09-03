package com.sunsheen.hearken.hkbdst.cleaning.registry;

import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

/**
 * 已注册规则的元信息（对应 DataX {@code TransformerInfo}）。 
 *
 * 相对 DataX 的简化：去掉了 {@code ComplexTransformer} 与 {@code ClassLoader} 字段 ——
 * 本平台不加载外部 jar 规则，全部规则内置且无状态。
 */
public class RuleInfo {

    private final Transformer rule;

    public RuleInfo(Transformer rule) {
        this.rule = rule;
    }

    public Transformer getRule() {
        return rule;
    }

    public String getRuleName() {
        return null == rule ? null : rule.getRuleName();
    }
}
