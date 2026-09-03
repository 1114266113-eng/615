package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * 列抽象。移植自 DataX {@code com.alibaba.datax.common.element.Column}。
 *
 * 保留「带类型的列」是必须的：条件过滤的比较语义依赖列类型
 * （DoubleColumn 比 double、LongColumn/DateColumn 比 long、其余比 String），
 * 不能退化成裸 {@code Object}。
 */
public abstract class Column {

    /**
     * 列类型枚举，与 DataX 保持一致。
     */
    public enum Type {
        BAD, NULL, INT, LONG, DOUBLE, STRING, BOOL, DATE, BYTES
    }

    private Type type;
    private Object rawData;
    private int byteSize;

    public Column(final Object object, final Type type, int byteSize) {
        this.rawData = object;
        this.type = type;
        this.byteSize = byteSize;
    }

    public Object getRawData() {
        return this.rawData;
    }

    public Type getType() {
        return this.type;
    }

    public int getByteSize() {
        return this.byteSize;
    }

    protected void setType(Type type) {
        this.type = type;
    }

    protected void setRawData(Object rawData) {
        this.rawData = rawData;
    }

    protected void setByteSize(int byteSize) {
        this.byteSize = byteSize;
    }

    public abstract Long asLong();

    public abstract Double asDouble();

    public abstract String asString();

    public abstract Date asDate();

    public abstract Date asDate(String dateFormat);

    public abstract byte[] asBytes();

    public abstract Boolean asBoolean();

    public abstract BigDecimal asBigDecimal();

    public abstract BigInteger asBigInteger();

    /**
     * 是否为 NULL 值。条件过滤用它做空值判定。
     */
    public boolean isNull() {
        return this.rawData == null;
    }

    @Override
    public String toString() {
        return this.rawData == null ? "null" : this.rawData.toString();
    }
}
