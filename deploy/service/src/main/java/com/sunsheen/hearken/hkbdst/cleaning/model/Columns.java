package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.io.Reader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Clob;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

/**
 * 便捷工厂：把业务侧裸对象（JDBC ResultSet 的值、Map 的 value 等）转成 {@link Column} / {@link Record}。 
 *
 * 本平台 ETL 执行器用它把源库读出的一行 {@code Map<String,Object>} 转成引擎的 {@code Record}。
 *
 * <pre>{@code
 * Record r = Columns.recordOf(1001L, "  张三  ", "13800138000", new Date());
 * }</pre>
 */
public final class Columns {

    private Columns() {
    }

    /**
     * 按值类型自动选择 Column 实现；null 返回空 StringColumn。
     */
    public static Column of(final Object value) {
        if (null == value) {
            return new StringColumn(null);
        }
        if (value instanceof Column) {
            return (Column) value;
        }
        if (value instanceof String) {
            return new StringColumn((String) value);
        }
        if (value instanceof Long || value instanceof Integer || value instanceof Short
                || value instanceof Byte || value instanceof BigInteger) {
            return new LongColumn(value.toString());
        }
        if (value instanceof Double || value instanceof Float || value instanceof BigDecimal) {
            return new DoubleColumn(value.toString());
        }
        if (value instanceof Boolean) {
            return new BoolColumn((Boolean) value);
        }
        // java.sql.Timestamp 继承自 java.util.Date，必须先判断
        if (value instanceof java.sql.Timestamp) {
            return new DateColumn((java.sql.Timestamp) value);
        }
        if (value instanceof java.sql.Date) {
            return new DateColumn((java.sql.Date) value);
        }
        if (value instanceof java.sql.Time) {
            return new DateColumn((java.sql.Time) value);
        }
        if (value instanceof Date) {
            return new DateColumn((Date) value);
        }
        if (value instanceof byte[]) {
            return new BytesColumn((byte[]) value);
        }
        // 大文本字段兜底：Clob → String
        if (value instanceof Clob) {
            return new StringColumn(clobToString((Clob) value));
        }
        // 兜底：按字符串处理
        return new StringColumn(String.valueOf(value));
    }

    /**
     * Clob 转字符串；读取失败时返回 null（该行该列按 NULL 处理，不中断整行清洗）。
     */
    private static String clobToString(Clob clob) {
        if (null == clob) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (Reader reader = clob.getCharacterStream();
             java.io.BufferedReader br = new java.io.BufferedReader(reader)) {
            char[] buf = new char[4096];
            int len;
            while ((len = br.read(buf)) > 0) {
                sb.append(buf, 0, len);
            }
            return sb.toString();
        } catch (SQLException | java.io.IOException e) {
            return null;
        }
    }

    public static Record recordOf(final Object... values) {
        DefaultRecord record = new DefaultRecord();
        if (null != values) {
            for (Object value : values) {
                record.addColumn(of(value));
            }
        }
        return record;
    }

    public static Record recordOf(final List<Object> values) {
        DefaultRecord record = new DefaultRecord();
        if (null != values) {
            for (Object value : values) {
                record.addColumn(of(value));
            }
        }
        return record;
    }
}
