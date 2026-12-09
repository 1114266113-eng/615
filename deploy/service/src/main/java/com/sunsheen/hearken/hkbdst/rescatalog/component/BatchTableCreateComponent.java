package com.sunsheen.hearken.hkbdst.rescatalog.component;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;

/**
 * DM资料集管理「批量新增」画布：按画布定义在目标库批量建表，并登记为资料集与元数据。
 *
 * <p>处理步骤（每张表独立事务）：
 * <ol>
 *   <li>校验表编码/字段编码，检查目标库是否已存在同名表；</li>
 *   <li>在目标库（默认 dm8-hkbdst-ods）执行建表与注释 DDL；</li>
 *   <li>在 hkbdst_db 的 BDST_RESCATALOG、BDST_RESCATALOG_RECORD 登记资料集；</li>
 *   <li>在 BDST_METADATA 登记字段元数据；</li>
 *   <li>在 BDST_TABLE_RELATION 保存画布上设计的表间关系。</li>
 * </ol>
 * 单表失败时回滚该表已创建的物理表，不影响其他表。
 */
@Service("BatchTableCreateComponent")
@BixComponentPackage(dirname = "hkbdst/rescatalog", type = "SYSTEM")
public class BatchTableCreateComponent extends ABaseComponent {

    private static final Logger log = LoggerFactory.getLogger(BatchTableCreateComponent.class);

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    /** 默认来源库：mysql本地使用-hkbdst-dm */
    private static final String DEFAULT_SOURCE_CONNECT_ID = "10";

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @SuppressWarnings("unchecked")
    @Override
    @WebRemote
    @Component(name = "BatchTableCreateComponent", memo = "画布批量建表并登记资料集", type = "data")
    @Params({
            @ParamItem(type = "java.util.List", name = "tables", comment = "画布表定义集合"),
            @ParamItem(type = "java.util.List", name = "relations", comment = "画布表关系集合"),
            @ParamItem(type = "String", name = "category_id", comment = "资料集分类ID"),
            @ParamItem(type = "String", name = "target_connect_id", comment = "目标库连接ID，默认14"),
            @ParamItem(type = "String", name = "publisher", comment = "操作人")
    })
    @Returns({ @ReturnItem(type = "java.util.Map", name = "result", comment = "批量建表结果") })
    public Object run(Map param) {
        List<Map<String, Object>> tables = asList(param.get("tables"));
        List<Map<String, Object>> relations = asList(param.get("relations"));
        if (tables == null || tables.isEmpty()) {
            throw new RuntimeException("请先在画布中添加数据表");
        }
        String categoryId = str(param.get("category_id"));
        if (categoryId == null || categoryId.isEmpty() || "C".equalsIgnoreCase(categoryId)) {
            categoryId = "00";
        }
        String targetConnectId = str(param.get("target_connect_id"));
        if (targetConnectId == null || targetConnectId.isEmpty()) {
            throw new RuntimeException("请选择目标库（数据源连接）");
        }
        String publisher = str(param.get("publisher"));
        if (publisher == null || publisher.isEmpty()) {
            publisher = "admin";
        }

        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(targetConnectId);
        Connection connection = (Connection) connResult.get("connection");
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");
        if (connection == null) {
            throw new RuntimeException("未获取到目标库连接：" + targetConnectId);
        }

        List<Map<String, Object>> success = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        Set<String> successTables = new LinkedHashSet<>();
        JdbcTemplate jdbc = jdbc();
        // 列表查询按分类关联表 INNER JOIN 展示，必须落到一个真实存在的资料集分类
        String effectiveCategoryId = resolveCategoryId(jdbc, categoryId);

        try {
            for (Map<String, Object> table : tables) {
                String tableCode = str(table.get("code"));
                String tableName = str(table.get("name"));
                String memo = str(table.get("comment"));
                List<Map<String, Object>> fields = asList(table.get("fields"));
                try {
                    validateTable(tableCode, fields);
                    // 已存在同名资料集或物理表时按覆盖处理：先清理旧登记与旧表，再重新创建
                    boolean overwrite = existingDataset(jdbc, tableCode);
                    if (overwrite) {
                        removeDataset(jdbc, tableCode);
                    }
                    Map<String, Object> detail = DatabaseUtil.getTableDetail(
                            connection, dbType, str(connResult.get("db_username")), tableCode);
                    if (detail != null) {
                        DatabaseUtil.dropTable(connection, tableCode, dbType);
                    }
                    createPhysicalTable(connection, dbType, tableCode, tableName, fields);
                    registerDataset(jdbc, effectiveCategoryId, tableCode, tableName, memo, fields, publisher,
                            targetConnectId);
                    successTables.add(tableCode.toLowerCase());
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("code", tableCode);
                    item.put("name", tableName);
                    item.put("fieldCount", fields.size());
                    item.put("overwrite", overwrite);
                    success.add(item);
                    log.info("画布批量建表成功：{}（{} 个字段，覆盖={}）", tableCode, fields.size(), overwrite);
                } catch (Exception e) {
                    log.warn("画布批量建表失败：{} - {}", tableCode, e.getMessage());
                    // 建表后登记失败时补偿删除物理表
                    try {
                        if (DatabaseUtil.getTableDetail(connection, dbType,
                                str(connResult.get("db_username")), tableCode) != null
                                && !existingDataset(jdbc, tableCode)) {
                            DatabaseUtil.dropTable(connection, tableCode, dbType);
                        }
                    } catch (Exception ignore) {
                        log.warn("补偿删除表失败：{}", tableCode);
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("code", tableCode);
                    item.put("message", e.getMessage());
                    errors.add(item);
                }
            }
            saveRelations(jdbc, relations, successTables, publisher);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (Exception ignore) {
                // ignore
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("errors", errors);
        result.put("createdTables", success.size());
        result.put("failedTables", errors.size());
        return result;
    }

    private void validateTable(String tableCode, List<Map<String, Object>> fields) {
        if (tableCode == null || !tableCode.matches("^[a-zA-Z_][a-zA-Z0-9_]{0,63}$")) {
            throw new RuntimeException("表编码不合法：" + tableCode);
        }
        if (fields == null || fields.isEmpty()) {
            throw new RuntimeException("数据表 " + tableCode + " 至少需要一个字段");
        }
        Set<String> names = new LinkedHashSet<>();
        boolean hasPk = false;
        for (Map<String, Object> field : fields) {
            String name = str(field.get("name"));
            if (name == null || !name.matches("^[a-zA-Z_][a-zA-Z0-9_]{0,63}$")) {
                throw new RuntimeException("字段编码不合法：" + name);
            }
            if (!names.add(name.toLowerCase())) {
                throw new RuntimeException("字段编码重复：" + name);
            }
            if (Boolean.TRUE.equals(field.get("pk"))) {
                hasPk = true;
            }
        }
        if (!hasPk) {
            throw new RuntimeException("数据表 " + tableCode + " 需要设置主键字段");
        }
    }

    /** 在目标库创建物理表：字段、主键约束、表/字段注释（按目标库类型生成 DDL） */
    private void createPhysicalTable(Connection connection, DatabaseType dbType, String tableCode,
                                     String tableName, List<Map<String, Object>> fields) throws Exception {
        List<String> sqls = new ArrayList<>();
        boolean mySql = dbType == DatabaseType.MYSQL;
        boolean commentOn = dbType == DatabaseType.DM8 || dbType == DatabaseType.ORACLE
                || dbType == DatabaseType.POSTGRESQL || dbType == DatabaseType.KINGBASE;
        if (!mySql && !commentOn) {
            throw new RuntimeException("目标库类型暂不支持批量建表：" + dbType);
        }

        StringBuilder columns = new StringBuilder();
        List<String> pkColumns = new ArrayList<>();
        List<String> commentSqls = new ArrayList<>();
        for (Map<String, Object> field : fields) {
            String name = str(field.get("name"));
            String type = str(field.get("type"));
            String length = str(field.get("length"));
            String scale = str(field.get("scale"));
            String comment = str(field.get("comment"));
            boolean notNull = Boolean.TRUE.equals(field.get("notNull"))
                    || Boolean.TRUE.equals(field.get("pk"));
            if (columns.length() > 0) {
                columns.append(", ");
            }
            columns.append(mySql ? "`" + name + "`" : name)
                    .append(" ").append(toSqlType(type, length, scale, dbType));
            if (notNull) {
                columns.append(" NOT NULL");
            }
            if (mySql && comment != null && !comment.isEmpty()) {
                columns.append(" COMMENT '").append(escape(comment)).append("'");
            }
            if (Boolean.TRUE.equals(field.get("pk"))) {
                pkColumns.add(mySql ? "`" + name + "`" : name);
            }
            if (commentOn && comment != null && !comment.isEmpty()) {
                commentSqls.add("COMMENT ON COLUMN " + tableCode + "." + name
                        + " IS '" + escape(comment) + "'");
            }
        }
        if (!pkColumns.isEmpty()) {
            if (mySql) {
                columns.append(", PRIMARY KEY (").append(String.join(", ", pkColumns)).append(")");
            } else {
                columns.append(", CONSTRAINT PK_").append(tableCode).append(" PRIMARY KEY (")
                        .append(String.join(", ", pkColumns)).append(")");
            }
        }

        String createSql = "CREATE TABLE " + (mySql ? "`" + tableCode + "`" : tableCode)
                + " (" + columns + ")";
        if (mySql) {
            createSql += " ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
            if (tableName != null && !tableName.isEmpty()) {
                createSql += " COMMENT='" + escape(tableName) + "'";
            }
        }
        sqls.add(createSql);
        if (commentOn && tableName != null && !tableName.isEmpty()) {
            sqls.add("COMMENT ON TABLE " + tableCode + " IS '" + escape(tableName) + "'");
        }
        sqls.addAll(commentSqls);

        Statement statement = connection.createStatement();
        try {
            for (String sql : sqls) {
                statement.execute(sql);
            }
        } finally {
            statement.close();
        }
    }

    /** 校验分类是否存在；不存在时回退到第一个可用分类，保证资料集能在列表中展示 */
    private String resolveCategoryId(JdbcTemplate jdbc, String categoryId) {
        if (categoryId != null && !categoryId.isEmpty()) {
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM BDST_RESCATALOG_TYPE WHERE ID = ?", Integer.class, categoryId);
            if (count != null && count > 0) {
                return categoryId;
            }
        }
        List<String> ids = jdbc.queryForList(
                "SELECT ID FROM BDST_RESCATALOG_TYPE WHERE BELONGTO = 'C' ORDER BY GRADE, SEQUENCE",
                String.class);
        if (ids.isEmpty()) {
            ids = jdbc.queryForList(
                    "SELECT ID FROM BDST_RESCATALOG_TYPE ORDER BY GRADE, SEQUENCE", String.class);
        }
        if (ids.isEmpty()) {
            throw new RuntimeException("未找到可用的资料集分类，请先在资料集分类中创建分类");
        }
        return ids.get(0);
    }

    /** 登记资料集主表、资料集记录、分类关联、字段元数据 */
    private void registerDataset(JdbcTemplate jdbc, String categoryId, String tableCode, String tableName,
                                 String memo, List<Map<String, Object>> fields, String publisher,
                                 String targetConnectId) {
        String recordId = UUID.randomUUID().toString().replace("-", "");
        Timestamp now = new Timestamp(System.currentTimeMillis());
        String displayName = (tableName == null || tableName.isEmpty()) ? tableCode : tableName;

        jdbc.update("INSERT INTO BDST_RESCATALOG (RESCATALOG_ID, RESCATALOG_CODE, RESCATALOG_NAME, "
                        + "RESCATALOG_EN, TABLE_CODE, TABLE_NAME, RESCATALOG_TYPE, RESCATALOG_STATE, VERSION, "
                        + "MEMO, APPLY, PAGE_VIEWS, COLLECTS, SOURCE_CONNECT_ID, TARGET_CONNECT_ID, "
                        + "CREATED_USER_ID, CREATED_USER_NAME, CREATION_DATE, LAST_UPDATED_USER_ID, "
                        + "LAST_UPDATED_USER_NAME, LAST_UPDATED_DATE, LAST_UPDATED_IP) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, '20', '1', ?, 0, 0, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                recordId, tableCode, displayName, tableCode, tableCode, displayName, "00", memo,
                DEFAULT_SOURCE_CONNECT_ID, targetConnectId, publisher, publisher, now,
                publisher, publisher, now, "127.0.0.1");

        jdbc.update("INSERT INTO BDST_RESCATALOG_RECORD (RESCATALOG_RECORD_ID, RESCATALOG_CODE, "
                        + "RESCATALOG_NAME, RESCATALOG_EN, TABLE_CODE, TABLE_NAME, RESCATALOG_TYPE, "
                        + "RESCATALOG_STATE, VERSION, MEMO, APPLY, PAGE_VIEWS, COLLECTS, SOURCE_CONNECT_ID, "
                        + "TARGET_CONNECT_ID, CREATETABLE, CREATED_USER_ID, CREATED_USER_NAME, CREATION_DATE, "
                        + "LAST_UPDATED_USER_ID, LAST_UPDATED_USER_NAME, LAST_UPDATED_DATE, LAST_UPDATED_IP) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, '20', '1', ?, 0, 0, 0, ?, ?, 1, ?, ?, ?, ?, ?, ?, ?)",
                recordId, tableCode, displayName, tableCode, tableCode, displayName, categoryId, memo,
                DEFAULT_SOURCE_CONNECT_ID, targetConnectId, publisher, publisher, now,
                publisher, publisher, now, "127.0.0.1");

        // 资料集列表使用 INNER JOIN bdst_catalog_type_rel，缺少分类关联会导致新资料集不显示
        jdbc.update("INSERT INTO BDST_CATALOG_TYPE_REL (REL_ID, RESCATALOG_TYPE_ID, RESCATALOG_ID, "
                        + "RESCATALOG_NAME, CREATED_USER_ID, CREATED_USER_NAME, CREATION_DATE) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID().toString().replace("-", ""), categoryId, recordId, displayName,
                publisher, publisher, now);

        int seq = 1;
        for (Map<String, Object> field : fields) {
            String name = str(field.get("name"));
            String nameCn = str(field.get("nameCn"));
            String type = str(field.get("type"));
            String length = str(field.get("length"));
            String scale = str(field.get("scale"));
            String comment = str(field.get("comment"));
            String metadataName = (nameCn == null || nameCn.isEmpty())
                    ? (comment == null || comment.isEmpty() ? name : comment) : nameCn;
            String metadataId = "meta" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            jdbc.update("INSERT INTO BDST_METADATA (METADATA_ID, METADATA_STATE, METADATA_CODE, "
                            + "METADATA_NAME, METADATA_NAME_EN, NAME_ITEM, DATA_TYPE, DATA_LENGTH, DATA_SCALE, "
                            + "METADATA_SEQ, METADATA_MEMO, SOURCE_TABLE, METADATA_TYPE_ID, CREATED_USER_ID, "
                            + "CREATED_USER_NAME, CREATION_DATE, LAST_UPDATED_USER_ID, LAST_UPDATED_USER_NAME, "
                            + "LAST_UPDATED_DATE, LAST_UPDATED_IP, IS_DEL) "
                            + "VALUES (?, '20', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                    metadataId, name, metadataName, name, name, type, toInteger(length), toInteger(scale),
                    seq, comment,
                    tableCode.toUpperCase(), tableCode.toLowerCase() + "_" + safeUpper(type),
                    publisher, publisher, now, publisher, publisher, now, "127.0.0.1");
            // 资料集-字段关联：资料集详情弹窗的「已选元数据」与发布建表都依赖这张关联表
            jdbc.update("INSERT INTO BDST_CATALOG_METADATA_REL_RECORD (RESCATALOG_ID, METADATA_ID, "
                            + "METADATA_SEQ, CREATED_USER_ID, CREATED_USER_NAME, CREATION_DATE, DATA_TYPE, "
                            + "DATA_LENGTH, DATA_STATE) VALUES (?, ?, ?, ?, ?, ?, ?, ?, '20')",
                    recordId, metadataId, seq, publisher, publisher, now, type, length);
            // 查看数据/通用数据浏览按 BDST_CATALOG_METADATA_REL 取列名，需保持两张关联表同步
            jdbc.update("INSERT INTO BDST_CATALOG_METADATA_REL (RESCATALOG_ID, METADATA_ID, "
                            + "METADATA_SEQ, CREATED_USER_ID, CREATED_USER_NAME, CREATION_DATE, DATA_TYPE, "
                            + "DATA_LENGTH, DATA_STATE) VALUES (?, ?, ?, ?, ?, ?, ?, ?, '20')",
                    recordId, metadataId, seq, publisher, publisher, now, type, length);
            seq++;
        }
    }

    /** 保存画布设计的表间关系（只保留两端都建表成功的） */
    private void saveRelations(JdbcTemplate jdbc, List<Map<String, Object>> relations,
                               Set<String> successTables, String publisher) {
        if (relations == null || relations.isEmpty()) {
            return;
        }
        Timestamp now = new Timestamp(System.currentTimeMillis());
        for (Map<String, Object> relation : relations) {
            String sourceTable = str(relation.get("fromTable"));
            String targetTable = str(relation.get("toTable"));
            if (sourceTable == null || targetTable == null
                    || !successTables.contains(sourceTable.toLowerCase())
                    || !successTables.contains(targetTable.toLowerCase())) {
                continue;
            }
            jdbc.update("INSERT INTO BDST_TABLE_RELATION (RELATION_ID, SOURCE_TABLE, SOURCE_FIELD, "
                            + "TARGET_TABLE, TARGET_FIELD, RELATION_TYPE, MEMO, CREATED_USER_ID, "
                            + "CREATED_USER_NAME, CREATION_DATE) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID().toString().replace("-", ""),
                    sourceTable, str(relation.get("fromField")), targetTable, str(relation.get("toField")),
                    "one-to-many", "画布设计关系", publisher, publisher, now);
        }
    }

    private boolean existingDataset(JdbcTemplate jdbc, String tableCode) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM BDST_RESCATALOG_RECORD WHERE UPPER(RESCATALOG_CODE) = ?",
                Integer.class, tableCode.toUpperCase());
        return count != null && count > 0;
    }

    /** 覆盖建表前清理旧的资料集登记、字段元数据与表关系 */
    private void removeDataset(JdbcTemplate jdbc, String tableCode) {
        String code = tableCode.toUpperCase();
        Set<String> ids = new LinkedHashSet<>();
        ids.addAll(jdbc.queryForList(
                "SELECT RESCATALOG_RECORD_ID FROM BDST_RESCATALOG_RECORD WHERE UPPER(RESCATALOG_CODE) = ?",
                String.class, code));
        ids.addAll(jdbc.queryForList(
                "SELECT RESCATALOG_ID FROM BDST_RESCATALOG "
                        + "WHERE UPPER(RESCATALOG_CODE) = ? OR UPPER(TABLE_CODE) = ?",
                String.class, code, code));
        for (String id : ids) {
            jdbc.update("DELETE FROM BDST_CATALOG_METADATA_REL_RECORD WHERE RESCATALOG_ID = ?", id);
            jdbc.update("DELETE FROM BDST_CATALOG_METADATA_REL WHERE RESCATALOG_ID = ?", id);
            jdbc.update("DELETE FROM BDST_CATALOG_TYPE_REL WHERE RESCATALOG_ID = ?", id);
            jdbc.update("DELETE FROM BDST_RESCATALOG_RECORD WHERE RESCATALOG_RECORD_ID = ?", id);
            jdbc.update("DELETE FROM BDST_RESCATALOG WHERE RESCATALOG_ID = ?", id);
        }
        jdbc.update("DELETE FROM BDST_METADATA WHERE UPPER(SOURCE_TABLE) = ?", code);
        jdbc.update("DELETE FROM BDST_TABLE_RELATION "
                + "WHERE UPPER(SOURCE_TABLE) = ? OR UPPER(TARGET_TABLE) = ?", code, code);
        log.info("覆盖建表：已清理旧资料集登记 {}", tableCode);
    }

    /** 前端类型 → 目标库字段类型 */
    private String toSqlType(String type, String length, String scale, DatabaseType dbType) {
        String t = type == null ? "" : type.toLowerCase();
        int len = parseInt(length, 0);
        int sc = parseInt(scale, 0);
        boolean mySql = dbType == DatabaseType.MYSQL;
        boolean postgres = dbType == DatabaseType.POSTGRESQL || dbType == DatabaseType.KINGBASE;
        switch (t) {
            case "varchar":
                return "VARCHAR(" + (len > 0 ? Math.min(len, 8000) : 255) + ")";
            case "char":
                return "CHAR(" + (len > 0 ? Math.min(len, 2000) : 1) + ")";
            case "int":
            case "integer":
                return "INTEGER";
            case "bigint":
                return "BIGINT";
            case "smallint":
                return "SMALLINT";
            case "decimal":
            case "numeric":
                return "DECIMAL(" + (len > 0 ? Math.min(len, 38) : 18) + "," + (sc > 0 ? Math.min(sc, 18) : 0) + ")";
            case "date":
                return "DATE";
            case "datetime":
            case "timestamp":
                return mySql ? "DATETIME" : "TIMESTAMP";
            case "text":
            case "clob":
                if (mySql || postgres) {
                    return "TEXT";
                }
                return "CLOB";
            case "boolean":
                if (postgres) {
                    return "BOOLEAN";
                }
                return mySql ? "TINYINT(1)" : "CHAR(1)";
            case "double":
                return mySql ? "DOUBLE" : "DOUBLE PRECISION";
            case "float":
                return postgres ? "REAL" : "FLOAT";
            default:
                return "VARCHAR(255)";
        }
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return value == null || value.isEmpty() ? defaultValue : Integer.parseInt(value.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /** 字符串长度/精度转 Integer，空值返回 null（元数据表对应列为可空整数） */
    private Integer toInteger(String value) {
        try {
            return value == null || value.isEmpty() ? null : Integer.valueOf(value.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("'", "''");
    }

    private String safeUpper(String value) {
        return value == null ? "VARCHAR" : value.toUpperCase();
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asList(Object value) {
        if (value instanceof List) {
            return (List<Map<String, Object>>) value;
        }
        return null;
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
