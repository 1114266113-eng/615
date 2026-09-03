package com.sunsheen.hearken.hkbdst.cleaning;

/**
 * 清洗规则错误码。移植自 DataX {@code TransformerErrorCode}， 
 * 去掉了与 Groovy 相关的 07。
 *
 * <pre>
 * 01 规则名非法（空 / 未注册的内置名）
 * 02 规则名重复（注册中心重复注册）
 * 03 规则名找不到（JSON 里配了未注册的 type）
 * 04 规则配置错误（rules 为空、JSON 结构不对等）
 * 05 规则参数非法（column 缺失、列名不在 schema 中、参数取值不合法等）
 * 06 规则运行异常（记为脏数据）
 * </pre>
 */
public enum RuleErrorCode {

    RULE_NAME_ERROR("RuleErrorCode-01", "Rule name illegal"),
    RULE_DUPLICATE_ERROR("RuleErrorCode-02", "Rule name has existed"),
    RULE_NOTFOUND_ERROR("RuleErrorCode-03", "Rule name not found"),
    RULE_CONFIGURATION_ERROR("RuleErrorCode-04", "Rule configuration error"),
    RULE_ILLEGAL_PARAMETER("RuleErrorCode-05", "Rule parameter illegal"),
    RULE_RUN_EXCEPTION("RuleErrorCode-06", "Rule run exception"),
    ;

    private final String code;
    private final String description;

    RuleErrorCode(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return this.code;
    }

    public String getDescription() {
        return this.description;
    }

    @Override
    public String toString() {
        return String.format("Code:[%s], Description:[%s]. ", this.code, this.description);
    }
}
