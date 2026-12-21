package com.sunsheen.hearken.hkbdst.dedup.service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据加工 - SQL 查询加工服务。
 *
 * <p>提供数据源、表、字段元数据浏览；执行「SQL加工」节点生成的查询 SQL；
 * 并将查询结果写入目标宽表（默认 DWS_FLIGHT_RND_QUALITY）。
 */
@Service
public class ProcessSqlService {

    private static final Logger log = LoggerFactory.getLogger(ProcessSqlService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 数据加工默认写入的目标宽表 */
    public static final String DEFAULT_TARGET_TABLE = "DWS_FLIGHT_RND_QUALITY";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    private CleanFlowSupport cleanFlowSupport;

    @Autowired
    private DedupFlowService dedupFlowService;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    /** 可选数据源（按常用顺序输出） */
    public List<Map<String, Object>> listDataSources() {
        Map<String, DataSource> all = dataSources.getDataSources();
        List<Map<String, Object>> result = new ArrayList<>();
        if (all == null) {
            return result;
        }
        String[] order = {"hkbdstods", "hkbdstdw", "hkbdstdm", "hkbdstdb", "default"};
        Set<String> added = new HashSet<>();
        for (String key : order) {
            DataSource ds = cleanFlowSupport.findDataSource(all, key);
            if (ds == null || !added.add(key)) {
                continue;
            }
            result.add(dataSourceItem(key));
        }
        for (String key : all.keySet()) {
            if (key == null || !added.add(key)) {
                continue;
            }
            result.add(dataSourceItem(key));
        }
        return result;
    }

    private Map<String, Object> dataSourceItem(String name) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("label", dataSourceLabel(name));
        return item;
    }

    private String dataSourceLabel(String name) {
        switch (name == null ? "" : name.toLowerCase()) {
            case "hkbdstods":
                return "ODS 数据源（hkbdst_ods）";
            case "hkbdstdw":
                return "DW 数据源（hkbdst_dw）";
            case "hkbdstdm":
                return "DM 数据源（hkbdst_dm）";
            case "hkbdstdb":
                return "业务主库（hkbdst_db）";
            case "default":
                return "默认库";
            default:
                return name;
        }
    }

