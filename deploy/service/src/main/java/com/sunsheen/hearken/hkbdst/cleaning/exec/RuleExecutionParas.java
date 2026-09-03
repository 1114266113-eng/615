package com.sunsheen.hearken.hkbdst.cleaning.exec;

/**
 * 单条规则的原始参数（对应 DataX {@code TransformerExecutionParas}）。 
 *
 * 相对 DataX 精简：去掉 {@code context}（有状态规则）、{@code code} 与
 * {@code extraPackage}（Groovy 规则）—— 本平台规则全部无状态且不含脚本。
 */
public class RuleExecutionParas {

    private Integer columnIndex;
    private String[] paras;

    public Integer getColumnIndex() {
        return columnIndex;
    }

    public void setColumnIndex(Integer columnIndex) {
        this.columnIndex = columnIndex;
    }

    public String[] getParas() {
        return paras;
    }

    public void setParas(String[] paras) {
        this.paras = paras;
    }
}
