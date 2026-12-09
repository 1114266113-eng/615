package com.sunsheen.hearken.hkbdst.rescatalog.component;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * DM资料集管理「批量新增」画布的版本历史。
 *
 * <p>按 action 分发：
 * <ul>
 *   <li>save：保存当前画布快照（表、字段、位置、关系）</li>
 *   <li>list：版本列表（时间倒序）</li>
 *   <li>detail：读取指定版本快照，供回退画布</li>
 *   <li>update：修改版本说明</li>
 * </ul>
 * 快照存储在业务主库 hkbdst_db 的 BDST_TABLE_DESIGN_VERSION 表。
 */
@Service("BatchTableVersionComponent")
@BixComponentPackage(dirname = "hkbdst/rescatalog", type = "SYSTEM")
public class BatchTableVersionComponent extends ABaseComponent {

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Override
    @WebRemote
    @Component(name = "BatchTableVersionComponent", memo = "批量新增画布版本历史：保存/列表/详情/备注", type = "data")
    @Params({
            @ParamItem(type = "String", name = "action", comment = "操作：save / list / detail / update"),
            @ParamItem(type = "String", name = "schema_json", comment = "画布快照JSON"),
            @ParamItem(type = "String", name = "description", comment = "版本说明"),
            @ParamItem(type = "Integer", name = "table_count", comment = "快照中的表数量"),
            @ParamItem(type = "String", name = "publisher", comment = "操作人"),
            @ParamItem(type = "String", name = "version_id", comment = "版本ID")
    })
    @Returns({ @ReturnItem(type = "java.util.Map", name = "result", comment = "版本操作结果") })
    public Object run(Map param) {
        String action = str(param.get("action"));
        if (action == null || action.isEmpty()) {
            action = "list";
        }
        JdbcTemplate jdbc = jdbc();
        switch (action.toLowerCase()) {
            case "save":
                return save(jdbc, param);
            case "list":
                return list(jdbc);
            case "detail":
                return detail(jdbc, param);
            case "update":
                return update(jdbc, param);
            default:
                throw new RuntimeException("不支持的操作：" + action);
        }
    }

    private Object save(JdbcTemplate jdbc, Map param) {
        String schemaJson = str(param.get("schema_json"));
        if (schemaJson == null || schemaJson.isEmpty()) {
            throw new RuntimeException("画布快照不能为空");
        }
        String publisher = str(param.get("publisher"));
        if (publisher == null || publisher.isEmpty()) {
            publisher = "admin";
        }
        String description = str(param.get("description"));
        if (description != null && description.length() > 1000) {
            description = description.substring(0, 1000);
        }
        int tableCount = parseInt(param.get("table_count"));
        String versionId = UUID.randomUUID().toString().replace("-", "");
        Timestamp now = new Timestamp(System.currentTimeMillis());
        jdbc.update("INSERT INTO BDST_TABLE_DESIGN_VERSION (VERSION_ID, DESIGN_NAME, SCHEMA_JSON, "
                        + "TABLE_COUNT, DESCRIPTION, CREATED_BY, CREATION_DATE) VALUES (?, ?, ?, ?, ?, ?, ?)",
                versionId, "批量新增画布", schemaJson, tableCount, description, publisher, now);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("version_id", versionId);
        result.put("table_count", tableCount);
        result.put("description", description);
        result.put("created_by", publisher);
        result.put("creation_date", now.toString());
        return result;
    }

    private Object list(JdbcTemplate jdbc) {
        return jdbc.query("SELECT VERSION_ID, DESIGN_NAME, TABLE_COUNT, DESCRIPTION, CREATED_BY, "
                        + "CREATION_DATE FROM BDST_TABLE_DESIGN_VERSION ORDER BY CREATION_DATE DESC",
                (rs, rowNum) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("version_id", rs.getString("VERSION_ID"));
                    item.put("design_name", rs.getString("DESIGN_NAME"));
                    item.put("table_count", rs.getInt("TABLE_COUNT"));
                    item.put("description", rs.getString("DESCRIPTION"));
                    item.put("created_by", rs.getString("CREATED_BY"));
                    Timestamp ts = rs.getTimestamp("CREATION_DATE");
                    item.put("creation_date", ts == null ? null : ts.toString());
                    return item;
                });
    }

    private Object detail(JdbcTemplate jdbc, Map param) {
        String versionId = str(param.get("version_id"));
        if (versionId == null || versionId.isEmpty()) {
            throw new RuntimeException("version_id不能为空");
        }
        List<Map<String, Object>> rows = jdbc.query(
                "SELECT VERSION_ID, DESIGN_NAME, SCHEMA_JSON, TABLE_COUNT, DESCRIPTION, CREATED_BY, "
                        + "CREATION_DATE FROM BDST_TABLE_DESIGN_VERSION WHERE VERSION_ID = ?",
                (rs, rowNum) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("version_id", rs.getString("VERSION_ID"));
                    item.put("design_name", rs.getString("DESIGN_NAME"));
                    item.put("schema_json", rs.getString("SCHEMA_JSON"));
                    item.put("table_count", rs.getInt("TABLE_COUNT"));
                    item.put("description", rs.getString("DESCRIPTION"));
                    item.put("created_by", rs.getString("CREATED_BY"));
                    Timestamp ts = rs.getTimestamp("CREATION_DATE");
                    item.put("creation_date", ts == null ? null : ts.toString());
                    return item;
                },
                versionId);
        if (rows.isEmpty()) {
            throw new RuntimeException("版本不存在：" + versionId);
        }
        return rows.get(0);
    }

    private Object update(JdbcTemplate jdbc, Map param) {
        String versionId = str(param.get("version_id"));
        if (versionId == null || versionId.isEmpty()) {
            throw new RuntimeException("version_id不能为空");
        }
        String description = str(param.get("description"));
        if (description != null && description.length() > 1000) {
            description = description.substring(0, 1000);
        }
        int updated = jdbc.update(
                "UPDATE BDST_TABLE_DESIGN_VERSION SET DESCRIPTION = ? WHERE VERSION_ID = ?",
                description, versionId);
        if (updated == 0) {
            throw new RuntimeException("版本不存在：" + versionId);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("version_id", versionId);
        result.put("description", description);
        return result;
    }

    private int parseInt(Object value) {
        try {
            return value == null || String.valueOf(value).trim().isEmpty()
                    ? 0 : Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }

    private JdbcTemplate jdbc() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return new JdbcTemplate(ds);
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
