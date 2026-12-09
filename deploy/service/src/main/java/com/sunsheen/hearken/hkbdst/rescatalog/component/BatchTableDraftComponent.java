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
 * DM资料集管理「批量新增」画布的按分类暂存。
 *
 * <p>按 action 分发：
 * <ul>
 *   <li>save：按资料集分类保存/覆盖画布快照与 E-R 图（er_image 不传则保留原图）</li>
 *   <li>get：按资料集分类读取暂存，返回画布快照与 E-R 图</li>
 * </ul>
 * 数据存储在业务主库 hkbdst_db 的 BDST_TABLE_DESIGN_DRAFT 表，一个分类一条。
 */
@Service("BatchTableDraftComponent")
@BixComponentPackage(dirname = "hkbdst/rescatalog", type = "SYSTEM")
public class BatchTableDraftComponent extends ABaseComponent {

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Override
    @WebRemote
    @Component(name = "BatchTableDraftComponent", memo = "批量新增画布暂存：按资料集分类保存/读取画布与E-R图", type = "data")
    @Params({
            @ParamItem(type = "String", name = "action", comment = "操作：save / get"),
            @ParamItem(type = "String", name = "category_id", comment = "资料集分类ID"),
            @ParamItem(type = "String", name = "category_name", comment = "资料集分类名称"),
            @ParamItem(type = "String", name = "schema_json", comment = "画布快照JSON"),
            @ParamItem(type = "String", name = "er_image", comment = "E-R图base64 Data URL；不传则保留原图"),
            @ParamItem(type = "Integer", name = "table_count", comment = "表数量"),
            @ParamItem(type = "String", name = "publisher", comment = "暂存人")
    })
    @Returns({ @ReturnItem(type = "java.util.Map", name = "result", comment = "暂存结果") })
    public Object run(Map param) {
        String action = str(param.get("action"));
        if (action == null || action.isEmpty()) {
            action = "get";
        }
        JdbcTemplate jdbc = jdbc();
        switch (action.toLowerCase()) {
            case "save":
                return save(jdbc, param);
            case "get":
                return get(jdbc, param);
            default:
                throw new RuntimeException("不支持的操作：" + action);
        }
    }

    private Object save(JdbcTemplate jdbc, Map param) {
        String categoryId = str(param.get("category_id"));
        if (categoryId == null || categoryId.isEmpty()) {
            throw new RuntimeException("category_id不能为空");
        }
        String schemaJson = str(param.get("schema_json"));
        if (schemaJson == null || schemaJson.isEmpty()) {
            schemaJson = "{}";
        }
        String categoryName = str(param.get("category_name"));
        String publisher = str(param.get("publisher"));
        if (publisher == null || publisher.isEmpty()) {
            publisher = "admin";
        }
        int tableCount = parseInt(param.get("table_count"));
        boolean hasErImage = param.containsKey("er_image");
        String erImage = hasErImage ? str(param.get("er_image")) : null;
        Timestamp now = new Timestamp(System.currentTimeMillis());

        List<String> draftIds = jdbc.queryForList(
                "SELECT DRAFT_ID FROM BDST_TABLE_DESIGN_DRAFT WHERE CATEGORY_ID = ?",
                String.class, categoryId);
        if (draftIds.isEmpty()) {
            jdbc.update("INSERT INTO BDST_TABLE_DESIGN_DRAFT (DRAFT_ID, CATEGORY_ID, CATEGORY_NAME, "
                            + "SCHEMA_JSON, ER_IMAGE, TABLE_COUNT, UPDATED_BY, UPDATED_DATE) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID().toString().replace("-", ""), categoryId, categoryName,
                    schemaJson, erImage, tableCount, publisher, now);
        } else if (hasErImage) {
            jdbc.update("UPDATE BDST_TABLE_DESIGN_DRAFT SET CATEGORY_NAME = ?, SCHEMA_JSON = ?, "
                            + "ER_IMAGE = ?, TABLE_COUNT = ?, UPDATED_BY = ?, UPDATED_DATE = ? "
                            + "WHERE CATEGORY_ID = ?",
                    categoryName, schemaJson, erImage, tableCount, publisher, now, categoryId);
        } else {
            jdbc.update("UPDATE BDST_TABLE_DESIGN_DRAFT SET CATEGORY_NAME = ?, SCHEMA_JSON = ?, "
                            + "TABLE_COUNT = ?, UPDATED_BY = ?, UPDATED_DATE = ? "
                            + "WHERE CATEGORY_ID = ?",
                    categoryName, schemaJson, tableCount, publisher, now, categoryId);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("category_id", categoryId);
        result.put("table_count", tableCount);
        result.put("has_er_image", hasErImage);
        result.put("updated_by", publisher);
        result.put("updated_date", now.toString());
        return result;
    }

    private Object get(JdbcTemplate jdbc, Map param) {
        String categoryId = str(param.get("category_id"));
        if (categoryId == null || categoryId.isEmpty()) {
            throw new RuntimeException("category_id不能为空");
        }
        List<Map<String, Object>> rows = jdbc.query(
                "SELECT DRAFT_ID, CATEGORY_ID, CATEGORY_NAME, SCHEMA_JSON, ER_IMAGE, TABLE_COUNT, "
                        + "UPDATED_BY, UPDATED_DATE FROM BDST_TABLE_DESIGN_DRAFT WHERE CATEGORY_ID = ?",
                (rs, rowNum) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("draft_id", rs.getString("DRAFT_ID"));
                    item.put("category_id", rs.getString("CATEGORY_ID"));
                    item.put("category_name", rs.getString("CATEGORY_NAME"));
                    item.put("schema_json", rs.getString("SCHEMA_JSON"));
                    item.put("er_image", rs.getString("ER_IMAGE"));
                    item.put("table_count", rs.getInt("TABLE_COUNT"));
                    item.put("updated_by", rs.getString("UPDATED_BY"));
                    Timestamp ts = rs.getTimestamp("UPDATED_DATE");
                    item.put("updated_date", ts == null ? null : ts.toString());
                    return item;
                },
                categoryId);
        if (rows.isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        return rows.get(0);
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
