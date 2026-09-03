package com.sunsheen.hearken.hkbdst.cleaning.exec;

/**
 * 规则执行抛异常时的处理策略。 
 *
 * DataX 只有一种策略（记为脏数据并丢弃该行），本平台在规则 JSON 上开放
 * {@code on_error} 字段，让不同性质的规则可以有不同的降级行为。
 */
public enum OnError {

    /**
     * 记为脏数据并丢弃该行（默认，等价 DataX 行为）。
     */
    DIRTY,

    /**
     * 忽略本条规则的异常，保留原值继续执行后续规则。
     * 适合「锦上添花」型规则（如格式化），不应因它失败而丢数据。
     */
    SKIP,

    /**
     * 直接抛出，让整个清洗任务失败。适合强校验型规则。
     */
    FAIL;

    public static OnError parse(String value) {
        if (null == value || value.trim().isEmpty()) {
            return DIRTY;
        }
        String v = value.trim().toUpperCase();
        for (OnError each : values()) {
            if (each.name().equals(v)) {
                return each;
            }
        }
        return DIRTY;
    }
}
