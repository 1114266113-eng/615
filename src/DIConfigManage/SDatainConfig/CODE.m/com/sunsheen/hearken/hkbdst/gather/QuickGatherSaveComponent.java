package com.sunsheen.hearken.hkbdst.gather;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.hkbdst.common.db.ddl.DDLResult;
import com.sunsheen.hearken.hkbdst.common.db.ddl.JdialectsDDLGenerator;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.IdUtil;

/**
 * 快速创建采集任务：一次调用完成「资料集 + 元数据 + ODS 物理表 + 采集任务 + 字段映射」的反向创建。
 * 源表字段由后端直连源库读取，调用方无需传入。
 */
@Service("QuickGatherSaveComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class QuickGatherSaveComponent extends ABaseComponent {

    /** ODS 层库实例标识，用于自动定位目标连接 */
    private static final String ODS_DB_SCHEMA = "hkbdst-ods";

    /** 平台保留列：由采集执行器自动写入，不作为业务字段采集，否则插入 SQL 会出现重复列 */
    private static final String RESERVED_SOURCE_COLUMN = "bdst_in_config_id";

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addDatabaseConfig;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "QuickGatherSaveComponent", memo = "快速创建采集任务（反向生成资料集、元数据、ODS表）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "in_db_config_name", comment = "采集任务配置名称"),
            @ParamItem(type = "java.lang.String", name = "source_connect_id", comment = "连接的源库"),
            @ParamItem(type = "java.lang.String", name = "source_table_name", comment = "采集的源库数据表名"),
            @ParamItem(type = "java.lang.String", name = "incremental", comment = "是否需要增量更新：0否 1是，默认0"),
            @ParamItem(type = "java.lang.String", name = "incremental_field", comment = "增量更新字段，incremental=1时必填"),
            @ParamItem(type = "java.lang.String", name = "business_system_code", comment = "业务系统"),
            @ParamItem(type = "java.lang.String", name = "cron_expr", comment = "定时执行cron表达式，可空；由 QuickGatherScheduler 调度，仅已发布任务参与"),
            @ParamItem(type = "java.lang.String", name = "memo", comment = "备注")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "创建结果")})
    public Object run(Map param) {
        String taskName = str(param.get("in_db_config_name"));
        String sourceConnectId = str(param.get("source_connect_id"));
        String sourceTableName = str(param.get("source_table_name"));
        String incremental = str(param.get("incremental"));
        String incrementalField = str(param.get("incremental_field"));
        String businessSystemCode = str(param.get("business_system_code"));
        String cronExpr = str(param.get("cron_expr"));
        String memo = str(param.get("memo"));

        if (isBlank(taskName)) {
            throw new RuntimeException("参数 in_db_config_name 必传");
        }
        if (isBlank(sourceConnectId)) {
            throw new RuntimeException("参数 source_connect_id 必传");
        }
        if (isBlank(sourceTableName)) {
            throw new RuntimeException("参数 source_table_name 必传");
        }
        if (isBlank(incremental)) {
            incremental = "0";
        }

        // 源库连接信息
        Map<String, Object> connectInfo = selectOne("StructuredGather.selectConfigById", "connectId", sourceConnectId);
        if (connectInfo == null) {
            throw new RuntimeException("源库连接不存在：" + sourceConnectId);
        }
        String databaseType = str(connectInfo.get("database_type"));
        String dbSchema = str(connectInfo.get("db_schema"));
        if (isBlank(databaseType)) {
            throw new RuntimeException("源库连接未配置数据库类型：" + sourceConnectId);
        }

        // 以 connect_id 为名注册动态数据源，供读取源表字段使用
        Map<String, Object> addParam = new HashMap<>();
        addParam.put("connect_id", sourceConnectId);
        addDatabaseConfig.run(addParam);

        List<Map<String, Object>> columns = readSourceColumns(sourceConnectId, sourceTableName, databaseType, dbSchema, connectInfo);
        if (columns.isEmpty()) {
            throw new RuntimeException("未在源库中读取到表[" + sourceTableName + "]的字段，请确认表名与所在库是否正确");
        }

        if ("1".equals(incremental)) {
            if (isBlank(incrementalField)) {
                throw new RuntimeException("incremental=1 时参数 incremental_field 必传");
            }
            boolean matched = false;
            for (Map<String, Object> col : columns) {
                if (incrementalField.equalsIgnoreCase(str(col.get("COLUMN_NAME")))) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                throw new RuntimeException("增量更新字段[" + incrementalField + "]不在源表[" + sourceTableName + "]的字段中");
            }
        }

        // ODS 目标连接：按库实例标识自动定位
        Map<String, Object> odsConnect = selectOne("QuickGather.selectOdsConnect", "db_schema", ODS_DB_SCHEMA);
        if (odsConnect == null) {
            throw new RuntimeException("未找到 db_schema=" + ODS_DB_SCHEMA + " 的 ODS 目标连接，请先在数据源连接中维护");
        }
        String targetConnectId = str(odsConnect.get("connect_id"));

        // 物理表名取源表名，重名直接拒绝，避免覆盖已发布的资料集与物理表
        String tableCode = sourceTableName;
        Map<String, Object> existed = selectOne("QuickGather.selectRescatalogByTableCode", "table_code", tableCode);
        if (existed != null) {
            throw new RuntimeException("物理表名[" + tableCode + "]已存在资料集[" + existed.get("rescatalog_name") + "]，不允许重复创建");
        }

        String rescatalogId = IdUtil.getSnowflakeNextIdStr();
        String inDbConfigId = IdUtil.getSnowflakeNextIdStr();
        String loginUserId = getLoginUserId();

        insertRescatalog(rescatalogId, tableCode, taskName, sourceTableName, databaseType,
                sourceConnectId, targetConnectId, memo, loginUserId);

        List<Map<String, Object>> ddlFields = new ArrayList<>();
        List<Map<String, Object>> fieldMappings = new ArrayList<>();
        insertMetaData(columns, rescatalogId, inDbConfigId, sourceTableName, businessSystemCode, ddlFields, fieldMappings);

        // DDL 走独立连接、会隐式提交，放在所有 INSERT 之后；失败则删表补偿
        createOdsTable(targetConnectId, tableCode, taskName, ddlFields);

        insertGatherConfig(inDbConfigId, rescatalogId, tableCode, taskName, sourceConnectId, sourceTableName,
                targetConnectId, incremental, incrementalField, businessSystemCode, cronExpr, memo);

        Map<String, Object> saveParam = new HashMap<>();
        saveParam.put("dataId", "StructuredGather.insetFiledMapping");
        saveParam.put("data", fieldMappings);
        saveData.run(saveParam);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("in_db_config_id", inDbConfigId);
        result.put("table_code", tableCode);
        result.put("target_connect_id", targetConnectId);
        result.put("field_count", columns.size());
        result.put("msg", "快速创建采集任务成功");
        return result;
    }

    /** 读取源表字段，输出统一为 COLUMN_NAME / DATA_TYPE / DATA_LENGTH / SCALE / COLUMN_COMMENT */
    private List<Map<String, Object>> readSourceColumns(String sourceConnectId, String sourceTableName,
                                                        String databaseType, String dbSchema,
                                                        Map<String, Object> connectInfo) {
        String lower = databaseType.toLowerCase();
        Map<String, Object> fieldParam = new HashMap<>();
        fieldParam.put("dbSchema", dbSchema);
        fieldParam.put("tableName", sourceTableName);
        fieldParam.put("persistenceUnit", sourceConnectId);

        if (lower.contains("mysql") || lower.contains("mariadb")) {
            fieldParam.put("dataId", "selectTableColumns.mysql");
        } else if (lower.contains("oracle")) {
            // Oracle 的 owner 是 schema（登录用户名大写），与 db_schema（服务名）语义不同
            String owner = str(connectInfo.get("db_username")).trim().toUpperCase();
            if (isBlank(owner)) {
                owner = dbSchema;
            }
            fieldParam.put("owner", owner);
            fieldParam.put("dataId", "selectTableColumns.oracle");
        } else if (lower.contains("sqlserver")) {
            fieldParam.put("dataId", "selectTableColumns.sqlserver");
        } else {
            throw new RuntimeException("暂不支持的源库类型[" + databaseType + "]，当前仅支持 MySQL / Oracle / SQL Server");
        }

        List<Map<String, Object>> rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
        List<Map<String, Object>> columns = new ArrayList<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String columnName = str(row.get("COLUMN_NAME"));
                // 跳过空列名与平台保留列，保留列由采集执行器写入，采集会造成插入列重复
                if (isBlank(columnName) || RESERVED_SOURCE_COLUMN.equalsIgnoreCase(columnName)) {
                    continue;
                }
                columns.add(row);
            }
        }
        return columns;
    }

    /** 反向创建资料集，状态直接置为已发布(20) */
    private void insertRescatalog(String rescatalogId, String tableCode, String taskName, String sourceTableName,
                                  String databaseType, String sourceConnectId, String targetConnectId,
                                  String memo, String loginUserId) {
        Map<String, Object> data = new HashMap<>();
        data.put("rescatalog_record_id", rescatalogId);
        data.put("rescatalog_code", tableCode);
        data.put("rescatalog_en", tableCode);
        data.put("rescatalog_name", taskName);
        data.put("table_code", tableCode);
        data.put("table_name", taskName);
        data.put("source_table_name", sourceTableName);
        data.put("rescatalog_type", "00");
        data.put("datasource_type", databaseType);
        data.put("source_connect_id", sourceConnectId);
        data.put("target_connect_id", targetConnectId);
        data.put("memo", memo);
        data.put("created_user_id", loginUserId);
        data.put("created_user_name", loginUserId);
        save(data, "RescatalogRecord.insertrescatalog");
    }

    /** 按源表字段顺序生成元数据与资料集-元数据关联，同时产出建表字段与采集字段映射 */
    private void insertMetaData(List<Map<String, Object>> columns, String rescatalogId, String inDbConfigId,
                                String sourceTableName, String businessSystemCode,
                                List<Map<String, Object>> ddlFields, List<Map<String, Object>> fieldMappings) {
        List<Map<String, Object>> metadataList = new ArrayList<>();
        List<Map<String, Object>> relList = new ArrayList<>();
        int seq = 1;

        for (Map<String, Object> col : columns) {
            String columnName = str(col.get("COLUMN_NAME"));
            String dataType = str(col.get("DATA_TYPE"));
            Object dataLength = col.get("DATA_LENGTH");
            Object dataScale = col.get("SCALE");
            String columnComment = str(col.get("COLUMN_COMMENT"));
            String fieldName = isBlank(columnComment) ? columnName : columnComment;
            String lengthText = fieldLength(dataLength, dataScale);

            String metadataId = IdUtil.getSnowflakeNextIdStr();

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("metadata_id", metadataId);
            metadata.put("metadata_code", columnName);
            metadata.put("metadata_name", fieldName);
            metadata.put("metadata_name_en", columnName);
            metadata.put("name_item", columnName);
            metadata.put("metadata_type", dataType);
            metadata.put("data_type", dataType);
            metadata.put("data_length", dataLength);
            metadata.put("data_scale", dataScale);
            metadata.put("metadata_seq", seq);
            metadata.put("metadata_memo", fieldName);
            metadata.put("source_table", sourceTableName);
            metadata.put("source_system", businessSystemCode);
            metadataList.add(metadata);

            Map<String, Object> rel = new HashMap<>();
            rel.put("rescatalog_id", rescatalogId);
            rel.put("metadata_id", metadataId);
            rel.put("metadata_seq", seq);
            rel.put("data_type", dataType);
            rel.put("data_length", dataLength);
            rel.put("memo", fieldName);
            relList.add(rel);

            // MySQL 分支读 metadata_code，其余分支读 name_item，两者都放
            Map<String, Object> ddlField = new HashMap<>();
            ddlField.put("metadata_code", columnName);
            ddlField.put("name_item", columnName);
            ddlField.put("data_type", dataType);
            ddlField.put("data_length", dataLength);
            ddlField.put("data_scale", dataScale);
            ddlField.put("metadata_name", fieldName);
            ddlFields.add(ddlField);

            Map<String, Object> mapping = new HashMap<>();
            mapping.put("in_db_config_id", inDbConfigId);
            mapping.put("source_field", columnName);
            mapping.put("target_field", columnName);
            mapping.put("source_field_name", fieldName);
            mapping.put("target_field_name", fieldName);
            mapping.put("source_field_type", dataType);
            mapping.put("source_field_length", lengthText);
            mapping.put("target_field_type", dataType);
            mapping.put("target_field_length", lengthText);
            fieldMappings.add(mapping);

            seq++;
        }

        save(metadataList, "QuickGather.insertMetaData");
        save(relList, "RescatalogRecord.metadata_rel");
    }

    /** 在 ODS 库按元数据建物理表，并建出采集来源列 bdst_in_config_id */
    private void createOdsTable(String targetConnectId, String tableCode, String tableName,
                                List<Map<String, Object>> ddlFields) {
        // 建表生成器固定追加主键列 <tableCode>_id，源表若已含同名列必然撞名，只能拒绝
        String pkColumn = tableCode + "_id";
        for (Map<String, Object> field : ddlFields) {
            if (pkColumn.equalsIgnoreCase(str(field.get("metadata_code")))) {
                throw new RuntimeException("源表已存在与自动主键同名的列[" + pkColumn + "]，无法建表，请调整源表名或去除该列");
            }
        }
        // 采集来源列由采集执行器写入，这里只负责建出该列
        Map<String, Object> sourceField = new HashMap<>();
        sourceField.put("metadata_code", RESERVED_SOURCE_COLUMN);
        sourceField.put("name_item", RESERVED_SOURCE_COLUMN);
        sourceField.put("data_type", "varchar");
        sourceField.put("data_length", "64");
        sourceField.put("metadata_name", "采集配置表id");
        ddlFields.add(sourceField);

        Map<String, Object> connParam = new HashMap<>();
        connParam.put("connect_id", targetConnectId);
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(connParam);
        Connection connection = (Connection) connResult.get("connection");
        if (connection == null) {
            throw new RuntimeException("获取 ODS 目标库[" + targetConnectId + "]连接失败");
        }
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");

        boolean tableCreated = false;
        try {
            DDLResult ddlResult = JdialectsDDLGenerator.generate(tableCode, tableName, ddlFields, dbType, connection);
            DatabaseUtil.executeBatch(connection, ddlResult.getAllSqls());
            tableCreated = true;
        } catch (Exception e) {
            if (tableCreated) {
                try {
                    DatabaseUtil.dropTable(connection, tableCode, dbType);
                } catch (Exception dropEx) {
                    dropEx.printStackTrace();
                }
            }
            throw new RuntimeException("ODS 库建表[" + tableCode + "]失败：" + e.getMessage(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (Exception ignore) {
                // 忽略
            }
        }
    }

    /** 落采集任务配置，gather_type 固定 1（快速采集），publish_state 由 DM 固定 0（未发布） */
    private void insertGatherConfig(String inDbConfigId, String rescatalogId, String tableCode, String taskName,
                                    String sourceConnectId, String sourceTableName, String targetConnectId,
                                    String incremental, String incrementalField, String businessSystemCode,
                                    String cronExpr, String memo) {
        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        data.put("rescatalog_id", rescatalogId);
        data.put("in_db_config_name", taskName);
        data.put("memo", memo);
        data.put("incremental", incremental);
        data.put("incremental_type", "");
        data.put("incremental_field", incrementalField);
        data.put("source_connect_id", sourceConnectId);
        data.put("source_table_name", sourceTableName);
        data.put("table_code", tableCode);
        data.put("target_connect_id", targetConnectId);
        data.put("business_system_code", businessSystemCode);
        data.put("cron_expr", cronExpr);
        save(data, "QuickGather.insertDbConfig");
    }

    private void save(Object data, String dataId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put("data", data);
        saveData.run(param);
    }

    private Map<String, Object> selectOne(String dataId, String paramName, Object paramValue) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put(paramName, paramValue);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private String getLoginUserId() {
        try {
            return StpUtil.getLoginIdAsString();
        } catch (Exception e) {
            return null;
        }
    }

    private String fieldLength(Object dataLength, Object scale) {
        if (dataLength != null && scale != null) {
            try {
                int len = Integer.parseInt(dataLength.toString());
                int sc = Integer.parseInt(scale.toString());
                return sc > 0 ? len + "," + sc : String.valueOf(len);
            } catch (NumberFormatException e) {
                return dataLength.toString();
            }
        }
        if (dataLength != null) {
            return dataLength.toString();
        }
        if (scale != null) {
            return scale.toString();
        }
        return "";
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
