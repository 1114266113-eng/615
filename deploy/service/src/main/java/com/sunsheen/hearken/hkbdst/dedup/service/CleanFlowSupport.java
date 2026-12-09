package com.sunsheen.hearken.hkbdst.dedup.service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 清洗流程公共支撑：资料集、连接、元数据字段、物理表结构与数据源解析。
 *
 * <p>供格式转换、异常检测等清洗流程执行时复用，避免重复实现表名/列名大小写适配逻辑。
 */
@Service
public class CleanFlowSupport {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 查询资料集信息 */
    public Map<String, Object> getRescatalog(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "Rescatalog.selectRescatalog");
        return firstRow(param);
    }

    /** 查询资料集目标连接配置 */
    public Map<String, Object> getConnect(String connectId) {
        Map<String, Object> param = new HashMap<>();
        param.put("connect_id", connectId);
        param.put("dataId", "Connention.getConfigById");
        Map<String, Object> row = firstRow(param);
        return row == null ? new HashMap<>() : row;
    }

    /** 查询资料集元数据字段 */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getMetadataFields(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        List<Map<String, Object>> rows = (List<Map<String, Object>>) queryDataForList.run(param);
        return rows == null ? new ArrayList<>() : rows;
    }

    private Map<String, Object> firstRow(Map<String, Object> param) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        return list != null && !list.isEmpty() ? list.get(0) : null;
    }

    /** 按资料集目标库 schema 解析数据源名 */
    public String resolveDataSourceName(String dbSchema, String dbType) {
        String key = dbSchema == null ? "" : dbSchema.toLowerCase().trim().replace('_', '-');
        switch (key) {
            case "hkbdst-db":
                return "default";
            case "hkbdst-ods":
                return "hkbdstods";
            case "hkbdst-dm":
                return "hkbdstdm";
            case "hkbdst-dw":
                return "hkbdstdw";
            default:
                return dbType != null && dbType.contains("mysql") ? "hkbdstods" : "default";
        }
    }

    public DataSource resolveDataSource(String dbSchema, String dbType) {
        String dsName = resolveDataSourceName(dbSchema, dbType);
        DataSource ds = findDataSource(dataSources.getDataSources(), dsName);
        if (ds == null) {
            throw new RuntimeException("未找到目标库数据源[" + dsName + "]，请检查数据库配置");
        }
        return ds;
    }

    public DataSource dataSourceByName(String name) {
        DataSource ds = findDataSource(dataSources.getDataSources(), name);
        if (ds == null) {
            throw new RuntimeException("未找到数据源[" + name + "]，请检查数据库配置");
        }
        return ds;
    }

    public DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** 读取目标库实际表名、列名、类型与注释 */
    public TableMeta resolveTableMeta(DataSource ds, String tableCode) {
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String currentSchema = null;
            try {
                currentSchema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            String actualTable = null;
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName == null || !tableName.equalsIgnoreCase(tableCode)) {
                        continue;
                    }
                    String schema = rs.getString("TABLE_SCHEM");
                    if (currentSchema != null && schema != null && !schema.equalsIgnoreCase(currentSchema)) {
                        continue;
                    }
                    actualTable = tableName;
                    break;
                }
            }
            if (actualTable == null) {
                return null;
            }
            TableMeta meta = new TableMeta();
            meta.tableName = actualTable;
            try (ResultSet rs = md.getColumns(null, null, actualTable, "%")) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME");
                    if (column == null) {
                        continue;
                    }
                    String type = rs.getString("TYPE_NAME");
                    meta.columns.add(column);
                    meta.columnByUpper.put(column.toUpperCase(), column);
                    meta.typeByUpper.put(column.toUpperCase(), type == null ? "" : type.toUpperCase());
                    String comment = cleanComment(rs.getString("REMARKS"));
                    if (!comment.isEmpty()) {
                        meta.commentByUpper.put(column.toUpperCase(), comment);
                    }
                }
            }
            return meta;
        } catch (Exception e) {
            throw new RuntimeException("读取目标表结构失败：" + e.getMessage(), e);
        }
    }

    /** 达梦返回的注释带外层单引号（如 '飞行任务编号'），这里还原为纯文本 */
    public String cleanComment(String comment) {
        if (comment == null) {
            return "";
        }
        String text = comment.trim();
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'")) {
            text = text.substring(1, text.length() - 1).replace("''", "'");
        }
        return text.trim();
    }

    /** 目标表物理结构 */
    public static class TableMeta {
        public String tableName;
        public final List<String> columns = new ArrayList<>();
        public final Map<String, String> columnByUpper = new HashMap<>();
        public final Map<String, String> typeByUpper = new HashMap<>();
        public final Map<String, String> commentByUpper = new LinkedHashMap<>();
    }

    public String findIdColumn(List<String> columns) {
        for (String col : columns) {
            if ("id".equalsIgnoreCase(col)) {
                return col;
            }
        }
        return null;
    }

    public boolean isLobColumn(String dataType) {
        if (dataType == null) {
            return false;
        }
        return dataType.contains("CLOB") || dataType.contains("BLOB")
                || dataType.contains("TEXT") || dataType.contains("IMAGE")
                || dataType.contains("LONGVAR");
    }

    public String quote(String name, String dbType) {
        if (dbType != null && dbType.contains("mysql")) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    public String getStr(Map<String, Object> row, String key) {
        if (row == null) {
            return "";
        }
        Object value = row.get(key);
        if (value == null) {
            value = row.get(key.toUpperCase());
        }
        return value == null ? "" : value.toString().trim();
    }

    public String str(Object value) {
        return value == null ? "" : value.toString();
    }

    public long num(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0L : Long.parseLong(value.toString());
        } catch (Exception e) {
            return 0L;
        }
    }
}
