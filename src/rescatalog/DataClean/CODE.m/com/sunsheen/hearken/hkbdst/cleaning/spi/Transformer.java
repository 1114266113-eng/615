package com.sunsheen.hearken.hkbdst.cleaning.spi;

import com.sunsheen.hearken.hkbdst.cleaning.model.Record;

/**
 * 清洗规则契约（无状态 UDF）。移植自 DataX {@code com.alibaba.datax.transformer.Transformer}。 
 *
 * 返回值约定：
 * <ul>
 *   <li>返回 {@code null} → 该行被过滤（业务预期内丢弃，不计脏数据）；</li>
 *   <li>抛异常 → 该行成为脏数据（按该规则的 onError 策略处理）；</li>
 *   <li>返回 record → 通过并继续后续规则。</li>
 * </ul>
 *
 * 本平台裁掉了 DataX 的 {@code ComplexTransformer}（有状态规则）及其代理与上下文，
 * 因为去重类规则不在本期范围内，全部规则均为无状态，可直接实现本类。
 */
public abstract class Transformer {

    private String ruleName;

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    /**
     * @param record 行记录，规则处理后需更新相应列（或返回新 record）
     * @param paras  规则参数。注意：{@code paras[0]} 固定是 columnIndex，
     *               规则 JSON 里配置的 {@code options} 从 {@code paras[1]} 开始
     * @return 处理后的 record；返回 null 表示过滤该行
     */
    public abstract Record evaluate(Record record, Object... paras);
}
