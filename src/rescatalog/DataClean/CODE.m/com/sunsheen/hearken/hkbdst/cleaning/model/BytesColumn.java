package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * 字节列。移植自 DataX {@code com.alibaba.datax.common.element.BytesColumn}。 
 */
public class BytesColumn extends Column {

    public BytesColumn() {
        this(null);
    }

    public BytesColumn(byte[] bytes) {
        super(null == bytes ? null : bytes.clone(), Column.Type.BYTES, null == bytes ? 0 : bytes.length);
    }

    @Override
    public byte[] asBytes() {
        if (null == this.getRawData()) {
            return null;
        }
        return (byte[]) this.getRawData();
    }

    @Override
    public String asString() {
        if (null == this.getRawData()) {
            return null;
        }
        return ColumnCast.bytes2String(this);
    }

    @Override
    public Long asLong() {
        throw new IllegalArgumentException("Bytes类型不能转为Long .");
    }

    @Override
    public BigDecimal asBigDecimal() {
        throw new IllegalArgumentException("Bytes类型不能转为BigDecimal .");
    }

    @Override
    public BigInteger asBigInteger() {
        throw new IllegalArgumentException("Bytes类型不能转为BigInteger .");
    }

    @Override
    public Double asDouble() {
        throw new IllegalArgumentException("Bytes类型不能转为Long .");
    }

    @Override
    public Date asDate() {
        throw new IllegalArgumentException("Bytes类型不能转为Date .");
    }

    @Override
    public Date asDate(String dateFormat) {
        throw new IllegalArgumentException("Bytes类型不能转为Date .");
    }

    @Override
    public Boolean asBoolean() {
        throw new IllegalArgumentException("Bytes类型不能转为Boolean .");
    }
}
