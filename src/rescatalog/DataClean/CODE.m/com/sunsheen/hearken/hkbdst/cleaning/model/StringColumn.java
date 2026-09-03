package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * 字符串列。移植自 DataX {@code com.alibaba.datax.common.element.StringColumn}。 
 *
 * 差异：DataX 转换失败时抛 {@code DataXException(CommonErrorCode.CONVERT_NOT_SUPPORT)}，
 * 这里改为抛 {@link IllegalArgumentException}，由规则流水线按 onError 策略处理。
 */
public class StringColumn extends Column {

    public StringColumn() {
        this((String) null);
    }

    public StringColumn(final String rawData) {
        super(rawData, Column.Type.STRING, (null == rawData ? 0 : rawData.length()));
    }

    @Override
    public String asString() {
        if (null == this.getRawData()) {
            return null;
        }
        return (String) this.getRawData();
    }

    private void validateDoubleSpecific(final String data) {
        if ("NaN".equals(data) || "Infinity".equals(data) || "-Infinity".equals(data)) {
            throw new IllegalArgumentException(
                    String.format("String[\"%s\"]属于Double特殊类型，不能转为其他类型 .", data));
        }
    }

    @Override
    public BigInteger asBigInteger() {
        if (null == this.getRawData()) {
            return null;
        }
        this.validateDoubleSpecific((String) this.getRawData());
        try {
            return this.asBigDecimal().toBigInteger();
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    String.format("String[\"%s\"]不能转为BigInteger .", this.asString()));
        }
    }

    @Override
    public Long asLong() {
        if (null == this.getRawData()) {
            return null;
        }
        this.validateDoubleSpecific((String) this.getRawData());
        try {
            BigInteger integer = this.asBigInteger();
            OverFlowUtil.validateLongNotOverFlow(integer);
            return integer.longValue();
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    String.format("String[\"%s\"]不能转为Long .", this.asString()));
        }
    }

    @Override
    public BigDecimal asBigDecimal() {
        if (null == this.getRawData()) {
            return null;
        }
        this.validateDoubleSpecific((String) this.getRawData());
        try {
            return new BigDecimal(this.asString());
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    String.format("String [\"%s\"] 不能转为BigDecimal .", this.asString()));
        }
    }

    @Override
    public Double asDouble() {
        if (null == this.getRawData()) {
            return null;
        }
        String data = (String) this.getRawData();
        if ("NaN".equals(data)) {
            return Double.NaN;
        }
        if ("Infinity".equals(data)) {
            return Double.POSITIVE_INFINITY;
        }
        if ("-Infinity".equals(data)) {
            return Double.NEGATIVE_INFINITY;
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
        if ("true".equalsIgnoreCase(this.asString())) {
            return true;
        }
        if ("false".equalsIgnoreCase(this.asString())) {
            return false;
        }
        throw new IllegalArgumentException(
                String.format("String[\"%s\"]不能转为Bool .", this.asString()));
    }

    @Override
    public Date asDate() {
        if (null == this.getRawData()) {
            return null;
        }
        return ColumnCast.string2Date(this);
    }

    @Override
    public Date asDate(String dateFormat) {
        if (null == this.getRawData()) {
            return null;
        }
        return ColumnCast.string2Date(this, dateFormat);
    }

    @Override
    public byte[] asBytes() {
        if (null == this.getRawData()) {
            return null;
        }
        return ColumnCast.string2Bytes(this);
    }
}
