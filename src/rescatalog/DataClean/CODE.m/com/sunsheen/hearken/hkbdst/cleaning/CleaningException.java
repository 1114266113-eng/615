package com.sunsheen.hearken.hkbdst.cleaning;

/**
 * 清洗引擎统一异常。移植自 DataX 的 {@code DataXException} 用法， 
 * 去掉对 {@code com.alibaba.datax.common.exception} 包的依赖。
 */
public class CleaningException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final RuleErrorCode errorCode;

    public CleaningException(RuleErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public CleaningException(RuleErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public RuleErrorCode getErrorCode() {
        return this.errorCode;
    }

    public static CleaningException as(RuleErrorCode errorCode, String message) {
        return new CleaningException(errorCode, message);
    }

    public static CleaningException as(RuleErrorCode errorCode, String message, Throwable cause) {
        return new CleaningException(errorCode, message, cause);
    }

    /**
     * 只取可读信息，便于直接作为接口错误提示返回给调用方。
     */
    public String getFriendlyMessage() {
        return String.format("[%s] %s", this.errorCode.getCode(), this.getMessage());
    }

    @Override
    public String toString() {
        return String.format("Code:[%s], Description:[%s]. %s",
                this.errorCode.getCode(), this.errorCode.getDescription(), this.getMessage());
    }
}
