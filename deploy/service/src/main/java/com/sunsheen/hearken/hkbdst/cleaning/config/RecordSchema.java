package com.sunsheen.hearken.hkbdst.cleaning.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 记录的结构描述：列名 → 下标。 
 *
 * DataX 只支持 {@code columnIndex}（位置下标），字段顺序一变规则就失效。
 * 本平台改为按 列名（{@code bdst_metadata.metadata_code}） 寻址，
 * 由本类在构造引擎时把列名解析成下标。
 *
 * 列序由执行器按 {@code metadata_code} 排序后传入，保证同一任务内多次执行完全一致。
 */
public class RecordSchema {

    private final List<String> columnNames;
    private final Map<String, Integer> indexMap;

    public RecordSchema(List<String> columnNames) {
        List<String> copy = null == columnNames
                ? Collections.<String>emptyList()
                : new ArrayList<String>(columnNames);
        this.columnNames = Collections.unmodifiableList(copy);
        Map<String, Integer> map = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < this.columnNames.size(); i++) {
            map.put(this.columnNames.get(i), i);
        }
        this.indexMap = Collections.unmodifiableMap(map);
    }

    public static RecordSchema of(String... columnNames) {
        List<String> list = new ArrayList<String>();
        if (null != columnNames) {
            Collections.addAll(list, columnNames);
        }
        return new RecordSchema(list);
    }

    /**
     * 列名 → 下标；不存在时抛异常（让配置错误在构造引擎时就暴露，而不是等数据流入）。
     */
    public int indexOf(String columnName) {
        Integer index = this.indexMap.get(columnName);
        if (null == index) {
            throw new IllegalArgumentException(
                    String.format("列名[%s]不在 schema 中，可用列：%s", columnName, this.columnNames));
        }
        return index;
    }

    public boolean contains(String columnName) {
        return this.indexMap.containsKey(columnName);
    }

    public List<String> getColumnNames() {
        return this.columnNames;
    }

    public int size() {
        return this.columnNames.size();
    }

    @Override
    public String toString() {
        return this.columnNames.toString();
    }
}
