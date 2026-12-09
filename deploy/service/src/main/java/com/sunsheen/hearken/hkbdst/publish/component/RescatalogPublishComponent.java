package com.sunsheen.hearken.hkbdst.publish.component;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.ddl.DDLResult;
import com.sunsheen.hearken.hkbdst.common.db.ddl.JdialectsDDLGenerator;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.hearken.hkbdst.publish.service.TableOperationLogService;
import com.sunsheen.hearken.hkbdst.publish.service.TableVersionService;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集发布构件
 * 根据rescatalog_record_id从bdst_rescatalog_record表获取资料集数据
 */
@Service("RescatalogPublishComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class RescatalogPublishComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("UpdatePublishStateComponent")
    IDataPort updatePublishState;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Autowired
    private TableVersionService tableVersionService;

    @Autowired
    private TableOperationLogService tableOperationLogService;

    @Override
    @WebRemote
    @Component(name = "RescatalogPublishComponent", memo = "资料集发布，根据rescatalog_record_id获取资料集数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_record_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalogRecordId = (String) param.get("rescatalog_record_id");
        
        if (rescatalogRecordId == null || rescatalogRecordId.isEmpty()) {
            throw new RuntimeException("rescatalog_record_id不能为空");
        }
        // 获取资料集数据
        List<Map<String, Object>> rescatalogRecordList = getRescatalogRecord(rescatalogRecordId);
        // 返回第一条记录（应该是唯一的）
        Map<String, Object> rescatalogRecord = rescatalogRecordList.get(0);
        
        
        String targetConnectId = (String) rescatalogRecord.get("target_connect_id");
        String tableCode = (String) rescatalogRecord.get("table_code");
        String tableName = (String) rescatalogRecord.get("table_name");
        
        // 是否创建物理表：未配置时默认创建（DM 资料集发布需按所选元数据建表）
        Object createtableObj = rescatalogRecord.get("createtable");
        String createtable = createtableObj == null || createtableObj.toString().trim().isEmpty()
                ? "1" : createtableObj.toString().trim();
        Object publisherObj = param.get("publisher");
        String publisher = publisherObj == null ? null : publisherObj.toString();
        if(createtable.equals("0")){
            // 不创建表
            updatePublishState.run(rescatalogRecordId);
            return "发布成功";
        }
        boolean tableCreated = false;
        // 获取目标数据库连接
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(targetConnectId);
        Connection connection = (Connection) connResult.get("connection");
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");
        try {
            String dbUsername = (String) connResult.get("db_username");
            Map<String, Object> tableDetail = DatabaseUtil.getTableDetail(connection, dbType, dbUsername, tableCode);
            if (tableDetail != null) {
                // 表已存在：增量同步列结构，让物理表与元数据保持一致（新增/移除的字段自动加列/删列）
                List<Map<String, Object>> metadataRelList = getMetadataRel(rescatalogRecordId);
                // 发布组件硬编码的采集配置字段也纳入期望列，避免被当作多余列删除
                metadataRelList.add(Map.of("name_item", "bdst_in_config_id", "metadata_code", "bdst_in_config_id",
                        "data_type", "varchar", "data_length", "64", "metadata_name", "采集配置表id"));
                List<Map<String, Object>> changes =
                        syncTableColumns(connection, dbType, tableCode, tableDetail, metadataRelList);
                // 逐条记录字段新增/删除操作日志
                for (Map<String, Object> change : changes) {
                    boolean isAdd = "ADD".equalsIgnoreCase(String.valueOf(change.get("changeType")));
                    String columnName = String.valueOf(change.get("columnName"));
                    Object comment = change.get("columnComment");
                    String columnLabel = (comment == null || String.valueOf(comment).trim().isEmpty())
                            ? columnName : columnName + "（" + comment + "）";
                    tableOperationLogService.record(rescatalogRecordId, tableCode, tableName,
                            isAdd ? TableOperationLogService.OP_ADD_COLUMN
                                    : TableOperationLogService.OP_DROP_COLUMN,
                            (isAdd ? "新增字段 " : "删除字段 ") + columnLabel
                                    + "，类型 " + change.get("dataType")
                                    + (change.get("dataLength") == null ? "" : "(" + change.get("dataLength") + ")"),
                            columnName, publisher, targetConnectId);
                }
                // 有字段新增/删除时：生成新版本快照表（v1、v2…）并迁移数据，同时记录变更
                if (!changes.isEmpty()) {
                    int versionNo = tableVersionService.nextVersionNo(tableCode);
                    String versionTableName = tableCode + "_v" + versionNo;
                    // 记录与实际物理表可能不同步（如历史残留），递增版本号跳过已存在的版本表，避免覆盖历史快照
                    while (DatabaseUtil.getTableDetail(connection, dbType, dbUsername, versionTableName) != null) {
                        versionNo++;
                        versionTableName = tableCode + "_v" + versionNo;
                    }
                    createVersionSnapshot(connection, dbType, dbUsername, tableCode, versionTableName);
                    tableVersionService.saveVersion(rescatalogRecordId, tableCode, tableName,
                            versionNo, versionTableName, changes, publisher);
                    tableOperationLogService.record(rescatalogRecordId, tableCode, tableName,
                            TableOperationLogService.OP_CREATE_VERSION,
                            "创建版本快照表 " + versionTableName + "（v" + versionNo
                                    + "，含 " + changes.size() + " 项字段变更，已迁移全量数据）",
                            null, publisher, targetConnectId);
                }
                updatePublishState.run(rescatalogRecordId);
                return "发布成功";
            }
            //获取资料集元数据
            List<Map<String, Object>> metadataRelList = getMetadataRel(rescatalogRecordId);
            //增加数据的来源字段，字段名：bdst_in_config_id，字段类型：VARCHAR(64)，字段注释：数据采集表id
            //DDL 生成器以 name_item 为列名，必须同时设置，否则报 columnName can not be empty
            metadataRelList.add(Map.of("name_item", "bdst_in_config_id", "metadata_code", "bdst_in_config_id",
                    "data_type", "varchar", "data_length", "64", "metadata_name", "采集配置表id"));
            // 使用jdialects生成建表SQL
            DDLResult sqlResult = JdialectsDDLGenerator.generate(tableCode, tableName, metadataRelList, dbType,connection);
            // 执行建表和注释SQL
            DatabaseUtil.executeBatch(connection, sqlResult.getAllSqls());
            tableCreated = true;
            tableOperationLogService.record(rescatalogRecordId, tableCode, tableName,
                    TableOperationLogService.OP_CREATE_TABLE,
                    "创建数据表 " + tableCode + "，共 " + metadataRelList.size() + " 个字段",
                    null, publisher, targetConnectId);
            tableOperationLogService.record(rescatalogRecordId, tableCode, tableName,
                    TableOperationLogService.OP_CREATE_TABLE,
                    "创建数据表 " + tableCode + "，共 " + metadataRelList.size() + " 个字段",
                    null, publisher, targetConnectId);

            // 更新发布状态为已发布（使用Spring事务，独立事务）
           updatePublishState.run(rescatalogRecordId);

            return "发布成功";
        } catch (Exception e) {
            // 补偿机制：如果表已创建但后续操作失败，删除已创建的表
            if (tableCreated) {
                try {
                    DatabaseUtil.dropTable(connection, tableCode, dbType);
                } catch (Exception dropEx) {
                    dropEx.printStackTrace();
                }
            }

            e.printStackTrace();
            throw new RuntimeException("发布失败: " + e.getMessage(), e);
        } finally {
            // 恢复自动提交
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 表已存在时增量同步列结构：
     * - 元数据中有、表中没有的字段 → ALTER TABLE ADD COLUMN
     * - 表中有、元数据中没有的字段 → ALTER TABLE DROP COLUMN（主键列除外）
     * 列名统一按大写比较（达梦/Oracle 未加引号的标识符自动转大写）。
     *
     * @return 本次变更明细（ADD / REMOVE），无变更时返回空列表
     */
    private List<Map<String, Object>> syncTableColumns(Connection connection, DatabaseType dbType, String tableCode,
                                  Map<String, Object> tableDetail,
                                  List<Map<String, Object>> metadataRelList) throws Exception {
        List<Map<String, Object>> actualColumns = (List<Map<String, Object>>) tableDetail.get("columns");
        if (actualColumns == null) {
            actualColumns = new ArrayList<>();
        }

        Map<String, Map<String, Object>> actualByCol = new HashMap<>();
        Set<String> pkCols = new HashSet<>();
        for (Map<String, Object> col : actualColumns) {
            String colName = String.valueOf(col.get("columnName")).toUpperCase();
            actualByCol.put(colName, col);
            if (Boolean.TRUE.equals(col.get("isPrimaryKey"))) {
                pkCols.add(colName);
            }
        }
        Set<String> actualCols = actualByCol.keySet();

        Set<String> expectedCols = new HashSet<>();
        Map<String, Map<String, Object>> expectedByCol = new HashMap<>();
        for (Map<String, Object> field : metadataRelList) {
            String nameItem = (String) field.get("name_item");
            if (nameItem == null || nameItem.trim().isEmpty()) {
                continue;
            }
            expectedCols.add(nameItem.toUpperCase());
            expectedByCol.put(nameItem.toUpperCase(), field);
        }

        List<String> syncSqls = new ArrayList<>();
        List<Map<String, Object>> changes = new ArrayList<>();

        // 1) 新增列（元数据有、表中无）
        for (Map.Entry<String, Map<String, Object>> entry : expectedByCol.entrySet()) {
            if (actualCols.contains(entry.getKey())) {
                continue;
            }
            Map<String, Object> field = entry.getValue();
            String columnName = (String) field.get("name_item");
            String dataLength = field.get("data_length") != null
                    ? String.valueOf(field.get("data_length")) : null;
            String colType = DatabaseDialect.convertDataType((String) field.get("data_type"), dataLength, dbType);
            syncSqls.add("ALTER TABLE " + tableCode + " ADD " + columnName + " " + colType);
            String columnComment = (String) field.get("metadata_name");
            if (columnComment != null && !columnComment.isEmpty()
                    && (dbType == DatabaseType.ORACLE || dbType == DatabaseType.DM8
                        || dbType == DatabaseType.POSTGRESQL || dbType == DatabaseType.KINGBASE)) {
                syncSqls.add("COMMENT ON COLUMN " + tableCode + "." + columnName
                        + " IS '" + columnComment.replace("'", "''") + "'");
            }
            changes.add(buildChange("ADD", columnName, field.get("data_type"), dataLength, columnComment));
        }

        // 2) 删除多余列（表中有、元数据无；主键列保护）
        for (String actual : actualCols) {
            if (!expectedCols.contains(actual) && !pkCols.contains(actual)) {
                syncSqls.add("ALTER TABLE " + tableCode + " DROP COLUMN " + actual);
                Map<String, Object> col = actualByCol.get(actual);
                changes.add(buildChange("REMOVE", actual, col.get("dataType"),
                        col.get("columnSize"), col.get("columnComment")));
            }
        }

        if (!syncSqls.isEmpty()) {
            DatabaseUtil.executeBatch(connection, syncSqls);
        }
        return changes;
    }

    private Map<String, Object> buildChange(String changeType, String columnName,
                                            Object dataType, Object dataLength, Object columnComment) {
        Map<String, Object> change = new HashMap<>();
        change.put("changeType", changeType);
        change.put("columnName", columnName);
        change.put("dataType", dataType == null ? null : String.valueOf(dataType));
        change.put("dataLength", dataLength);
        change.put("columnComment", columnComment == null ? null : String.valueOf(columnComment));
        return change;
    }

    /**
     * 生成版本快照表并迁移数据：CREATE TABLE {版本表} AS SELECT * FROM {主表}。
     * 版本表结构与主表当前（变更后）结构一致，并复制全量数据。
     * 调用方需保证版本表名不与已有表冲突。
     */
    private void createVersionSnapshot(Connection connection, DatabaseType dbType, String dbUsername,
                                       String tableCode, String versionTableName) throws Exception {
        String sql = "CREATE TABLE " + versionTableName + " AS SELECT * FROM " + tableCode;
        DatabaseUtil.execute(connection, sql);
    }

    private List<Map<String, Object>> getMetadataRel(String rescatalogRecordId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.selectMetea");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);

        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id为" + rescatalogRecordId + "的资料集元数据");
        }
        return resultList;
    }

    private List<Map<String, Object>> getRescatalogRecord(String rescatalogRecordId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.queryById");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);

        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id为" + rescatalogRecordId + "的资料集数据");
        }
        return resultList;
    }

}
