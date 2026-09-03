package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * 数值溢出校验。移植自 DataX {@code com.alibaba.datax.common.element.OverFlowUtil}。
 */
public final class OverFlowUtil {

    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE);

    private static final BigDecimal DOUBLE_MAX = BigDecimal.valueOf(Double.MAX_VALUE);
    private static final BigDecimal DOUBLE_MIN = BigDecimal.valueOf(-Double.MAX_VALUE);

    private OverFlowUtil() {
    }

    public static void validateLongNotOverFlow(final BigInteger data) {
        if (null == data) {
            return;
        }
        if (data.compareTo(LONG_MAX) > 0 || data.compareTo(LONG_MIN) < 0) {
            throw new IllegalArgumentException(
                    String.format("[%s] 转为Long类型出现溢出 .", data.toString()));
        }
    }

    public static void validateDoubleNotOverFlow(final BigDecimal data) {
        if (null == data) {
            return;
        }
        if (data.compareTo(DOUBLE_MAX) > 0 || data.compareTo(DOUBLE_MIN) < 0) {
            throw new IllegalArgumentException(
                    String.format("[%s] 转为Double类型出现溢出 .", data.toPlainString()));
        }
    }
}
