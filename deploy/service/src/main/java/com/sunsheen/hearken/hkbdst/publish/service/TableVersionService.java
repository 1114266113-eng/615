package com.sunsheen.hearken.hkbdst.publish.service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 表版本记录服务。
 *
 * <p>负责两件事：
 * <ul>
 *   <li>发布时记录表结构变更（字段新增/删除），并生成新的版本号；</li>
 *   <li>为「版本控制」页面提供版本列表与变更明细查询。</li>
 * </ul>
 *
 * <p>版本记录存放在系统主库（hearken.database.default）的
 * {@code BDST_TABLE_VERSION / BDST_TABLE_VERSION_CHANGE} 表。
 */
@Service
public class TableVersionService {

    private static final Logger logger = LoggerFactory.getLogger(TableVersionService.class);

    /** 新库业务主库持久化单元名（版本记录统一写新库） */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为新库数据源未配置时的回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    /** 当前版本状态 */
    public static final String STATUS_CURRENT = "当前版本";
    /** 历史版本状态 */
    public static final String STATUS_ARCHIVED = "已归档";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    private DataSource defaultDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        // 优先使用新库业务主库；未配置时回退系统主库
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT
                    + "]，请检查 hearken.database." + BIZ_PERSISTENCE_UNIT + " 配置");
        }
        return ds;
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

    /**
     * 计算指定表的下一个版本号：当前最大版本号 + 1；无历史版本时返回 1。
     */
    public int nextVersionNo(String tableCode) {
        JdbcTemplate jt = new JdbcTemplate(defaultDataSource());
        Integer max = jt.queryForObject(
                "SELECT COALESCE(MAX(VERSION_NO), 0) FROM BDST_TABLE_VERSION WHERE UPPER(TABLE_CODE) = UPPER(?)",
                Integer.class, tableCode);
        return (max == null ? 0 : max) + 1;
    }

    /**
     * 保存一次版本记录及其变更明细。
     *
     * @param rescatalogRecordId 资料集记录ID
     * @param tableCode          资料集表编码（主表名）
     * @param tableName          资料集中文名
     * @param versionNo          版本号（从 1 开始）
     * @param versionTableName   版本物理表名，如 flight_control_data_v1
     * @param changes            变更明细列表，元素含 changeType/columnName/dataType/dataLength/columnComment
     * @param publisher          发布人
     * @return 版本ID
     */
    public String saveVersion(String rescatalogRecordId, String tableCode, String tableName,
                              int versionNo, String versionTableName,
                              List<Map<String, Object>> changes, String publisher) {
        JdbcTemplate jt = new JdbcTemplate(defaultDataSource());
        String versionId = "tv" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        Timestamp now = new Timestamp(System.currentTimeMillis());
        String changeDesc = buildChangeDesc(changes);
        String operator = (publisher == null || publisher.trim().isEmpty()) ? "admin" : publisher;

        // 同一张表的历史「当前版本」改为已归档
        jt.update("UPDATE BDST_TABLE_VERSION SET PUBLISH_STATUS = ? "
                        + "WHERE UPPER(TABLE_CODE) = UPPER(?) AND PUBLISH_STATUS = ?",
                STATUS_ARCHIVED, tableCode, STATUS_CURRENT);

        jt.update("INSERT INTO BDST_TABLE_VERSION "
                        + "(VERSION_ID, RESCATALOG_RECORD_ID, TABLE_CODE, TABLE_NAME, VERSION_NO, "
                        + " VERSION_TABLE_NAME, CHANGE_DESC, CHANGE_COUNT, PUBLISH_STATUS, PUBLISHER, "
                        + " PUBLISH_TIME, CREATION_DATE) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                versionId, rescatalogRecordId, tableCode, tableName, versionNo,
                versionTableName, changeDesc, changes == null ? 0 : changes.size(),
                STATUS_CURRENT, operator, now, now);

        if (changes != null) {
            for (Map<String, Object> change : changes) {
                String changeId = "tc" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
                jt.update("INSERT INTO BDST_TABLE_VERSION_CHANGE "
                                + "(CHANGE_ID, VERSION_ID, CHANGE_TYPE, COLUMN_NAME, DATA_TYPE, "
                                + " DATA_LENGTH, COLUMN_COMMENT, CREATION_DATE) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        changeId, versionId,
                        change.get("changeType"), change.get("columnName"),
                        change.get("dataType"),
                        change.get("dataLength") == null ? null : toInt(change.get("dataLength")),
                        change.get("columnComment"), now);
            }
        }

        logger.info("表版本记录完成：table={}，版本=v{}，版本表={}，变更字段数={}",
                tableCode, versionNo, versionTableName, changes == null ? 0 : changes.size());
        return versionId;
    }

    /**
     * 查询版本列表，每个版本附带变更明细（changes）。
     *
     * @param tableCode 表编码，可为空表示查询全部
     */
    public List<Map<String, Object>> listVersions(String tableCode) {
        JdbcTemplate jt = new JdbcTemplate(defaultDataSource());
        List<Map<String, Object>> versions;
        if (tableCode == null || tableCode.trim().isEmpty()) {
            versions = jt.queryForList(
                    "SELECT * FROM BDST_TABLE_VERSION ORDER BY PUBLISH_TIME DESC, VERSION_NO DESC");
        } else {
            versions = jt.queryForList(
                    "SELECT * FROM BDST_TABLE_VERSION WHERE UPPER(TABLE_CODE) LIKE UPPER(?) "
                            + "ORDER BY PUBLISH_TIME DESC, VERSION_NO DESC",
                    "%" + tableCode.trim() + "%");
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> version : versions) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("versionId", version.get("VERSION_ID"));
            row.put("rescatalogRecordId", version.get("RESCATALOG_RECORD_ID"));
            row.put("tableCode", version.get("TABLE_CODE"));
            row.put("tableName", version.get("TABLE_NAME"));
            row.put("versionNo", version.get("VERSION_NO"));
            row.put("currentVersion", "v" + version.get("VERSION_NO"));
            row.put("versionTableName", version.get("VERSION_TABLE_NAME"));
            row.put("changeDesc", version.get("CHANGE_DESC"));
            row.put("changeCount", version.get("CHANGE_COUNT"));
            row.put("publishStatus", version.get("PUBLISH_STATUS"));
            row.put("publisher", version.get("PUBLISHER"));
            row.put("publishTime", formatTime(version.get("PUBLISH_TIME")));
            row.put("changes", listChanges(jt, (String) version.get("VERSION_ID")));
            result.add(row);
        }
        return result;
    }

    private List<Map<String, Object>> listChanges(JdbcTemplate jt, String versionId) {
        List<Map<String, Object>> changes = jt.queryForList(
                "SELECT CHANGE_TYPE, COLUMN_NAME, DATA_TYPE, DATA_LENGTH, COLUMN_COMMENT "
                        + "FROM BDST_TABLE_VERSION_CHANGE WHERE VERSION_ID = ? ORDER BY CHANGE_TYPE, COLUMN_NAME",
                versionId);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> change : changes) {
            Map<String, Object> row = new LinkedHashMap<>();
            String type = (String) change.get("CHANGE_TYPE");
            row.put("changeType", "ADD".equalsIgnoreCase(type) ? "新增字段" : "删除字段");
            row.put("changeTypeCode", type);
            row.put("columnName", change.get("COLUMN_NAME"));
            row.put("dataType", change.get("DATA_TYPE"));
            row.put("dataLength", change.get("DATA_LENGTH"));
            row.put("columnComment", change.get("COLUMN_COMMENT"));
            rows.add(row);
        }
        return rows;
    }

    private String buildChangeDesc(List<Map<String, Object>> changes) {
        if (changes == null || changes.isEmpty()) {
            return "无字段变更";
        }
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        for (Map<String, Object> change : changes) {
            String column = String.valueOf(change.get("columnName"));
            Object comment = change.get("columnComment");
            String label = (comment == null || String.valueOf(comment).trim().isEmpty())
                    ? column : column + "（" + comment + "）";
            if ("ADD".equalsIgnoreCase(String.valueOf(change.get("changeType")))) {
                added.add(label);
            } else {
                removed.add(label);
            }
        }
        StringBuilder desc = new StringBuilder();
        if (!added.isEmpty()) {
            desc.append("新增字段：").append(String.join("、", added));
        }
        if (!removed.isEmpty()) {
            if (desc.length() > 0) {
                desc.append("；");
            }
            desc.append("删除字段：").append(String.join("、", removed));
        }
        return desc.toString();
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatTime(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Timestamp) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Timestamp) value);
        }
        return String.valueOf(value);
    }
}
