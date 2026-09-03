package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * 长整型列。移植自 DataX {@code com.alibaba.datax.common.element.LongColumn}。 
 *
 * NOTE：内部以 {@link BigInteger} 存储，支持 Java 科学计数法字符串构造。
 */
public class LongColumn extends Column {

    public LongColumn(final String data) {
        super(null, Column.Type.LONG, 0);
        if (null == data) {
            return;
        }
        try {
            BigInteger rawData = new BigDecimal(data).toBigInteger();
            super.setRawData(rawData);
            // 当 rawData 为[0-127]时 bitLength() < 8 导致 byteSize = 0，简单起见直接取 data.length()
            super.setByteSize(data.length());
        } catch (Exception e) {
            throw new IllegalArgumentException(String.format("String[%s]不能转为Long .", data));
        }
    }

    public LongColumn(Long data) {
        this(null == data ? (BigInteger) null : BigInteger.valueOf(data));
    }

    public LongColumn(Integer data) {
        this(null == data ? (BigInteger) null : BigInteger.valueOf(data));
    }

    public LongColumn(BigInteger data) {
        this(data, null == data ? 0 : 8);
    }

    private LongColumn(BigInteger data, int byteSize) {
        super(data, Column.Type.LONG, byteSize);
    }

    public LongColumn() {
        this((BigInteger) null);
    }

    @Override
    public BigInteger asBigInteger() {
        if (null == this.getRawData()) {
            return null;
        }
        return (BigInteger) this.getRawData();
    }

    @Override
    public Long asLong() {
        BigInteger rawData = (BigInteger) this.getRawData();
        if (null == rawData) {
            return null;
        }
        OverFlowUtil.validateLongNotOverFlow(rawData);
        return rawData.longValue();
    }

    @Override
    public Double asDouble() {
        if (null == this.getRawData()) {
            return null;
        }
        BigDecimal decimal = this.asBigDecimal();
        OverFlowUtil.validateDoubleNotOverFlow(decimal);
        return decimal.doubleValue();
    }

    @Override
    public Boolean asBoolean() {
        if (null == this.getRawData()) {
            return null;
        }
        return this.asBigInteger().compareTo(BigInteger.ZERO) != 0;
    }

    @Override
    public BigDecimal asBigDecimal() {
        if (null == this.getRawData()) {
            return null;
        }
        return new BigDecimal(this.asBigInteger());
    }

    @Override
    public String asString() {
        if (null == this.getRawData()) {
            return null;
        }
        return ((BigInteger) this.getRawData()).toString();
    }

    @Override
    public Date asDate() {
        if (null == this.getRawData()) {
            return null;
        }
        return new Date(this.asLong());
    }

    @Override
    public Date asDate(String dateFormat) {
        return this.asDate();
    }

    @Override
    public byte[] asBytes() {
        throw new IllegalArgumentException("Long类型不能转为Bytes .");
    }
}
