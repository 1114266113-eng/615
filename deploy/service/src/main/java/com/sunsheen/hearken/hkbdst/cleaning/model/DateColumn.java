package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Time;
import java.util.Date;

/**
 * 日期列。移植自 DataX {@code com.alibaba.datax.common.element.DateColumn}。 
 *
 * 内部以 Long 存储 Unix 毫秒时间戳（DataX 为节省存储由 Date 改为 long），
 * 因此 {@code asLong()} 返回的是毫秒时间戳 —— 这也是条件过滤对日期列按 long 比较的基础。
 */
public class DateColumn extends Column {

    public enum DateType {
        DATE, TIME, DATETIME
    }

    private DateType subType = DateType.DATETIME;
    private int nanos = 0;
    private int precision = -1;

    public DateColumn(Time time, int nanos, int jdbcPrecision) {
        this(time);
        if (time != null) {
            setNanos(nanos);
        }
        if (jdbcPrecision == 10) {
            setPrecision(0);
        }
        if (jdbcPrecision >= 12 && jdbcPrecision <= 17) {
            setPrecision(jdbcPrecision - 11);
        }
    }

    public long getNanos() {
        return nanos;
    }

    public void setNanos(int nanos) {
        this.nanos = nanos;
    }

    public int getPrecision() {
        return precision;
    }

    public void setPrecision(int precision) {
        this.precision = precision;
    }

    public DateColumn() {
        this((Long) null);
    }

    public DateColumn(final Long stamp) {
        super(stamp, Column.Type.DATE, (null == stamp ? 0 : 8));
    }

    public DateColumn(final Date date) {
        this(date == null ? null : date.getTime());
    }

    public DateColumn(final java.sql.Date date) {
        this(date == null ? null : date.getTime());
        this.setSubType(DateType.DATE);
    }

    public DateColumn(final java.sql.Time time) {
        this(time == null ? null : time.getTime());
        this.setSubType(DateType.TIME);
    }

    public DateColumn(final java.sql.Timestamp ts) {
        this(ts == null ? null : ts.getTime());
        this.setSubType(DateType.DATETIME);
    }

    @Override
    public Long asLong() {
        return (Long) this.getRawData();
    }

    @Override
    public String asString() {
        if (null == this.getRawData()) {
            return null;
        }
        return ColumnCast.date2String(this);
    }

    @Override
    public Date asDate() {
        if (null == this.getRawData()) {
            return null;
        }
        return new Date((Long) this.getRawData());
    }

    @Override
    public Date asDate(String dateFormat) {
        return this.asDate();
    }

    @Override
    public byte[] asBytes() {
        throw new IllegalArgumentException("Date类型不能转为Bytes .");
    }

    @Override
    public Boolean asBoolean() {
        throw new IllegalArgumentException("Date类型不能转为Boolean .");
    }

    @Override
    public Double asDouble() {
        throw new IllegalArgumentException("Date类型不能转为Double .");
    }

    @Override
    public BigInteger asBigInteger() {
        throw new IllegalArgumentException("Date类型不能转为BigInteger .");
    }

    @Override
    public BigDecimal asBigDecimal() {
        throw new IllegalArgumentException("Date类型不能转为BigDecimal .");
    }

    public DateType getSubType() {
        return subType;
    }

    public void setSubType(DateType subType) {
        this.subType = subType;
    }
}
