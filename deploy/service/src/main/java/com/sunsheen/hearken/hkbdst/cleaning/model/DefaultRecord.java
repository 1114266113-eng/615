package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link Record} 默认实现。移植自 DataX
 * {@code com.alibaba.datax.core.transport.record.DefaultRecord}（去掉 Channel/Configuration 耦合）。
 */
public class DefaultRecord implements Record {

    private static final int RECORD_AVERAGE_MEMORY = 8 * 8;

    private final List<Column> columns = new ArrayList<Column>();
    private int byteSize = 0;
    private Map<String, String> meta;

    @Override
    public void addColumn(Column column) {
        this.columns.add(column);
        this.byteSize += null == column ? 0 : column.getByteSize();
    }

    @Override
    public void setColumn(int i, final Column column) {
        if (i < 0) {
            throw new IllegalArgumentException("不能给index小于0的column设置值");
        }
        if (i >= this.columns.size()) {
            throw new IllegalArgumentException(
                    String.format("不能给index大于等于%s的column设置值", this.columns.size()));
        }
        Column oldColumn = this.columns.get(i);
        this.byteSize += (null == column ? 0 : column.getByteSize())
                - (null == oldColumn ? 0 : oldColumn.getByteSize());
        this.columns.set(i, column);
    }

    @Override
    public Column getColumn(int i) {
        if (i < 0 || i >= this.columns.size()) {
            throw new IllegalArgumentException(
                    String.format("越界错误，不能获取index为%s的column，当前column总数为%s", i, this.columns.size()));
        }
        return this.columns.get(i);
    }

    @Override
    public int getColumnNumber() {
        return this.columns.size();
    }

    @Override
    public int getByteSize() {
        return this.byteSize;
    }

    @Override
    public int getMemorySize() {
        return this.byteSize + RECORD_AVERAGE_MEMORY;
    }

    @Override
    public void setMeta(Map<String, String> meta) {
        this.meta = null == meta ? null : new HashMap<String, String>(meta);
    }

    @Override
    public Map<String, String> getMeta() {
        return this.meta;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (int i = 0; i < this.columns.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            Column c = this.columns.get(i);
            sb.append(null == c ? "null" : c.asString());
        }
        sb.append(']');
        return sb.toString();
    }
}
