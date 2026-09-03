package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.util.Map;

/**
 * 行记录契约。移植自 DataX {@code com.alibaba.datax.common.element.Record}。
 *
 * 三条约定（全部清洗规则都依赖它）：
 * <ul>
 *   <li>规则返回 null → 该行被过滤（业务预期内丢弃，不产生脏数据）；</li>
 *   <li>规则抛异常 → 该行是脏数据；</li>
 *   <li>返回 record → 通过并进入下一条规则。</li>
 * </ul>
 */
public interface Record {

    void addColumn(Column column);

    void setColumn(int i, Column column);

    Column getColumn(int i);

    int getColumnNumber();

    int getByteSize();

    int getMemorySize();

    void setMeta(Map<String, String> meta);

    Map<String, String> getMeta();
}
