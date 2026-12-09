package com.sunsheen.hearken.hkbdst.dedup.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 清洗结果写表服务：把规则输出的 JSON 记录写入 hkbdst_ods 的结果表。
 *
 * <p>目标表不存在时按记录字段动态建表；目标表已存在时保留表结构，
 * 先清空数据再按「记录字段 ∩ 实际列」写入（用于 ADS 结果表刷新）。
 */
@Service
public class DedupJsonTableService {

    private static final Logger log = LoggerFactory.getLogger(DedupJsonTableService.class);

    private static final String TARGET_PERSISTENCE_UNIT = "hkbdstods";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /**
     * 写入结果表。
     *
     * @param tableName 目标表名（为空时自动生成 SAVE_DATA_时间戳）
     * @param records   JSON 对象数组
     * @return 包含 clean_table / row_count 的结果
     */
    public Map<String, Object> writeRecords(String tableName, List<JsonNode> records) {
        if (records == null || records.isEmpty()) {
            throw new RuntimeException("没有可保存的数据");
        }
        LinkedHashMap<String, String> recordColumns = new LinkedHashMap<>();
        for (JsonNode record : records) {
            if (!record.isObject()) {
                continue;
            }
            record.fieldNames().forEachRemaining(field -> {
                if (!recordColumns.containsKey(field.toUpperCase())) {
                    recordColumns.put(field.toUpperCase(), field);
                }
            });
        }
        if (recordColumns.isEmpty()) {
            throw new RuntimeException("待保存数据不是JSON对象数组");
        }

        String table = sanitizeTableName(tableName);
        DataSource ds = requireDataSource(TARGET_PERSISTENCE_UNIT);
        JdbcTemplate jt = new JdbcTemplate(ds);

        // 目标表已存在：保留原表结构，清空后按实际列写入
        Map<String, ColumnMeta> existing = existingColumns(ds, table);
        long rowCount;
        if (existing != null && !existing.isEmpty()) {
            jt.execute("DELETE FROM " + quote(table));
            List<String> columns = new ArrayList<>();
            List<String> types = new ArrayList<>();
            for (Map.Entry<String, String> entry : recordColumns.entrySet()) {
                ColumnMeta meta = existing.get(entry.getKey());
                if (meta != null) {
                    columns.add(meta.name);
                    types.add(meta.type);
                }
            }
            if (columns.isEmpty()) {
                throw new RuntimeException("写入列与目标表 " + table + " 列不一致，无法保存");
            }
            List<Object[]> batchArgs = new ArrayList<>();
            for (JsonNode record : records) {
                if (!record.isObject()) {
                    continue;
                }
                Object[] args = new Object[columns.size()];
                int i = 0;
                for (Map.Entry<String, String> entry : recordColumns.entrySet()) {
                    ColumnMeta meta = existing.get(entry.getKey());
                    if (meta == null) {
                        continue;
                    }
                    args[i++] = typedValue(record.get(entry.getValue()), meta.type);
                }
                batchArgs.add(args);
            }
            String placeholders = String.join(", ", java.util.Collections.nCopies(columns.size(), "?"));
            String insertSql = "INSERT INTO " + quote(table) + " ("
                    + String.join(", ", columns.stream().map(this::quote).toList()) + ") VALUES ("
                    + placeholders + ")";
            for (int from = 0; from < batchArgs.size(); from += 500) {
                int to = Math.min(from + 500, batchArgs.size());
                jt.batchUpdate(insertSql, batchArgs.subList(from, to));
            }
            Long count = jt.queryForObject("SELECT COUNT(*) FROM " + quote(table), Long.class);
            rowCount = count == null ? batchArgs.size() : count;
            log.info("结果表已刷新 {}，共 {} 行（保留原表结构）", table, rowCount);
        } else {
            // 目标表不存在：按记录字段动态创建
            LinkedHashMap<String, String> columns = new LinkedHashMap<>();
            for (JsonNode record : records) {
                if (!record.isObject()) {
                    continue;
                }
                record.fieldNames().forEachRemaining(field -> {
                    if (!columns.containsKey(field)) {
                        columns.put(field, inferColumnType(record.get(field)));
                    }
                });
            }
            StringBuilder ddl = new StringBuilder("CREATE TABLE ").append(quote(table)).append(" (");
            int index = 0;
            for (Map.Entry<String, String> entry : columns.entrySet()) {
                if (index++ > 0) {
                    ddl.append(", ");
                }
                ddl.append(quote(entry.getKey())).append(" ").append(entry.getValue());
            }
            ddl.append(")");
            try {
                jt.execute("DROP TABLE " + quote(table));
            } catch (Exception ignore) {
                // 表不存在时忽略
            }
            jt.execute(ddl.toString());

            List<String> quotedColumns = new ArrayList<>();
            columns.keySet().forEach(col -> quotedColumns.add(quote(col)));
            String placeholders = String.join(", ", java.util.Collections.nCopies(columns.size(), "?"));
            String insertSql = "INSERT INTO " + quote(table) + " ("
                    + String.join(", ", quotedColumns) + ") VALUES (" + placeholders + ")";

            List<Object[]> batchArgs = new ArrayList<>();
            for (JsonNode record : records) {
                if (!record.isObject()) {
                    continue;
                }
                Object[] args = new Object[columns.size()];
                int i = 0;
                for (String column : columns.keySet()) {
                    args[i++] = jsonValue(record.get(column));
                }
                batchArgs.add(args);
            }
            jt.batchUpdate(insertSql, batchArgs);
            Long count = jt.queryForObject("SELECT COUNT(*) FROM " + quote(table), Long.class);
            rowCount = count == null ? batchArgs.size() : count;
            log.info("结果表已创建 {}，共 {} 行", table, rowCount);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("clean_table", table);
        result.put("row_count", rowCount);
        result.put("msg", "保存成功，写入 " + table + "，共 " + rowCount + " 行");
        return result;
    }

    /** 目标表实际列（大写列名 → 实际列名/类型），表不存在返回 null */
    private Map<String, ColumnMeta> existingColumns(DataSource ds, String table) {
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String actual = null;
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    if (name != null && name.equalsIgnoreCase(table)) {
                        actual = name;
                        break;
                    }
                }
            }
            if (actual == null) {
                return null;
            }
            Map<String, ColumnMeta> columns = new LinkedHashMap<>();
            try (ResultSet rs = md.getColumns(null, null, actual, "%")) {
                while (rs.next()) {
                    ColumnMeta meta = new ColumnMeta();
                    meta.name = rs.getString("COLUMN_NAME");
                    String type = rs.getString("TYPE_NAME");
                    meta.type = type == null ? "" : type.toUpperCase();
                    if (meta.name != null) {
                        columns.put(meta.name.toUpperCase(), meta);
                    }
                }
            }
            return columns;
        } catch (Exception e) {
            log.warn("读取表 {} 结构失败：{}", table, e.getMessage());
            return null;
        }
    }

    private static class ColumnMeta {
        private String name;
        private String type;
    }

    private String sanitizeTableName(String tableName) {
        String name = tableName == null ? "" : tableName.trim();
        if (name.isEmpty()) {
            name = "SAVE_DATA_" + new java.text.SimpleDateFormat("yyyyMMddHHmmss").format(new java.util.Date());
        }
        name = name.replaceAll("[^A-Za-z0-9_]", "_");
        return name.length() > 100 ? name.substring(0, 100) : name;
    }

    private DataSource requireDataSource(String name) {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = all == null ? null : all.get(name);
        if (ds == null && all != null) {
            for (Map.Entry<String, DataSource> entry : all.entrySet()) {
                if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                    ds = entry.getValue();
                    break;
                }
            }
        }
        if (ds == null) {
            throw new RuntimeException("未找到数据源[" + name + "]，请检查数据库配置");
        }
        return ds;
    }

    private String quote(String name) {
        return "\"" + name + "\"";
    }

    private String inferColumnType(JsonNode value) {
        if (value == null || value.isNull()) {
            return "VARCHAR(4000)";
        }
        if (value.isContainerNode()) {
            return "CLOB";
        }
        String text = value.asText("");
        return text.length() > 400 ? "CLOB" : "VARCHAR(4000)";
    }

    private Object jsonValue(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.isContainerNode() ? value.toString() : value.asText("");
        return text.length() > 3800 ? text.substring(0, 3800) : text;
    }

    /** 按目标列类型转换记录值 */
    private Object typedValue(JsonNode value, String type) {
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.isContainerNode() ? value.toString() : value.asText("");
        String t = type == null ? "" : type.toUpperCase();
        boolean numericOrDate = t.contains("INT") || t.contains("DECIMAL") || t.contains("NUMERIC")
                || t.contains("NUMBER") || t.contains("TIMESTAMP") || t.contains("DATETIME") || t.contains("DATE");
        if (text.isEmpty()) {
            // 字符列空串按空串写入（目标表可能存在非空约束），数值/日期列空值写 NULL
            return numericOrDate ? null : text;
        }
        try {
            if (t.contains("INT")) {
                return Long.parseLong(text.trim());
            }
            if (t.contains("DECIMAL") || t.contains("NUMERIC") || t.contains("NUMBER")) {
                return new BigDecimal(text.trim());
            }
            if (t.contains("TIMESTAMP") || t.contains("DATETIME")) {
                String normalized = text.trim().replace('T', ' ');
                if (normalized.length() == 10) {
                    normalized += " 00:00:00";
                }
                return Timestamp.valueOf(normalized);
            }
            if (t.contains("DATE")) {
                return java.sql.Date.valueOf(text.trim().substring(0, 10));
            }
            return text;
        } catch (Exception e) {
            return null;
        }
    }
}
