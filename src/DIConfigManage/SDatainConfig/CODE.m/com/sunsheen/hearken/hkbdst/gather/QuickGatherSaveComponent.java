package com.sunsheen.hearken.hkbdst.gather;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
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
import lombok.extern.slf4j.Slf4j;

/**
 * 快速创建采集任务：一次调用完成「资料集 + 元数据 + ODS 物理表 + 采集任务 + 字段映射」的反向创建。
 * 资料集一律自动创建，不支持传入 rescatalog_id 复用已有资料集。
 * 可选通过 field_mappings 指定采集字段与目的字段名，字段列表为空时采集源表全部字段。
 * 字段类型不接受请求指定，统一取源表类型，保证元数据与 ODS 列一致。
 */
@Slf4j
@Service("QuickGatherSaveComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class QuickGatherSaveComponent extends ABaseComponent {

    /**
     * 系统 ODS 库连接ID（db_config_connect.connect_id），由配置项 hearken.gather.ods.connect-id 指定，
     * 缺省值 ods：所有快速采集任务固定写入该连接对应的 ODS 库
     */
    @Value("${hearken.gather.ods.connect-id:ods}")
    private String odsConnectId;

    /** 平台保留列：由采集执行器自动写入，不作为业务字段采集，否则插入 SQL 会出现重复列 */
    private static final String RESERVED_SOURCE_COLUMN = "bdst_in_config_id";

    /** 物理表名长度上限（MySQL 标识符上限 64），超出则截断源表名再加时间戳后缀 */
    private static final int MAX_TABLE_CODE_LENGTH = 64;

    /** 物理表名重复时追加的时间戳后缀格式 */
    private static final DateTimeFormatter TABLE_CODE_SUFFIX_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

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
            @ParamItem(type = "java.lang.String", name = "gather_mode", comment = "采集方式：0全量每次清空表 1全量不清空表(默认) 2增量，默认1"),
            @ParamItem(type = "java.lang.String", name = "incremental_field", comment = "增量更新字段，gather_mode=2时必填"),
            @ParamItem(type = "java.lang.String", name = "business_system_code", comment = "业务系统"),
            @ParamItem(type = "java.lang.String", name = "cron_expr", comment = "定时执行cron表达式，可空；由 QuickGatherScheduler 调度，仅已发布任务参与"),
            @ParamItem(type = "java.util.List", name = "field_mappings", comment = "采集字段列表，可空；空则采集源表全部字段；仅接受 source_field/target_field/target_field_name，字段类型不接受指定，由源表派生"),
            @ParamItem(type = "java.lang.String", name = "rescatalog_type_id", comment = "资料集分类ID（左侧目录树叶子节点），可空；空则自动挂到分类树第一个分类"),
            @ParamItem(type = "java.lang.String", name = "memo", comment = "备注"),
            @ParamItem(type = "java.lang.String", name = "rescatalog_name", comment = "资料集名称（目标资源名），可空；空则取 in_db_config_name")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "创建结果")})
    public Object run(Map param) {
        String taskName = str(param.get("in_db_config_name"));
        String sourceConnectId = str(param.get("source_connect_id"));
        String sourceTableName = str(param.get("source_table_name"));
        // 采集方式三态：0全量清空表 1全量不清空表 2增量
        String gatherMode = normalizeGatherMode(str(param.get("gather_mode")));
        String incrementalField = str(param.get("incremental_field"));
        String businessSystemCode = str(param.get("business_system_code"));
        String cronExpr = str(param.get("cron_expr"));
        String memo = str(param.get("memo"));
        // 左侧目录树选中的叶子分类，资料集挂到该分类下；空则兜底挂第一个分类
        String rescatalogTypeId = str(param.get("rescatalog_type_id"));
        // 资料集名称：优先取前端传入的目标资源名，为空则回退到配置名称
        String rescatalogName = str(param.get("rescatalog_name"));
        if (isBlank(rescatalogName)) {
            rescatalogName = taskName;
        }
        List<Map<String, Object>> inputMappings = param.get("field_mappings") instanceof List
                ? (List<Map<String, Object>>) param.get("field_mappings") : null;

        if (isBlank(taskName)) {
            throw new RuntimeException("参数 in_db_config_name 必传");
        }
        if (isBlank(sourceConnectId)) {
            throw new RuntimeException("参数 source_connect_id 必传");
        }
        if (isBlank(sourceTableName)) {
            throw new RuntimeException("参数 source_table_name 必传");
        }
        // 资料集一律自动创建，不再支持传入 rescatalog_id 复用已有资料集
        if (!isBlank(str(param.get("rescatalog_id")))) {
            throw new RuntimeException("快速创建采集任务不支持传资料集ID（rescatalog_id），资料集由接口自动创建");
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

        String incrementalFieldType = resolveIncrementalFieldType(gatherMode, incrementalField, columns, sourceTableName);

        // 资料集一律自动创建；物理表名优先取源表名，若在资料集或 ODS 库中已存在则改用「源表名_时间戳」，避免重名失败
        String targetConnectId = resolveOdsConnectId();
        // 快速创建前预检：目标库已存在同名物理表（即已有资料集占用该 table_code）时不再重复创建，
        // 直接把该表对应的资料集名称返回前端，引导用户改用「正常创建」选择已有资源
        Map<String, Object> existingRescatalog = selectOne("QuickGather.selectRescatalogByTableCode", "table_code", sourceTableName);
        if (existingRescatalog != null) {
            String existName = str(existingRescatalog.get("rescatalog_name"));
            Map<String, Object> existResult = new LinkedHashMap<>();
            existResult.put("exists", true);
            existResult.put("rescatalog_id", str(existingRescatalog.get("rescatalog_id")));
            existResult.put("rescatalog_name", existName);
            existResult.put("table_code", str(existingRescatalog.get("table_code")));
            existResult.put("msg", "目标库已存在表[" + str(existingRescatalog.get("table_code"))
                    + "]，对应资料集：" + existName);
            log.info("快速创建预检：源表[{}]在目标库已存在，对应资料集[{}]", sourceTableName, existName);
            return existResult;
        }

        String tableCode = resolveTableCode(sourceTableName, targetConnectId);
        String rescatalogId = IdUtil.getSnowflakeNextIdStr();
        String targetTableName = taskName;

        // 统一字段集：驱动元数据、ODS 建表与字段映射
        List<Map<String, Object>> fields = buildFields(columns, inputMappings, sourceTableName);

        String inDbConfigId = IdUtil.getSnowflakeNextIdStr();
        String loginUserId = getLoginUserId();

        insertRescatalog(rescatalogId, tableCode, rescatalogName, sourceTableName, databaseType,
                sourceConnectId, targetConnectId, memo, loginUserId);
        // 写入资料集-分类关联：数据模型定义页查询 INNER JOIN bdst_catalog_type_rel，缺少关联记录资料集不可见
        insertCatalogTypeRel(rescatalogId, loginUserId, rescatalogTypeId);
        insertMetaData(fields, rescatalogId, sourceTableName, businessSystemCode);
        List<Map<String, Object>> ddlFields = buildDdlFields(fields);
        log.info("新建资料集[{}]，物理表[{}]，采集字段数{}", rescatalogId, tableCode, fields.size());

        // DDL 走独立连接、会隐式提交，放在所有 INSERT 之后；失败则删表补偿
        createOdsTable(targetConnectId, tableCode, targetTableName, ddlFields);

        insertGatherConfig(inDbConfigId, rescatalogId, tableCode, taskName, sourceConnectId, sourceTableName,
                targetConnectId, gatherMode, incrementalField, incrementalFieldType,
                businessSystemCode, cronExpr, memo);

        save(buildFieldMappings(fields, inDbConfigId), "StructuredGather.insetFiledMapping");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("in_db_config_id", inDbConfigId);
        result.put("table_code", tableCode);
        result.put("target_connect_id", targetConnectId);
        result.put("field_count", fields.size());
        result.put("exists", false);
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

        List<Map<String, Object>> rows;
        if (lower.contains("kingbase")) {
            // 金仓：先于 postgres 判定（kingbase 兼容 pg_catalog）。
            // PG 系里 db_schema 存的是「库名」(URL 用)，这里要的是 schema，故按 db_public → public → db_schema 逐个候选试
            rows = queryPgColumns(fieldParam, "selectTableColumns.kingbase",
                    pgSchemaCandidates(connectInfo, dbSchema), sourceTableName);
        } else if (lower.contains("postgres")) {
            rows = queryPgColumns(fieldParam, "selectTableColumns.postgresql",
                    pgSchemaCandidates(connectInfo, dbSchema), sourceTableName);
        } else if (lower.contains("mysql") || lower.contains("mariadb")) {
            fieldParam.put("dataId", "selectTableColumns.mysql");
            rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
        } else if (lower.contains("oracle")) {
            fieldParam.put("owner", upperUserName(connectInfo, dbSchema));
            fieldParam.put("dataId", "selectTableColumns.oracle");
            rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
        } else if (lower.contains("dm8") || lower.contains("dameng")) {
            // 达梦与 Oracle 一致：owner 取登录用户名大写，否则 all_tab_columns 匹配不到列
            fieldParam.put("owner", upperUserName(connectInfo, dbSchema));
            fieldParam.put("dataId", "selectTableColumns.dm8");
            rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
        } else if (lower.contains("sqlserver")) {
            fieldParam.put("dataId", "selectTableColumns.sqlserver");
            rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
        } else {
            throw new RuntimeException("暂不支持的源库类型[" + databaseType
                    + "]，当前支持 MySQL/MariaDB、Oracle、达梦、PostgreSQL、人大金仓、SQL Server");
        }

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

    /**
     * PG 系字段查询：schema 逐个候选尝试（db_public → public → db_schema），取到字段即返回。
     * db_schema 在 PG 系里是「库名」(URL 用它拼 jdbc:...://ip:port/库名)，故排在最后兜底。
     */
    private List<Map<String, Object>> queryPgColumns(Map<String, Object> fieldParam, String dataId,
                                                     List<String> schemas, String sourceTableName) {
        for (String schema : schemas) {
            fieldParam.put("dbSchema", schema);
            fieldParam.put("dataId", dataId);
            List<Map<String, Object>> rows = (List<Map<String, Object>>) queryDataForList.run(fieldParam);
            if (rows != null && !rows.isEmpty()) {
                log.info("源表[{}]字段命中 schema[{}]，共 {} 列", sourceTableName, schema, rows.size());
                return rows;
            }
            log.warn("源表[{}]在 schema[{}] 下未读到字段，尝试下一个候选 schema", sourceTableName, schema);
        }
        return new ArrayList<>();
    }

    /** PG 系 schema 候选：db_public（连接上显式配置）→ public（默认）→ db_schema（兜底） */
    private List<String> pgSchemaCandidates(Map<String, Object> connectInfo, String dbSchema) {
        List<String> candidates = new ArrayList<>();
        addCandidate(candidates, str(connectInfo.get("db_public")));
        addCandidate(candidates, "public");
        addCandidate(candidates, dbSchema);
        return candidates;
    }

    private void addCandidate(List<String> candidates, String value) {
        String text = str(value);
        if (!isBlank(text) && !candidates.contains(text)) {
            candidates.add(text);
        }
    }

    /** Oracle / 达梦 的 owner：登录用户名大写，缺失时退回 db_schema */
    private String upperUserName(Map<String, Object> connectInfo, String dbSchema) {
        String owner = str(connectInfo.get("db_username")).trim().toUpperCase();
        return isBlank(owner) ? dbSchema : owner;
    }

    /**
     * 构建统一字段集，两种来源：调用方 field_mappings、源表全部字段。
     * 每项包含 source_field / target_field / 中英文名 / 类型长度 与用于元数据与建表的原始长度精度。
     */
    private List<Map<String, Object>> buildFields(List<Map<String, Object>> columns,
                                                  List<Map<String, Object>> inputMappings,
                                                  String sourceTableName) {
        if (inputMappings != null && !inputMappings.isEmpty()) {
            return buildFieldsFromInput(columns, inputMappings, sourceTableName);
        }
        // 默认：源表全部字段，目的字段与源字段同名
        List<Map<String, Object>> fields = new ArrayList<>();
        int seq = 1;
        for (Map<String, Object> col : columns) {
            String sourceField = str(col.get("COLUMN_NAME"));
            String fieldName = firstNonBlank(str(col.get("COLUMN_COMMENT")), sourceField);
            String type = str(col.get("DATA_TYPE"));
            String lengthText = fieldLength(col.get("DATA_LENGTH"), col.get("SCALE"));
            fields.add(buildField(sourceField, sourceField, fieldName, fieldName, type, lengthText,
                    type, lengthText, col.get("DATA_LENGTH"), col.get("SCALE"), seq++));
        }
        return fields;
    }

    /**
     * 调用方指定字段列表：source_field 必须存在于源表，target_field 缺省等于 source_field 且不得重复。
     * 字段类型不接受请求指定，统一取源表类型。
     */
    private List<Map<String, Object>> buildFieldsFromInput(List<Map<String, Object>> columns,
                                                           List<Map<String, Object>> inputMappings,
                                                           String sourceTableName) {
        List<Map<String, Object>> fields = new ArrayList<>();
        Set<String> targetSeen = new HashSet<>();
        int seq = 1;
        for (Map<String, Object> item : inputMappings) {
            String sourceField = str(item.get("source_field"));
            if (isBlank(sourceField)) {
                throw new RuntimeException("field_mappings 中 source_field 必传");
            }
            Map<String, Object> col = findColumn(columns, sourceField);
            if (col == null) {
                throw new RuntimeException("源字段[" + sourceField + "]不在源表[" + sourceTableName + "]中");
            }
            String realSource = str(col.get("COLUMN_NAME"));

            String targetField = str(item.get("target_field"));
            if (isBlank(targetField)) {
                targetField = realSource;
            }
            if (RESERVED_SOURCE_COLUMN.equalsIgnoreCase(targetField)) {
                throw new RuntimeException("目的字段[" + targetField + "]为平台保留列，不允许使用");
            }
            if (!targetSeen.add(targetField.toLowerCase())) {
                throw new RuntimeException("目的字段[" + targetField + "]重复");
            }

            // 类型只读自源表结构，不接受请求指定
            String sourceType = str(col.get("DATA_TYPE"));
            String sourceLength = fieldLength(col.get("DATA_LENGTH"), col.get("SCALE"));
            String sourceFieldName = firstNonBlank(str(item.get("source_field_name")),
                    str(col.get("COLUMN_COMMENT")), realSource);
            String targetFieldName = firstNonBlank(str(item.get("target_field_name")), sourceFieldName);

            fields.add(buildField(realSource, targetField,
                    sourceFieldName, targetFieldName,
                    sourceType, sourceLength,
                    sourceType, sourceLength, col.get("DATA_LENGTH"), col.get("SCALE"), seq++));
        }
        return fields;
    }

    private Map<String, Object> buildField(String sourceField, String targetField,
                                           String sourceFieldName, String targetFieldName,
                                           String sourceType, String sourceLength,
                                           String targetType, String targetLength,
                                           Object targetDataLength, Object targetDataScale, int seq) {
        Map<String, Object> field = new HashMap<>();
        field.put("source_field", sourceField);
        field.put("target_field", targetField);
        field.put("source_field_name", sourceFieldName);
        field.put("target_field_name", targetFieldName);
        field.put("source_field_type", sourceType);
        field.put("source_field_length", sourceLength);
        field.put("target_field_type", targetType);
        field.put("target_field_length", targetLength);
        field.put("target_data_length", targetDataLength);
        field.put("target_data_scale", targetDataScale);
        field.put("seq", seq);
        return field;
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
        // 同步落 bdst_rescatalog_record：数据模型定义页(Rescatalog.selectRescatalog)读的是这张表，
        // 不写这张表资料集在「数据建模-数据模型定义」不可见
        data.put("createtable", "1");
        save(data, "Rescatalog.insertRescatalog");
        // 快速采集创建的资料集直接置为已发布(20)：物理表与元数据已随创建一次落库，无需再手动发布
        save(data, "RescatalogRecord.pub");
    }

    /**
     * 资料集自动归类：写入 bdst_catalog_type_rel 关联记录。
     * 数据模型定义页（Rescatalog.selectRescatalog）INNER JOIN 该表，无关联记录的资料集不可见。
     * 优先挂到前端传的分类（左侧目录树叶子节点 rescatalog_type_id）；未传时取分类树第一个分类（grade, sequence 升序）；
     * 系统尚未建任何分类时跳过并告警（不影响任务创建）。
     */
    private void insertCatalogTypeRel(String rescatalogId, String loginUserId, String rescatalogTypeId) {
        String typeId = rescatalogTypeId;
        if (isBlank(typeId)) {
            List<Map<String, Object>> types =
                    (List<Map<String, Object>>) queryDataForList.run(new HashMap<>(Map.of("dataId", "RescatalogType.selectRescatalogType")));
            if (types == null || types.isEmpty()) {
                log.warn("系统尚未创建任何资料集分类，自动创建的资料集[{}]暂不挂分类，数据模型定义页将不可见", rescatalogId);
                return;
            }
            typeId = String.valueOf(types.get(0).get("id"));
        }
        Map<String, Object> rel = new HashMap<>();
        rel.put("rel_id", IdUtil.getSnowflakeNextIdStr());
        rel.put("rescatalog_type_id", typeId);
        rel.put("rescatalog_id", rescatalogId);
        rel.put("created_user_id", loginUserId);
        rel.put("created_user_name", loginUserId);
        save(rel, "QuickGather.insertCatalogTypeRel");
        log.info("资料集[{}]已挂到分类[{}]", rescatalogId, typeId);
    }

    /** 按字段集生成元数据与资料集-元数据关联，元数据编码与中文名取目的字段 */
    private void insertMetaData(List<Map<String, Object>> fields, String rescatalogId,
                                String sourceTableName, String businessSystemCode) {
        List<Map<String, Object>> metadataList = new ArrayList<>();
        List<Map<String, Object>> relList = new ArrayList<>();
        // bdst_catalog_metadata_rel_record：自定义API页面 selectMetaDataByRescatalogId 查的是这张表，
        // 与 bdst_catalog_metadata_rel（RescatalogRecord.metadata_rel 写入的细字段表）是两张不同的表，需同时写
        List<Map<String, Object>> relRecordList = new ArrayList<>();
        int seq = 1;

        for (Map<String, Object> field : fields) {
            String targetField = str(field.get("target_field"));
            String targetFieldName = str(field.get("target_field_name"));
            String targetType = str(field.get("target_field_type"));
            Object dataLength = field.get("target_data_length");
            Object dataScale = field.get("target_data_scale");

            String metadataId = IdUtil.getSnowflakeNextIdStr();

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("metadata_id", metadataId);
            metadata.put("metadata_code", targetField);
            metadata.put("metadata_name", targetFieldName);
            metadata.put("metadata_name_en", targetField);
            metadata.put("name_item", targetField);
            metadata.put("metadata_type", targetType);
            metadata.put("data_type", targetType);
            metadata.put("data_length", dataLength);
            metadata.put("data_scale", dataScale);
            metadata.put("metadata_seq", seq);
            metadata.put("metadata_memo", targetFieldName);
            metadata.put("source_table", sourceTableName);
            metadata.put("source_system", businessSystemCode);
            metadataList.add(metadata);

            Map<String, Object> rel = new HashMap<>();
            rel.put("rescatalog_id", rescatalogId);
            rel.put("metadata_id", metadataId);
            rel.put("metadata_seq", seq);
            rel.put("data_type", targetType);
            rel.put("data_length", dataLength);
            rel.put("memo", targetFieldName);
            relList.add(rel);

            Map<String, Object> relRecord = new HashMap<>();
            relRecord.put("rescatalog_record_id", rescatalogId);
            relRecord.put("metadata_id", metadataId);
            relRecordList.add(relRecord);

            seq++;
        }

        save(metadataList, "QuickGather.insertMetaData");
        save(relList, "RescatalogRecord.metadata_rel");
        save(relRecordList, "Rescatalog.insertRescatalogAndMetaData");
    }

    private List<Map<String, Object>> buildDdlFields(List<Map<String, Object>> fields) {
        List<Map<String, Object>> ddlFields = new ArrayList<>();
        for (Map<String, Object> field : fields) {
            ddlFields.add(buildDdlField(str(field.get("target_field")),
                    str(field.get("target_field_type")), field.get("target_data_length"),
                    field.get("target_data_scale"), str(field.get("target_field_name"))));
        }
        return ddlFields;
    }

    private Map<String, Object> buildDdlField(String code, String dataType, Object dataLength,
                                              Object dataScale, String fieldName) {
        Map<String, Object> ddlField = new HashMap<>();
        ddlField.put("metadata_code", code);
        ddlField.put("name_item", code);
        ddlField.put("data_type", dataType);
        ddlField.put("data_length", dataLength);
        ddlField.put("data_scale", dataScale);
        ddlField.put("metadata_name", fieldName);
        return ddlField;
    }

    private List<Map<String, Object>> buildFieldMappings(List<Map<String, Object>> fields, String inDbConfigId) {
        List<Map<String, Object>> mappings = new ArrayList<>();
        for (Map<String, Object> field : fields) {
            Map<String, Object> mapping = new HashMap<>();
            mapping.put("in_db_config_id", inDbConfigId);
            mapping.put("source_field", field.get("source_field"));
            mapping.put("target_field", field.get("target_field"));
            mapping.put("source_field_name", field.get("source_field_name"));
            mapping.put("target_field_name", field.get("target_field_name"));
            mapping.put("source_field_type", field.get("source_field_type"));
            mapping.put("source_field_length", field.get("source_field_length"));
            mapping.put("target_field_type", field.get("target_field_type"));
            mapping.put("target_field_length", field.get("target_field_length"));
            mappings.add(mapping);
        }
        return mappings;
    }

    /** 在 ODS 库建物理表，并建出采集来源列 bdst_in_config_id */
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
                    log.error("ODS 建表失败后删表补偿异常：{}", dropEx.getMessage());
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
                                    String gatherMode, String incrementalField,
                                    String incrementalFieldType, String businessSystemCode, String cronExpr,
                                    String memo) {
        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        data.put("rescatalog_id", rescatalogId);
        data.put("in_db_config_name", taskName);
        data.put("memo", memo);
        // 采集方式：0全量清空表 1全量不清空表 2增量
        data.put("gather_mode", gatherMode);
        // 增量字段类型：用于增量执行时的水位参数绑定（与任务编辑口径一致）
        data.put("incremental_type", incrementalFieldType);
        data.put("incremental_field", incrementalField);
        data.put("source_connect_id", sourceConnectId);
        data.put("source_table_name", sourceTableName);
        data.put("table_code", tableCode);
        data.put("target_connect_id", targetConnectId);
        data.put("business_system_code", businessSystemCode);
        data.put("cron_expr", cronExpr);
        save(data, "QuickGather.insertDbConfig");
    }

    /**
     * 校验增量字段并返回其源表字段类型（用于增量执行时的水位参数绑定）。
     * 未启用增量返回 ""；字段缺失、不在源表、类型不可比较一律报错（与任务编辑口径一致）。
     */
    private String resolveIncrementalFieldType(String gatherMode, String incrementalField,
                                               List<Map<String, Object>> columns, String sourceTableName) {
        if (!"2".equals(gatherMode)) {
            return "";
        }
        if (isBlank(incrementalField)) {
            throw new RuntimeException("gather_mode=2（增量）时参数 incremental_field 必传");
        }
        for (Map<String, Object> col : columns) {
            if (incrementalField.equalsIgnoreCase(str(col.get("COLUMN_NAME")))) {
                String type = str(col.get("DATA_TYPE"));
                if (!isComparableType(type)) {
                    throw new RuntimeException("增量字段[" + incrementalField + "]的类型[" + type
                            + "]不支持增量比较，请选择日期/时间或数值类型字段");
                }
                return type;
            }
        }
        throw new RuntimeException("增量更新字段[" + incrementalField + "]不在源表[" + sourceTableName + "]的字段中");
    }

    /**
     * 归一化采集方式：仅允许 0（全量清空表）/ 1（全量不清空表）/ 2（增量）；
     * 空值默认 1，与历史「非增量=追加写入」行为一致；非法值直接报错。
     */
    private String normalizeGatherMode(String mode) {
        if ("0".equals(mode) || "1".equals(mode) || "2".equals(mode)) {
            return mode;
        }
        if (isBlank(mode)) {
            return "1";
        }
        throw new RuntimeException("参数 gather_mode 仅支持 0(全量清空表) / 1(全量不清空表) / 2(增量)");
    }

    /** 增量字段类型是否可比较：日期/时间或数值类型（与 QuickGatherUpdateComponent 口径一致） */
    private boolean isComparableType(String dataType) {
        if (isBlank(dataType)) {
            return false;
        }
        String type = dataType.toLowerCase();
        return type.contains("date") || type.contains("time")
                || type.contains("int") || type.contains("decimal") || type.contains("numeric")
                || type.contains("number") || type.contains("float") || type.contains("double")
                || type.contains("real") || type.contains("money") || type.contains("serial");
    }

    /**
     * 解析系统 ODS 目标连接ID：读取配置项 hearken.gather.ods.connect-id，
     * 并校验该连接在 db_config_connect 中存在；未配置或连接缺失时显式阻断，防止任务采错库。
     *
     * @return 系统 ODS 库连接ID（db_config_connect.connect_id）
     */
    private String resolveOdsConnectId() {
        if (odsConnectId == null || odsConnectId.trim().isEmpty()) {
            throw new RuntimeException("系统ODS连接ID未配置，请检查配置项 hearken.gather.ods.connect-id");
        }
        String configuredConnectId = odsConnectId.trim();
        Map<String, Object> odsConnect = selectOne("QuickGather.selectOdsConnect", "connect_id", configuredConnectId);
        if (odsConnect == null) {
            throw new RuntimeException("系统ODS连接不存在[connect_id=" + configuredConnectId
                    + "]，请检查配置项 hearken.gather.ods.connect-id 并在数据源连接中维护该连接");
        }
        return str(odsConnect.get("connect_id"));
    }

    /**
     * 计算可用的 ODS 物理表名：优先用源表名； 若在资料集(bdst_rescatalog)或 ODS 库中已存在，
     * 则改用「源表名_yyyyMMddHHmmss」，仍冲突则继续追加序号，保证创建不因重名失败。
     */
    private String resolveTableCode(String sourceTableName, String targetConnectId) {
        Map<String, Object> connParam = new HashMap<>();
        connParam.put("connect_id", targetConnectId);
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(connParam);
        Connection connection = (Connection) connResult.get("connection");
        if (connection == null) {
            throw new RuntimeException("获取 ODS 目标库[" + targetConnectId + "]连接失败");
        }
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");
        String dbUsername = str(connResult.get("db_username"));
        try {
            if (isTableCodeFree(connection, dbType, dbUsername, sourceTableName)) {
                return sourceTableName;
            }
            String suffix = "_" + LocalDateTime.now().format(TABLE_CODE_SUFFIX_FORMAT);
            String base = sourceTableName;
            int maxBase = MAX_TABLE_CODE_LENGTH - suffix.length();
            if (base.length() > maxBase) {
                base = base.substring(0, maxBase);
            }
            for (int i = 0; i < 100; i++) {
                String candidate = i == 0 ? base + suffix : base + suffix + "_" + i;
                if (isTableCodeFree(connection, dbType, dbUsername, candidate)) {
                    log.info("源表[{}]的物理表名已存在，改用[{}]", sourceTableName, candidate);
                    return candidate;
                }
            }
            throw new RuntimeException("无法为源表[" + sourceTableName + "]生成可用的 ODS 物理表名，请清理历史表后重试");
        } catch (SQLException e) {
            throw new RuntimeException("检测 ODS 物理表是否存在失败：" + e.getMessage(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (Exception ignore) {
                // 忽略
            }
        }
    }

    /** 表名既不在资料集中，也不在 ODS 库中，才算可用 */
    private boolean isTableCodeFree(Connection connection, DatabaseType dbType, String dbUsername, String tableCode)
            throws SQLException {
        Map<String, Object> existed = selectOne("QuickGather.selectRescatalogByTableCode", "table_code", tableCode);
        if (existed != null) {
            return false;
        }
        return !tableExists(connection, dbType, dbUsername, tableCode);
    }

    private boolean tableExists(Connection connection, DatabaseType dbType, String dbUsername, String table)
            throws SQLException {
        try (ResultSet rs = connection.getMetaData().getTables(
                connection.getCatalog(),
                DatabaseUtil.getSchema(dbType, dbUsername),
                table,
                new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private Map<String, Object> findColumn(List<Map<String, Object>> columns, String name) {
        if (isBlank(name)) {
            return null;
        }
        for (Map<String, Object> col : columns) {
            if (name.equalsIgnoreCase(str(col.get("COLUMN_NAME")))) {
                return col;
            }
        }
        return null;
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

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (!isBlank(value)) {
                return value;
            }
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
