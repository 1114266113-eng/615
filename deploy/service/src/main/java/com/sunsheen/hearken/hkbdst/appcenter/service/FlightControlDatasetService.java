package com.sunsheen.hearken.hkbdst.appcenter.service;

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
 * 飞控遥测数据（flight_control_data）读取服务。
 *
 * <p>表位于 ODS 库（HKBDST_ODS.FLIGHT_CONTROL_DATA），供智能洞察分析按真实表结构做模式挖掘与趋势预测。
 */
@Service
public class FlightControlDatasetService {

    private static final Logger log = LoggerFactory.getLogger(FlightControlDatasetService.class);
    private static final String SOURCE_TABLE = "FLIGHT_CONTROL_DATA";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 读取飞控遥测表全部记录（当前 1000 行），键统一转为小写 */
    public List<Map<String, Object>> loadRows() {
        JdbcTemplate jt = odsJdbc();
        List<Map<String, Object>> raw = jt.queryForList("SELECT * FROM " + SOURCE_TABLE);
        List<Map<String, Object>> rows = new ArrayList<>(raw.size());
        for (Map<String, Object> item : raw) {
            Map<String, Object> row = new LinkedHashMap<>();
            item.forEach((k, v) -> row.put(k.toLowerCase(), v));
            rows.add(row);
        }
        return rows;
    }

    /** 表结构元数据：表名、记录数、字段清单 */
    public Map<String, Object> metadata() {
        JdbcTemplate jt = odsJdbc();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("table", SOURCE_TABLE);
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM " + SOURCE_TABLE, Integer.class);
        out.put("rowCount", count == null ? 0 : count);
        List<Map<String, Object>> columns = jt.query("SELECT * FROM " + SOURCE_TABLE + " WHERE 1=0", rs -> {
            List<Map<String, Object>> list = new ArrayList<>();
            ResultSetMetaData md = rs.getMetaData();
            for (int i = 1; i <= md.getColumnCount(); i++) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("name", md.getColumnName(i).toLowerCase());
                col.put("type", md.getColumnTypeName(i));
                list.add(col);
            }
            return list;
        });
        out.put("columns", columns == null ? List.of() : columns);
        return out;
    }

    private JdbcTemplate odsJdbc() {
        for (String name : new String[]{"hkbdstods", "default", "hkbdstdw"}) {
            DataSource ds = findDataSource(dataSources.getDataSources(), name);
            if (ds == null) {
                continue;
            }
            try {
                JdbcTemplate jt = new JdbcTemplate(ds);
                jt.queryForObject("SELECT COUNT(*) FROM " + SOURCE_TABLE, Integer.class);
                return jt;
            } catch (Exception e) {
                log.debug("数据源[{}]无法读取 {}：{}", name, SOURCE_TABLE, e.getMessage());
            }
        }
        throw new IllegalStateException("未找到可用的飞控遥测数据源（" + SOURCE_TABLE + "）");
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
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
}
