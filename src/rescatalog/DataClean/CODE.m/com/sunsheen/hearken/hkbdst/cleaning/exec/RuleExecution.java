package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.registry.RuleInfo;
import com.sunsheen.hearken.hkbdst.cleaning.spi.Transformer;

/**
 * 一条规则的执行实例（对应 DataX {@code TransformerExecution}）。 
 *
 * 关键行为：{@link #genFinalParas()} 会把 {@code columnIndex} 前置到参数数组第 0 位，
 * 规则配置里的参数顺延。因此规则实现收到的 paras[0] 永远是 columnIndex。
 *
 * 相对 DataX 的改造：去掉了 ClassLoader 与 context（无状态、无外部 jar 规则）。
 */
public class RuleExecution {

    private final RuleInfo ruleInfo;
    private final RuleExecutionParas paras;
    private final OnError onError;

    private Object[] finalParas;

    public RuleExecution(RuleInfo ruleInfo, RuleExecutionParas paras, OnError onError) {
        this.ruleInfo = ruleInfo;
        this.paras = paras;
        this.onError = null == onError ? OnError.DIRTY : onError;
    }

    /**
     * 拼装最终参数：把 columnIndex 前置到 paras[0]。
     */
    public void genFinalParas() {
        String[] raw = paras.getParas();
        if (null == raw) {
            this.finalParas = new Object[]{paras.getColumnIndex()};
            return;
        }
        this.finalParas = new Object[raw.length + 1];
        System.arraycopy(raw, 0, this.finalParas, 1, raw.length);
        this.finalParas[0] = paras.getColumnIndex();
    }

    public Object[] getFinalParas() {
        return this.finalParas;
    }

    public Integer getColumnIndex() {
        return this.paras.getColumnIndex();
    }

    public String getRuleName() {
        return this.ruleInfo.getRuleName();
    }

    public Transformer getRule() {
        return this.ruleInfo.getRule();
    }

    public OnError getOnError() {
        return this.onError;
    }
}
