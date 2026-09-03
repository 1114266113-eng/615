package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * 双精度列。移植自 DataX {@code com.alibaba.datax.common.element.DoubleColumn}。 
 *
 * 内部以 String 存储原始值以保证精度，构造 Double 时经 BigDecimal 转 plainString。
 */
public class DoubleColumn extends Column {

    public DoubleColumn(final String data) {
        this(data, null == data ? 0 : data.length());
        this.validate(data);
    }

    public DoubleColumn(Long data) {
        this(data == null ? (String) null : String.valueOf(data));
    }

    public DoubleColumn(Integer data) {
        this(data == null ? (String) null : String.valueOf(data));
    }

    public DoubleColumn(final Double data) {
        this(data == null ? (String) null : new BigDecimal(String.valueOf(data)).toPlainString());
    }

    public DoubleColumn(final Float data) {
        this(data == null ? (String) null : new BigDecimal(String.valueOf(data)).toPlainString());
    }

    public DoubleColumn(final BigDecimal data) {
        this(null == data ? (String) null : data.toPlainString());
    }

    public DoubleColumn(final BigInteger data) {
        this(null == data ? (String) null : data.toString());
    }

    public DoubleColumn() {
        this((String) null);
    }

    private DoubleColumn(final String data, int byteSize) {
        super(data, Column.Type.DOUBLE, byteSize);
    }

    @Override
    public BigDecimal asBigDecimal() {
        if (null == this.getRawData()) {
            return null;
        }
        try {
            return new BigDecimal((String) this.getRawData());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    String.format("String[%s] 无法转换为Double类型 .", this.getRawData()));
        }
    }

    @Override
    public Double asDouble() {
        if (null == this.getRawData()) {
            return null;
        }
        String string = (String) this.getRawData();
        boolean isDoubleSpecific = string.equals("NaN")
                || string.equals("-Infinity") || string.equals("Infinity");
        if (isDoubleSpecific) {
            return Double.valueOf(string);
        }
        BigDecimal result = this.asBigDecimal();
        OverFlowUtil.validateDoubleNotOverFlow(result);
        return result.doubleValue();
    }

    @Override
    public Long asLong() {
        if (null == this.getRawData()) {
            return null;
        }
        BigDecimal result = this.asBigDecimal();
        OverFlowUtil.validateLongNotOverFlow(result.toBigInteger());
        return result.longValue();
    }

    @Override
    public BigInteger asBigInteger() {
        if (null == this.getRawData()) {
            return null;
        }
        return this.asBigDecimal().toBigInteger();
    }

    @Override
    public String asString() {
        if (null == this.getRawData()) {
            return null;
        }
        return (String) this.getRawData();
    }

    @Override
    public Boolean asBoolean() {
        throw new IllegalArgumentException("Double类型无法转为Bool .");
    }

    @Override
    public Date asDate() {
        throw new IllegalArgumentException("Double类型无法转为Date类型 .");
    }

    @Override
    public Date asDate(String dateFormat) {
        throw new IllegalArgumentException("Double类型无法转为Date类型 .");
    }

    @Override
    public byte[] asBytes() {
        throw new IllegalArgumentException("Double类型无法转为Bytes类型 .");
    }

    private void validate(final String data) {
        if (null == data) {
            return;
        }
        if (data.equalsIgnoreCase("NaN") || data.equalsIgnoreCase("-Infinity")
                || data.equalsIgnoreCase("Infinity")) {
            return;
        }
        try {
            new BigDecimal(data);
        } catch (Exception e) {
            throw new IllegalArgumentException(String.format("String[%s]无法转为Double类型 .", data));
        }
    }
}
