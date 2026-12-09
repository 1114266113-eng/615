package com.sunsheen.hearken.hkbdst.fq.service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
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

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 飞控研制质量分析数据服务。
 *
 * <p>读取 DWS_FLIGHT_RND_QUALITY 明细供页面编排流程的规则节点计算，
 * 并读取 4 张 ADS 结果表供分析结果页组件渲染。
 */
@Service
public class FlightQualityService {

    private static final Logger log = LoggerFactory.getLogger(FlightQualityService.class);

    private static final String ODS_UNIT = "hkbdstods";
    private static final String DWS_TABLE = "DWS_FLIGHT_RND_QUALITY";
    private static final String ADS_KPI = "ADS_FQ_KPI_OVERVIEW";
    private static final String ADS_COMPARE = "ADS_FQ_PROJECT_UNIT_COMPARE";
    private static final String ADS_ANOMALY = "ADS_FQ_ANOMALY_FAULT_DIST";
    private static final String ADS_TREND = "ADS_FQ_MONTHLY_TREND_ADVICE";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 读取 DWS_FLIGHT_RND_QUALITY 全部明细行（列名保持数据库原始大写） */
    public List<Map<String, Object>> readDwsRows() {
        DataSource ds = ods();
        String table = resolveTableName(ds, DWS_TABLE);
        if (table == null) {
            throw new RuntimeException("数据源[" + ODS_UNIT + "]中不存在表：" + DWS_TABLE);
        }
        JdbcTemplate jt = new JdbcTemplate(ds);
        List<Map<String, Object>> rows = jt.query("SELECT * FROM " + quote(table), (ResultSet rs) -> {
            List<Map<String, Object>> list = new ArrayList<>();
            ResultSetMetaData md = rs.getMetaData();
            int count = md.getColumnCount();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= count; i++) {
                    row.put(md.getColumnLabel(i), rs.getObject(i));
                }
                list.add(row);
            }
            return list;
        });
        log.info("读取 {} 明细 {} 行", DWS_TABLE, rows == null ? 0 : rows.size());
        return rows == null ? new ArrayList<>() : rows;
    }

    /** 读取 4 张 ADS 结果表（键统一转小驼峰，供前端组件使用） */
    public Map<String, Object> queryAdsData() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("kpi", readTable(ADS_KPI));
        result.put("compare", readTable(ADS_COMPARE));
        result.put("anomaly", readTable(ADS_ANOMALY));
        result.put("trend", readTable(ADS_TREND));
        return result;
    }

    /** 读取单张 ADS 表，并按列名转为小驼峰键 */
    public List<Map<String, Object>> readTable(String tableCode) {
        DataSource ds = ods();
        String table = resolveTableName(ds, tableCode);
        if (table == null) {
            return new ArrayList<>();
        }
        JdbcTemplate jt = new JdbcTemplate(ds);
        List<Map<String, Object>> rows = jt.query("SELECT * FROM " + quote(table), (ResultSet rs) -> {
            List<Map<String, Object>> list = new ArrayList<>();
            ResultSetMetaData md = rs.getMetaData();
            int count = md.getColumnCount();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= count; i++) {
                    row.put(toCamel(md.getColumnLabel(i)), rs.getObject(i));
                }
                list.add(row);
            }
            return list;
        });
        return rows == null ? new ArrayList<>() : rows;
    }

    private String toCamel(String label) {
        if (label == null) {
            return "";
        }
        String upper = label.toUpperCase();
        StringBuilder sb = new StringBuilder();
        boolean nextUpper = false;
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            if (c == '_') {
                nextUpper = true;
                continue;
            }
            if (sb.length() == 0) {
                sb.append(Character.toLowerCase(c));
            } else if (nextUpper) {
                sb.append(Character.toUpperCase(c));
                nextUpper = false;
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private DataSource ods() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = all == null ? null : all.get(ODS_UNIT);
        if (ds == null && all != null) {
            for (Map.Entry<String, DataSource> entry : all.entrySet()) {
                if (entry.getKey() != null && ODS_UNIT.equalsIgnoreCase(entry.getKey().trim())) {
                    ds = entry.getValue();
                    break;
                }
            }
        }
        if (ds == null) {
            throw new RuntimeException("未找到数据源[" + ODS_UNIT + "]");
        }
        return ds;
    }

    private String resolveTableName(DataSource ds, String tableCode) {
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String currentSchema = null;
            try {
                currentSchema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    if (name == null || !name.equalsIgnoreCase(tableCode)) {
                        continue;
                    }
                    String schema = rs.getString("TABLE_SCHEM");
                    if (currentSchema != null && schema != null && !schema.equalsIgnoreCase(currentSchema)) {
                        continue;
                    }
                    return name;
                }
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("读取表 " + tableCode + " 失败：" + e.getMessage(), e);
        }
    }

    private String quote(String name) {
        return "\"" + name + "\"";
    }
}