    /** 数据源下的全部物理表 */
    public List<Map<String, Object>> listTables(String dsName) {
        DataSource ds = cleanFlowSupport.dataSourceByName(dsName);
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String schema = currentSchema(conn);
            Set<String> names = new TreeSet<>();
            collectTables(md, schema, names);
            if (names.isEmpty() && schema != null) {
                collectTables(md, null, names);
            }
            for (String name : names) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("tableName", name);
                item.put("schema", schema == null ? "" : schema);
                result.add(item);
            }
            return result;
        } catch (Exception e) {
            throw new RuntimeException("读取数据源表失败：" + e.getMessage(), e);
        }
    }

    private void collectTables(DatabaseMetaData md, String schema, Set<String> names) {
        try (ResultSet rs = md.getTables(null, schema, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null && !name.isEmpty()) {
                    names.add(name);
                }
            }
        } catch (Exception e) {
            log.warn("读取表清单失败 schema={}：{}", schema, e.getMessage());
        }
    }

    /** 表的字段清单（含主键标记、类型、注释） */
    public List<Map<String, Object>> listColumns(String dsName, String table) {
        if (table == null || table.trim().isEmpty()) {
            throw new RuntimeException("table 不能为空");
        }
        DataSource ds = cleanFlowSupport.dataSourceByName(dsName);
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String schema = currentSchema(conn);
            String actual = findActualTable(md, schema, table.trim());
            if (actual == null && schema != null) {
                actual = findActualTable(md, null, table.trim());
            }
            if (actual == null) {
                throw new RuntimeException("未找到表：" + table);
            }
            Set<String> primaryKeys = new HashSet<>();
            try (ResultSet rs = md.getPrimaryKeys(null, schema, actual)) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME");
                    if (column != null) {
                        primaryKeys.add(column.toUpperCase());
                    }
                }
            } catch (Exception ignore) {
                // 部分驱动不支持主键读取
            }
            List<Map<String, Object>> result = new ArrayList<>();
            try (ResultSet rs = md.getColumns(null, schema, actual, "%")) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME");
                    if (column == null) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", column);
                    item.put("type", rs.getString("TYPE_NAME"));
                    item.put("length", rs.getInt("COLUMN_SIZE"));
                    item.put("pk", primaryKeys.contains(column.toUpperCase()));
                    item.put("comment", cleanFlowSupport.cleanComment(rs.getString("REMARKS")));
                    result.add(item);
                }
            }
            return result;
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException("读取表字段失败：" + e.getMessage(), e);
        }
    }

    private String currentSchema(Connection conn) {
        try {
            String schema = conn.getSchema();
            return schema == null || schema.isEmpty() ? null : schema;
        } catch (Exception ignore) {
            return null;
        }
    }

    private String findActualTable(DatabaseMetaData md, String schema, String table) throws Exception {
        try (ResultSet rs = md.getTables(null, schema, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null && name.equalsIgnoreCase(table)) {
                    return name;
                }
            }
        }
        return null;
    }

    /** 执行查询 SQL，返回结果行（字段名区分大小写，保持数据库返回的别名） */
    public List<Map<String, Object>> runQuery(String dsName, String sql) {
        return runQuery(cleanFlowSupport.dataSourceByName(dsName), sql);
    }

    /** 执行查询 SQL（指定数据源连接） */
    public List<Map<String, Object>> runQuery(DataSource ds, String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new RuntimeException("查询 SQL 不能为空");
        }
        try (Connection conn = ds.getConnection();
             Statement statement = conn.createStatement()) {
            statement.setFetchSize(500);
            try (ResultSet rs = statement.executeQuery(sql.trim())) {
                ResultSetMetaData md = rs.getMetaData();
                List<String> labels = new ArrayList<>();
                Set<String> used = new HashSet<>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    String label = md.getColumnLabel(i);
                    if (label == null || label.isEmpty()) {
                        label = md.getColumnName(i);
                    }
                    if (label == null) {
                        label = "COL_" + i;
                    }
                    String unique = label;
                    int suffix = 2;
                    while (!used.add(unique.toUpperCase())) {
                        unique = label + "_" + suffix++;
                    }
                    labels.add(unique);
                }
                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < labels.size(); i++) {
                        row.put(labels.get(i), rs.getObject(i + 1));
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException("执行查询 SQL 失败：" + e.getMessage(), e);
        }
    }

    /**
     * 将查询结果写入目标宽表：先清空目标表，再按字段名（忽略大小写）匹配批量写入。
     */
    public Map<String, Object> saveRecords(String dsName, String targetTable, List<Map<String, Object>> rows) {
        if (targetTable == null || targetTable.trim().isEmpty()) {
            targetTable = DEFAULT_TARGET_TABLE;
        }
        DataSource ds = cleanFlowSupport.dataSourceByName(dsName);
        CleanFlowSupport.TableMeta targetMeta = cleanFlowSupport.resolveTableMeta(ds, targetTable);
        if (targetMeta == null) {
            throw new RuntimeException("目标表不存在：" + targetTable);
        }
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("查询结果为空，没有可写入 " + targetTable + " 的数据");
        }

        List<String> keys = new ArrayList<>();
        List<String> targetColumns = new ArrayList<>();
        Set<String> usedTargets = new HashSet<>();
        for (String key : rows.get(0).keySet()) {
            String upper = key.toUpperCase();
            String targetColumn = targetMeta.columnByUpper.get(upper);
            if (targetColumn == null || !usedTargets.add(upper)) {
                continue;
            }
            keys.add(key);
            targetColumns.add(targetColumn);
        }
        if (keys.isEmpty()) {
            throw new RuntimeException("查询结果字段与目标表 " + targetTable
                    + " 的字段不匹配，请检查查询字段是否使用目标表已有字段名");
        }

        try (Connection conn = ds.getConnection()) {
            try (Statement clear = conn.createStatement()) {
                clear.executeUpdate("DELETE FROM " + cleanFlowSupport.quote(targetMeta.tableName, "dm"));
            }
            StringBuilder columns = new StringBuilder();
            StringBuilder holders = new StringBuilder();
            for (int i = 0; i < targetColumns.size(); i++) {
                if (i > 0) {
                    columns.append(", ");
                    holders.append(", ");
                }
                columns.append(cleanFlowSupport.quote(targetColumns.get(i), "dm"));
                holders.append('?');
            }
            String insertSql = "INSERT INTO " + cleanFlowSupport.quote(targetMeta.tableName, "dm")
                    + " (" + columns + ") VALUES (" + holders + ")";

            long rowCount = 0;
            int batch = 0;
            try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
                for (Map<String, Object> row : rows) {
                    for (int i = 0; i < keys.size(); i++) {
                        Object value = row.get(keys.get(i));
                        String type = targetMeta.typeByUpper.getOrDefault(keys.get(i).toUpperCase(), "");
                        if (isTextType(type)) {
                            insert.setString(i + 1, value == null ? null : value.toString());
                        } else {
                            insert.setObject(i + 1, value);
                        }
                    }
                    insert.addBatch();
                    rowCount++;
                    if (++batch >= 500) {
                        insert.executeBatch();
                        batch = 0;
                    }
                }
                if (batch > 0) {
                    insert.executeBatch();
                }
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("clean_table", targetMeta.tableName);
            result.put("row_count", rowCount);
            result.put("column_count", targetColumns.size());
            log.info("SQL加工写入宽表完成 target={}, rows={}", targetMeta.tableName, rowCount);
            return result;
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException("写入目标宽表失败：" + e.getMessage(), e);
        }
    }

    // ==================== 通用查询 / 保存（按数据集 + 元数据字段） ====================

    /** 数据集解析结果：数据集、物理表、数据源、字段映射 */
    private static class DatasetMeta {
        private String datasetId;
        private String datasetName;
        private String tableName;
        private String dsName;
        private DataSource ds;
        private Map<String, String> columnByUpper;
        private Map<String, String> typeByUpper;
    }

    /** 数据集清单（数据加工通用接口用，直接读资料集记录表，不依赖分类关联） */
    public List<Map<String, Object>> listDatasets(String keyword) {
        DataSource ds = cleanFlowSupport.dataSourceByName("default");
        StringBuilder sql = new StringBuilder(
                "SELECT RESCATALOG_RECORD_ID, RESCATALOG_CODE, RESCATALOG_NAME, TABLE_CODE"
                        + " FROM BDST_RESCATALOG_RECORD WHERE TABLE_CODE IS NOT NULL AND TABLE_CODE <> ''");
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        if (hasKeyword) {
            sql.append(" AND (RESCATALOG_NAME LIKE ? OR TABLE_CODE LIKE ?)");
        }
        sql.append(" ORDER BY RESCATALOG_NAME");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        List<Map<String, Object>> rows = hasKeyword
                ? jdbc.queryForList(sql.toString(), "%" + keyword.trim() + "%", "%" + keyword.trim() + "%")
                : jdbc.queryForList(sql.toString());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("dataset", cleanFlowSupport.getStr(row, "rescatalog_record_id"));
            item.put("datasetName", cleanFlowSupport.getStr(row, "rescatalog_name"));
            item.put("datasetCode", cleanFlowSupport.getStr(row, "rescatalog_code"));
            item.put("tableCode", cleanFlowSupport.getStr(row, "table_code"));
            result.add(item);
        }
        return result;
    }

    /** 直接读取资料集记录（不依赖 bdst_catalog_type_rel 分类关联） */
    private Map<String, Object> queryRescatalog(String datasetId) {
        try {
            DataSource metaDs = cleanFlowSupport.dataSourceByName("default");
            JdbcTemplate jdbc = new JdbcTemplate(metaDs);
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT RESCATALOG_RECORD_ID, RESCATALOG_CODE, RESCATALOG_NAME, TABLE_CODE, TARGET_CONNECT_ID"
                            + " FROM BDST_RESCATALOG_RECORD WHERE RESCATALOG_RECORD_ID = ?", datasetId);
            if (!rows.isEmpty()) {
                return rows.get(0);
            }
        } catch (Exception e) {
            log.warn("读取资料集记录失败 dataset={}：{}", datasetId, e.getMessage());
        }
        return cleanFlowSupport.getRescatalog(datasetId);
    }

    /** 解析数据集：资料集 -> 目标连接 -> 数据源 -> 物理表 */
    private DatasetMeta resolveDatasetMeta(String datasetId) {
        if (datasetId == null || datasetId.trim().isEmpty()) {
            throw new RuntimeException("dataset 不能为空");
        }
        Map<String, Object> rescatalog = queryRescatalog(datasetId.trim());
        if (rescatalog == null) {
            throw new RuntimeException("未找到数据集：" + datasetId);
        }
        String tableCode = cleanFlowSupport.getStr(rescatalog, "table_code");
        String connectId = cleanFlowSupport.getStr(rescatalog, "target_connect_id");
        if (tableCode.isEmpty() || connectId.isEmpty()) {
            throw new RuntimeException("数据集未发布或缺少目标库配置：" + datasetId);
        }
        Map<String, Object> connect = cleanFlowSupport.getConnect(connectId);
        String dbType = cleanFlowSupport.getStr(connect, "database_type").toLowerCase();
        String dbSchema = cleanFlowSupport.getStr(connect, "db_schema");
        DataSource ds = cleanFlowSupport.resolveDataSource(dbSchema, dbType);
        CleanFlowSupport.TableMeta tableMeta = cleanFlowSupport.resolveTableMeta(ds, tableCode);
        if (tableMeta == null) {
            throw new RuntimeException("目标库中不存在表：" + tableCode);
        }
        DatasetMeta meta = new DatasetMeta();
        meta.datasetId = datasetId.trim();
        meta.datasetName = cleanFlowSupport.getStr(rescatalog, "rescatalog_name");
        if (meta.datasetName.isEmpty()) {
            meta.datasetName = cleanFlowSupport.getStr(rescatalog, "rescatalog_code");
        }
        meta.tableName = tableMeta.tableName;
        meta.ds = ds;
        meta.dsName = cleanFlowSupport.resolveDataSourceName(dbSchema, dbType);
        meta.columnByUpper = tableMeta.columnByUpper;
        meta.typeByUpper = tableMeta.typeByUpper;
        return meta;
    }

    /**
     * 解析需要操作的字段：元数据编码 -> 物理列名。
     * fields 为空时返回数据集的全部元数据字段（无元数据时返回表全部字段）。
     */
    private LinkedHashMap<String, String> resolveColumnMap(DatasetMeta meta, List<String> fields) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        List<Map<String, Object>> metadata = cleanFlowSupport.getMetadataFields(meta.datasetId);
        if (fields != null && !fields.isEmpty()) {
            for (String field : fields) {
                if (field == null || field.trim().isEmpty()) {
                    continue;
                }
                String code = field.trim();
                String physical = findPhysicalColumn(metadata, code, meta.columnByUpper);
                if (physical != null && !physical.isEmpty()) {
                    result.putIfAbsent(code.toUpperCase(), physical);
                }
            }
        } else {
            if (metadata != null) {
                for (Map<String, Object> item : metadata) {
                    String code = cleanFlowSupport.getStr(item, "metadata_code");
                    String physical = findPhysicalColumn(metadata, code, meta.columnByUpper);
                    if (physical != null && !physical.isEmpty()) {
                        result.putIfAbsent(code.toUpperCase(), physical);
                    }
                }
            }
            if (result.isEmpty() && meta.columnByUpper != null) {
                for (String column : new LinkedHashSet<>(meta.columnByUpper.values())) {
                    result.put(column.toUpperCase(), column);
                }
            }
        }
        if (result.isEmpty()) {
            throw new RuntimeException("未解析到可操作的字段，请检查数据集元数据或选择字段是否正确");
        }
        return result;
    }

    private String findPhysicalColumn(List<Map<String, Object>> metadata, String code,
                                      Map<String, String> columnByUpper) {
        if (metadata != null) {
            for (Map<String, Object> item : metadata) {
                if (code.equalsIgnoreCase(cleanFlowSupport.getStr(item, "metadata_code"))) {
                    String physical = cleanFlowSupport.getStr(item, "name_item");
                    if (!physical.isEmpty()) {
                        // name_item 可能是小写，达梦按实际表列名大小写引用，否则会报 Invalid column name
                        String actual = columnByUpper == null ? null : columnByUpper.get(physical.toUpperCase());
                        return actual != null && !actual.isEmpty() ? actual : physical;
                    }
                }
            }
        }
        return columnByUpper == null ? null : columnByUpper.get(code.toUpperCase());
    }

    /**
     * 通用查询：按数据集 + 元数据字段查询数据。
     *
     * @param datasetId 数据集（资料集）ID
     * @param fields    元数据字段编码，空则查询全部字段
     * @param limit     返回行数限制（为空或 <=0 不限制）
     * @param offset    偏移行数（可为空）
     */
    public Map<String, Object> queryByDataset(String datasetId, List<String> fields,
                                              Integer limit, Integer offset) {
        DatasetMeta meta = resolveDatasetMeta(datasetId);
        LinkedHashMap<String, String> columns = resolveColumnMap(meta, fields);
        StringBuilder sql = new StringBuilder("SELECT ");
        int index = 0;
        for (String physical : columns.values()) {
            if (index++ > 0) {
                sql.append(", ");
            }
            sql.append(cleanFlowSupport.quote(physical, "dm"));
        }
        sql.append(" FROM ").append(cleanFlowSupport.quote(meta.tableName, "dm"));
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ").append(limit);
            if (offset != null && offset > 0) {
                sql.append(" OFFSET ").append(offset);
            }
        }
        List<Map<String, Object>> rows = runQuery(meta.ds, sql.toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dataset", meta.datasetId);
        result.put("dataset_name", meta.datasetName);
        result.put("table", meta.tableName);
        // 数据集实际所在数据源名，供效果追踪在同一数据源上建快照
        result.put("ds", meta.dsName);
        result.put("fields", new ArrayList<>(columns.keySet()));
        result.put("row_count", rows.size());
        result.put("rows", rows);
        result.put("sql", sql.toString());
        return result;
    }

    /**
     * 通用保存：按数据集 + 元数据字段写入数据。
     *
     * @param datasetId 数据集（资料集）ID
     * @param fields    需要写入的元数据字段编码，空则写入数据集中全部字段
     * @param rows      待写入数据，key 支持元数据编码或物理列名（忽略大小写）
     * @param overwrite true=先清空数据集已有数据再写入
     */
    public Map<String, Object> saveByDataset(String datasetId, List<String> fields,
                                             List<Map<String, Object>> rows, boolean overwrite) {
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("没有可保存的数据");
        }
        DatasetMeta meta = resolveDatasetMeta(datasetId);
        LinkedHashMap<String, String> columns = resolveColumnMap(meta, fields);
        List<String> codes = new ArrayList<>(columns.keySet());
        List<String> physicalColumns = new ArrayList<>(columns.values());
        try (Connection conn = meta.ds.getConnection()) {
            // 覆盖写入使用事务：任何一行失败都回滚，避免清空后写入失败导致数据丢失
            boolean manualTx = overwrite;
            if (manualTx) {
                conn.setAutoCommit(false);
            }
            try {
            if (overwrite) {
                try (Statement clear = conn.createStatement()) {
                    clear.executeUpdate("DELETE FROM " + cleanFlowSupport.quote(meta.tableName, "dm"));
                }
            }
            // 非空且无默认值的列（如 surrogate 主键）自动补值，避免插入时报非空约束
            List<String> autoColumns = findRequiredColumns(conn, meta.tableName, physicalColumns);
            StringBuilder columnText = new StringBuilder();
            StringBuilder holders = new StringBuilder();
            for (int i = 0; i < physicalColumns.size(); i++) {
                if (i > 0) {
                    columnText.append(", ");
                    holders.append(", ");
                }
                columnText.append(cleanFlowSupport.quote(physicalColumns.get(i), "dm"));
                holders.append('?');
            }
            for (String auto : autoColumns) {
                if (columnText.length() > 0) {
                    columnText.append(", ");
                    holders.append(", ");
                }
                columnText.append(cleanFlowSupport.quote(auto, "dm"));
                holders.append('?');
            }
            String insertSql = "INSERT INTO " + cleanFlowSupport.quote(meta.tableName, "dm")
                    + " (" + columnText + ") VALUES (" + holders + ")";
            long rowCount = 0;
            int batch = 0;
            try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
                for (Map<String, Object> row : rows) {
                    Map<String, Object> lookup = caseInsensitiveRow(row);
                    for (int i = 0; i < codes.size(); i++) {
                        String physical = physicalColumns.get(i);
                        Object value = lookup.get(codes.get(i));
                        if (value == null) {
                            value = lookup.get(physical.toUpperCase());
                        }
                        String type = meta.typeByUpper == null ? ""
                                : meta.typeByUpper.getOrDefault(physical.toUpperCase(), "");
                        if (isTextType(type)) {
                            String text = value == null ? null : value.toString();
                            int bytes = text == null ? 0 : text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                            if ("PLAN_START_DATE".equalsIgnoreCase(physical) && rowCount < 3) {
                                log.info("文本列调试 column={}, type={}, chars={}, bytes={}, value=[{}]",
                                        physical, type, text == null ? 0 : text.length(), bytes, text);
                            }
                            if (bytes > 40) {
                                log.info("超长字段 column={}, chars={}, bytes={}, value={}", physical,
                                        text.length(), bytes, text.length() > 200 ? text.substring(0, 200) : text);
                            }
                            insert.setString(i + 1, text);
                        } else if (isDateType(type)) {
                            if ("PLAN_START_DATE".equalsIgnoreCase(physical) && rowCount < 3) {
                                log.info("日期列调试 column={}, type={}, class={}, value=[{}]", physical, type,
                                        value == null ? "null" : value.getClass().getName(), value);
                            }
                            insert.setTimestamp(i + 1, toTimestamp(value));
                        } else {
                            insert.setObject(i + 1, value);
                        }
                    }
                    int autoIndex = codes.size();
                    for (String auto : autoColumns) {
                        autoIndex++;
                        String type = meta.typeByUpper == null ? ""
                                : meta.typeByUpper.getOrDefault(auto.toUpperCase(), "");
                        insert.setObject(autoIndex, generateRequiredValue(type, rowCount));
                    }
                    insert.addBatch();
                    rowCount++;
                    if (++batch >= 500) {
                        insert.executeBatch();
                        batch = 0;
                    }
                }
                if (batch > 0) {
                    insert.executeBatch();
                }
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("dataset", meta.datasetId);
            result.put("dataset_name", meta.datasetName);
            result.put("clean_table", meta.tableName);
            result.put("row_count", rowCount);
            result.put("column_count", physicalColumns.size());
            result.put("overwrite", overwrite);
            log.info("通用保存完成 dataset={}, table={}, rows={}", meta.datasetId, meta.tableName, rowCount);
            if (manualTx) {
                conn.commit();
            }
            return result;
            } catch (Exception e) {
                if (manualTx) {
                    try {
                        conn.rollback();
                    } catch (Exception ignore) {
                        // 回滚失败时保留原始异常
                    }
                }
                throw e;
            }
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException("保存数据失败：" + e.getMessage(), e);
        }
    }

    private Map<String, Object> caseInsensitiveRow(Map<String, Object> row) {
        Map<String, Object> result = new HashMap<>();
        if (row != null) {
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(entry.getKey().toUpperCase(), entry.getValue());
                }
            }
        }
        return result;
    }

    /**
     * 找出物理表中「非空且无默认值」且未包含在写入列里的列，
     * 插入时自动补值（如 DWS_FLIGHT_RND_QUALITY_ID、KB_ID 这类主键列）。
     */
    private List<String> findRequiredColumns(Connection conn, String table, List<String> presentColumns) {
        Set<String> presentUpper = new HashSet<>();
        for (String column : presentColumns) {
            if (column != null) {
                presentUpper.add(column.toUpperCase());
            }
        }
        List<String> missing = new ArrayList<>();
        try {
            DatabaseMetaData metaData = conn.getMetaData();
            String schema = null;
            try {
                schema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            try (ResultSet rs = metaData.getColumns(null, schema, table, "%")) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName == null || !tableName.equalsIgnoreCase(table)) {
                        continue;
                    }
                    String column = rs.getString("COLUMN_NAME");
                    String defaultValue = rs.getString("COLUMN_DEF");
                    int nullable = rs.getInt("NULLABLE");
                    if (nullable == DatabaseMetaData.columnNoNulls
                            && (defaultValue == null || defaultValue.trim().isEmpty()
                                || "NULL".equalsIgnoreCase(defaultValue.trim()))
                            && column != null
                            && !presentUpper.contains(column.toUpperCase())) {
                        missing.add(column);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("读取物理表非空列失败 table={}：{}", table, e.getMessage());
        }
        return missing;
    }

    /** 为自动补值的非空列生成值：数字→行号，时间→当前时间，字符→AUTO+时间戳 */
    private Object generateRequiredValue(String type, long rowIndex) {
        String upper = type == null ? "" : type.toUpperCase();
        if (upper.contains("INT") || upper.contains("NUMBER") || upper.contains("DECIMAL")
                || upper.contains("NUMERIC") || upper.contains("LONG")) {
            return rowIndex + 1;
        }
        if (upper.contains("DATE") || upper.contains("TIME")) {
            return new java.sql.Timestamp(System.currentTimeMillis());
        }
        return "AUTO" + System.currentTimeMillis() + String.format("%04d", rowIndex + 1);
    }

    /**
     * 执行数据加工流程（兼容接口）：读取流程中的 SQL加工节点配置，执行查询并写入宽表。
     */
    public Map<String, Object> execute(String flowId) {
        if (flowId == null || flowId.trim().isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        Map<String, Object> flow = dedupFlowService.getFrom(DedupFlowService.PROCESS_FLOW_TABLE, flowId.trim());
        if (flow == null) {
            throw new RuntimeException("流程不存在：" + flowId);
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(String.valueOf(flow.get("flow_json")));
        } catch (Exception e) {
            throw new RuntimeException("流程定义解析失败：" + e.getMessage(), e);
        }

        JsonNode sqlConfig = null;
        JsonNode genericSave = null;
        String targetTable = DEFAULT_TARGET_TABLE;
        JsonNode nodes = root.path("nodes");
        if (nodes.isArray()) {
            for (JsonNode node : nodes) {
                String type = node.path("type").asText();
                JsonNode cfg = node.path("config");
                if ("sql_process".equals(type) && sqlConfig == null) {
                    sqlConfig = cfg;
                } else if ("das".equals(type) && cfg.path("generic").asBoolean(false)
                        && "save".equals(cfg.path("operation").asText("")) && genericSave == null) {
                    genericSave = cfg;
                } else if ("sql_save".equals(type)) {
                    String configured = cfg.path("targetTable").asText("");
                    if (!configured.isEmpty()) {
                        targetTable = configured;
                    }
                }
            }
        }
        if (sqlConfig == null || !sqlConfig.isObject()) {
            sqlConfig = root;
        }
        String sql = sqlConfig.path("sql").asText("").trim();
        if (sql.isEmpty()) {
            throw new RuntimeException("流程中的「SQL加工」节点尚未生成 SQL");
        }
        String sourceDsName = sqlConfig.path("datasource").asText("");
        if (sourceDsName.isEmpty()) {
            sourceDsName = flow.get("dataset_name") == null ? "" : flow.get("dataset_name").toString();
        }
        List<Map<String, Object>> rows = runQuery(sourceDsName, sql);
        Map<String, Object> result;
        String cleanTable;
        if (genericSave != null) {
            List<String> saveFields = new ArrayList<>();
            JsonNode fieldNode = genericSave.path("fields");
            if (fieldNode.isArray()) {
                fieldNode.forEach(item -> saveFields.add(item.asText()));
            }
            boolean overwrite = genericSave.path("overwrite").asBoolean(true);
            result = saveByDataset(genericSave.path("dataset").asText(""), saveFields, rows, overwrite);
            cleanTable = String.valueOf(result.get("clean_table"));
        } else {
            result = saveRecords(sourceDsName, targetTable, rows);
            cleanTable = String.valueOf(result.get("clean_table"));
        }
        dedupFlowService.markExecutedIn(DedupFlowService.PROCESS_FLOW_TABLE, flowId.trim(),
                cleanTable, num(result.get("row_count")));
        result.put("flow_id", flowId.trim());
        result.put("target_table", cleanTable);
        result.put("datasource", sourceDsName);
        result.put("sql", sql);
        return result;
    }

    private long num(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0L : Long.parseLong(value.toString());
        } catch (Exception ignore) {
            return 0L;
        }
    }

    private boolean isTextType(String type) {
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase();
        return upper.contains("CHAR") || upper.contains("CLOB") || upper.contains("TEXT");
    }

    /** 是否日期/时间类型列 */
    private boolean isDateType(String type) {
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase();
        return upper.contains("TIMESTAMP") || upper.equals("DATE") || upper.contains("DATETIME");
    }

    /** 将清洗节点输出的日期值（时间戳/毫秒数/字符串）转换为 Timestamp，避免数字写入时间列溢出 */
    private java.sql.Timestamp toTimestamp(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp;
        }
        if (value instanceof java.util.Date date) {
            return new java.sql.Timestamp(date.getTime());
        }
        if (value instanceof Number number) {
            long millis = number.longValue();
            if (millis > 0 && millis < 100000000000L) {
                millis = millis * 1000;
            }
            return new java.sql.Timestamp(millis);
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.matches("\\d{13,}")) {
            return new java.sql.Timestamp(Long.parseLong(text));
        }
        if (text.matches("\\d{10}")) {
            return new java.sql.Timestamp(Long.parseLong(text) * 1000);
        }
        String normalized = text.replace('T', ' ');
        try {
            return java.sql.Timestamp.valueOf(normalized);
        } catch (Exception ignore) {
            // 继续尝试其他格式
        }
        if (text.matches("\\d{8}")) {
            String date = text.substring(0, 4) + "-" + text.substring(4, 6) + "-" + text.substring(6, 8);
            return java.sql.Timestamp.valueOf(date + " 00:00:00");
        }
        String datePart = normalized.length() >= 10 ? normalized.substring(0, 10) : normalized;
        return java.sql.Timestamp.valueOf(datePart + " 00:00:00");
    }
}
