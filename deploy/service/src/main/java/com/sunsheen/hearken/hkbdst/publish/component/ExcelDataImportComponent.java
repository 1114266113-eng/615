package com.sunsheen.hearken.hkbdst.publish.component;

import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.hearken.hkbdst.gather.AddDatabaseConfigByIdComponent;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * Excel 导入数据后，批量 INSERT 到已发布的物理表。
 * 调用时机：发布组件 RescatalogPublishComponent 建表成功后立即调用。
 */
@Service("ExcelDataImportComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class ExcelDataImportComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addConfigById;

    @Autowired
    InterfaceUtils inter;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "ExcelDataImportComponent", memo = "Excel 数据批量导入物理表", type = "data")
    @Params({
        @ParamItem(type = "java.util.Map", name = "data", comment = "{rescatalog_record_id, headers:[], rows:[]}")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "{success:true, count:N}")
    })
    public Object run(Map param) {
        Map<String, Object> result = new HashMap<>();

        String rescatalogRecordId = param.get("rescatalog_record_id") == null
                ? null : param.get("rescatalog_record_id").toString();
        if (rescatalogRecordId == null || rescatalogRecordId.isEmpty()) {
            result.put("success", false);
            result.put("message", "rescatalog_record_id 不能为空");
            return result;
        }

        List<String> headers = (List<String>) param.get("headers");
        List<List<Object>> rows = (List<List<Object>>) param.get("rows");
        if (rows == null || rows.isEmpty()) {
            result.put("success", true);
            result.put("message", "无数据需要导入");
            result.put("count", 0);
            return result;
        }
        if (headers == null || headers.isEmpty()) {
            result.put("success", false);
            result.put("message", "headers 不能为空");
            return result;
        }

        // 1. 查资料集 → targetConnectId / tableCode
        List<Map<String, Object>> rescatalogList = getRescatalogRecord(rescatalogRecordId);
        Map<String, Object> rescatalog = rescatalogList.get(0);
        String targetConnectId = (String) rescatalog.get("target_connect_id");
        String tableCode = (String) rescatalog.get("table_code");

        if (tableCode == null || tableCode.isEmpty()) {
            result.put("success", false);
            result.put("message", "资料集未配置 table_code，无法导入数据");
            return result;
        }

        // 2. 确保数据源已注册
        addConfigById.run(targetConnectId);

        // 3. 拿 JDBC 连接
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(targetConnectId);
        Connection connection = (Connection) connResult.get("connection");
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");

        int totalCount = 0;
        boolean oldAutoCommit = true;
        try {
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            // 4. 读取物理表列信息（名称/类型/可空/默认值/主键）
            TableMeta tableMeta = readTableMeta(connection, tableCode);

            // 5. 构造最终 INSERT 列清单：
            //    Excel 表头在前（物理表中不存在的列跳过），
            //    物理表中「非空且无默认值」但 Excel 未提供的列（如发布组件自动生成的主键 GFH_ID）自动追加并生成值
            List<String> insertCols = new ArrayList<>();
            Set<String> excelCols = new HashSet<>();
            List<String> skippedCols = new ArrayList<>();
            for (String h : headers) {
                String upper = h == null ? "" : h.trim().toUpperCase();
                if (upper.isEmpty()) continue;
                if (!tableMeta.columns.containsKey(upper)) {
                    skippedCols.add(h.trim());
                    continue;
                }
                insertCols.add(tableMeta.columns.get(upper).name);
                excelCols.add(upper);
            }
            List<ColumnInfo> autoCols = new ArrayList<>();
            for (ColumnInfo ci : tableMeta.columns.values()) {
                if (!ci.nullable && isEmpty(ci.defaultVal) && !excelCols.contains(ci.name.toUpperCase())) {
                    insertCols.add(ci.name);
                    autoCols.add(ci);
                }
            }

            // 6. 构造 INSERT
            String quote = (dbType == DatabaseType.MYSQL) ? "`" : "\"";
            String placeholders = String.join(", ", Collections.nCopies(insertCols.size(), "?"));
            StringBuilder sb = new StringBuilder("INSERT INTO ");
            sb.append(tableCode).append(" (");
            for (int i = 0; i < insertCols.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(quote).append(insertCols.get(i)).append(quote);
            }
            sb.append(") VALUES (").append(placeholders).append(")");

            String sql = sb.toString();
            int batchSize = 200;
            int currentBatch = 0;
            int affected = 0;
            long genSeq = System.currentTimeMillis() % 1000000000L;

            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                for (int r = 0; r < rows.size(); r++) {
                    List<Object> row = rows.get(r);
                    List<Object> values = new ArrayList<>(insertCols.size());
                    for (int c = 0; c < insertCols.size(); c++) {
                        String colName = insertCols.get(c);
                        Object v = null;
                        int headerIdx = indexOfIgnoreCase(headers, colName);
                        if (headerIdx >= 0) {
                            v = (headerIdx < row.size()) ? row.get(headerIdx) : null;
                            v = normalizeValue(v);
                        }
                        ColumnInfo ci = tableMeta.columns.get(colName.toUpperCase());
                        if (v == null && ci != null && !ci.nullable && isEmpty(ci.defaultVal)) {
                            // Excel 未提供或为空，且该列非空无默认值 → 自动生成
                            v = generateValue(ci, genSeq, r + 1);
                        }
                        values.add(v);
                    }
                    for (int i = 0; i < values.size(); i++) {
                        ps.setObject(i + 1, values.get(i));
                    }
                    ps.addBatch();
                    currentBatch++;
                    if (currentBatch >= batchSize) {
                        int[] batchRes = ps.executeBatch();
                        for (int c : batchRes) if (c > 0) affected += c;
                        currentBatch = 0;
                    }
                }
                if (currentBatch > 0) {
                    int[] batchRes = ps.executeBatch();
                    for (int c : batchRes) if (c > 0) affected += c;
                }
            }
            connection.commit();
            totalCount = affected;

            StringBuilder msg = new StringBuilder("成功导入 " + totalCount + " 条数据到 " + tableCode);
            if (!autoCols.isEmpty()) {
                List<String> names = new ArrayList<>();
                for (ColumnInfo ci : autoCols) names.add(ci.name);
                msg.append("；已自动生成非空列值：").append(String.join(", ", names));
            }
            if (!skippedCols.isEmpty()) {
                msg.append("；物理表不存在的列已跳过：").append(String.join(", ", skippedCols));
            }
            result.put("success", true);
            result.put("count", totalCount);
            result.put("message", msg.toString());
        } catch (SQLException e) {
            try { connection.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "导入数据失败: " + e.getMessage());
        } catch (Exception e) {
            try { connection.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "导入数据异常: " + e.getMessage());
        } finally {
            try { connection.setAutoCommit(oldAutoCommit); } catch (SQLException ignored) {}
        }
        return result;
    }

    /** 把前端传来的值规范化成 JDBC 安全的类型：
     *  - Date 对象 → java.sql.Timestamp
     *  - 数字字符串带 . → Double，否则 Long
     *  - 空串 → null
     */
    private Object normalizeValue(Object v) {
        if (v == null) return null;
        if (v instanceof Date) {
            return new java.sql.Timestamp(((Date) v).getTime());
        }
        if (v instanceof Number) return v;
        if (v instanceof String) {
            String s = ((String) v).trim();
            if (s.isEmpty()) return null;
            // 试试数字
            try {
                if (s.contains(".")) return Double.parseDouble(s);
                if (s.length() > 15) return s; // 超长数字保留字符串
                return Long.parseLong(s);
            } catch (NumberFormatException ignored) {
                return s;
            }
        }
        return v;
    }

    private List<Map<String, Object>> getRescatalogRecord(String rescatalogRecordId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.queryById");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id=" + rescatalogRecordId + "的资料集");
        }
        return resultList;
    }

    // ==================== 物理表列元信息 ====================

    /** 物理表列信息 */
    private static class ColumnInfo {
        String name;
        int jdbcType;
        int size;
        boolean nullable;
        String defaultVal;
        boolean primaryKey;
    }

    private static class TableMeta {
        /** key=列名大写 */
        final Map<String, ColumnInfo> columns = new LinkedHashMap<>();
    }

    /** 读取物理表列信息；达梦标识符默认大写，先按大写表名查，查不到再按原样查 */
    private TableMeta readTableMeta(Connection connection, String tableCode) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        TableMeta tm = new TableMeta();

        // 列信息
        boolean found = fillColumns(meta, tm, tableCode.toUpperCase());
        if (!found && !tableCode.equals(tableCode.toUpperCase())) {
            fillColumns(meta, tm, tableCode);
        }
        if (tm.columns.isEmpty()) {
            throw new SQLException("无法读取物理表 " + tableCode + " 的列信息，请确认表已发布");
        }

        // 主键列
        Set<String> pks = new HashSet<>();
        try (ResultSet rs = meta.getPrimaryKeys(null, null, tableCode.toUpperCase())) {
            while (rs.next()) {
                String col = rs.getString("COLUMN_NAME");
                if (col != null) pks.add(col.toUpperCase());
            }
        } catch (SQLException ignored) { /* 驱动不支持时忽略 */ }
        for (String pk : pks) {
            ColumnInfo ci = tm.columns.get(pk);
            if (ci != null) ci.primaryKey = true;
        }
        return tm;
    }

    private boolean fillColumns(DatabaseMetaData meta, TableMeta tm, String tableName) throws SQLException {
        try (ResultSet rs = meta.getColumns(null, null, tableName, null)) {
            boolean foundAny = false;
            while (rs.next()) {
                String name = rs.getString("COLUMN_NAME");
                if (name == null) continue;
                foundAny = true;
                ColumnInfo ci = new ColumnInfo();
                ci.name = name;
                ci.jdbcType = rs.getInt("DATA_TYPE");
                ci.size = rs.getInt("COLUMN_SIZE");
                ci.nullable = rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                ci.defaultVal = rs.getString("COLUMN_DEF");
                tm.columns.put(name.toUpperCase(), ci);
            }
            return foundAny;
        }
    }

    /** 字符串判空（达梦 COLUMN_DEF 可能返回空串） */
    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Excel 表头在 headers 中的下标（忽略大小写），找不到返回 -1 */
    private int indexOfIgnoreCase(List<String> headers, String colName) {
        for (int i = 0; i < headers.size(); i++) {
            String h = headers.get(i);
            if (h != null && h.trim().equalsIgnoreCase(colName)) return i;
        }
        return -1;
    }

    /** 为缺失的非空列生成值：数值列用序号；字符列生成「前缀_序号_时间戳」并截断到列宽 */
    private Object generateValue(ColumnInfo ci, long genSeq, int rowIdx) {
        if (ci.jdbcType == java.sql.Types.INTEGER || ci.jdbcType == java.sql.Types.BIGINT
                || ci.jdbcType == java.sql.Types.SMALLINT || ci.jdbcType == java.sql.Types.TINYINT
                || ci.jdbcType == java.sql.Types.NUMERIC || ci.jdbcType == java.sql.Types.DECIMAL
                || ci.jdbcType == java.sql.Types.FLOAT || ci.jdbcType == java.sql.Types.REAL
                || ci.jdbcType == java.sql.Types.DOUBLE) {
            return (long) rowIdx;
        }
        String prefix = ci.name.replaceAll("[^A-Za-z0-9]", "");
        if (prefix.length() > 3) prefix = prefix.substring(0, 3);
        if (prefix.isEmpty()) prefix = "IMP";
        String v = prefix + "_" + genSeq + "_" + rowIdx;
        if (ci.size > 0 && v.length() > ci.size) {
            v = v.substring(0, ci.size);
        }
        return v;
    }
}
