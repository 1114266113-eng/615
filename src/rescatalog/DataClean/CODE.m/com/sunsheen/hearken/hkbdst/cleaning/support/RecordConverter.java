package com.sunsheen.hearken.hkbdst.cleaning.support;

import com.sunsheen.hearken.hkbdst.cleaning.config.RecordSchema;
import com.sunsheen.hearken.hkbdst.cleaning.model.BoolColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.BytesColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.Column;
import com.sunsheen.hearken.hkbdst.cleaning.model.Columns;
import com.sunsheen.hearken.hkbdst.cleaning.model.DateColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.DefaultRecord;
import com.sunsheen.hearken.hkbdst.cleaning.model.DoubleColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.LongColumn;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.model.StringColumn;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code Map<String,Object>}（JDBC 一行）与引擎 {@link Record} 的双向转换。 
 *
 * 转换严格按 {@link RecordSchema} 的列序进行，因此列的物理顺序由 schema 唯一决定，
 * 与 JDBC {@code ResultSet} 的返回顺序无关 —— 这是规则能用列名寻址的前提。
 *
 * 写入目标库时由 {@link #valueOf(Column)} 还原成 JDBC 可直接 {@code setObject} 的裸值。
 */
public final class RecordConverter {

    private RecordConverter() {
    }

    /**
     * 一行数据库记录 → Record。缺失的列按 NULL 补位，保证列数恒等于 schema 大小。
     */
    public static Record toRecord(Map<String, Object> row, RecordSchema schema) {
        if (null == schema) {
            throw new IllegalArgumentException("RecordSchema 不能为空");
        }
        DefaultRecord record = new DefaultRecord();
        List<String> columns = schema.getColumnNames();
        for (String columnName : columns) {
            Object value = null == row ? null : row.get(columnName);
            record.addColumn(Columns.of(value));
        }
        return record;
    }

    /**
     * 批量转换（试跑预览等小数据量场景）。
     */
    public static List<Record> toRecords(List<Map<String, Object>> rows, RecordSchema schema) {
        List<Record> records = new ArrayList<Record>(null == rows ? 0 : rows.size());
        if (null == rows) {
            return records;
        }
        for (Map<String, Object> row : rows) {
            records.add(toRecord(row, schema));
        }
        return records;
    }

    /**
     * Record → 一行数据库记录（schema 全部列）。
     */
    public static Map<String, Object> toMap(Record record, RecordSchema schema) {
        return toMap(record, schema, null);
    }

    /**
     * Record → 一行数据库记录，只保留 {@code includeColumns} 中的列。
     *
     * ETL 执行器用这个方法做「ODS 与 DW 元数据按 metadata_code 取交集」的投影。
     *
     * @param includeColumns 目标列白名单；为 null 或空时输出 schema 全部列
     */
    public static Map<String, Object> toMap(Record record, RecordSchema schema,
                                            Collection<String> includeColumns) {
        if (null == record || null == schema) {
            return new LinkedHashMap<String, Object>();
        }
        boolean filter = null != includeColumns && !includeColumns.isEmpty();
        List<String> columns = schema.getColumnNames();
        int size = Math.min(columns.size(), record.getColumnNumber());
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        for (int i = 0; i < size; i++) {
            String columnName = columns.get(i);
            if (filter && !includeColumns.contains(columnName)) {
                continue;
            }
            row.put(columnName, valueOf(record.getColumn(i)));
        }
        return row;
    }

    /**
     * Column → JDBC 可直接 setObject 的裸值。
     *
     * 日期统一还原为 {@link Timestamp}，数值还原为 {@link BigDecimal} 以保留精度。
     */
    public static Object valueOf(Column column) {
        if (null == column || column.getRawData() == null) {
            return null;
        }
        if (column instanceof StringColumn) {
            return column.asString();
        }
        if (column instanceof LongColumn) {
            return column.asLong();
        }
        if (column instanceof DoubleColumn) {
            BigDecimal decimal = column.asBigDecimal();
            return null == decimal ? null : decimal;
        }
        if (column instanceof DateColumn) {
            Date date = column.asDate();
            return null == date ? null : new Timestamp(date.getTime());
        }
        if (column instanceof BoolColumn) {
            return column.asBoolean();
        }
        if (column instanceof BytesColumn) {
            return column.asBytes();
        }
        return column.asString();
    }
}
