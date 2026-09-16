package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.sql.*;
import java.util.*;

@Service("SelectTableColumnsComponent")
@Slf4j
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectTableColumnsComponent extends ABaseComponent {

    /** 平台保留列：由采集执行器写入，不属于可采集业务字段，需从字段列表中排除 */
    private static final String RESERVED_SOURCE_COLUMN = "bdst_in_config_id";

    /** 已发布资料集的元数据关系（正式表 bdst_catalog_metadata_rel），发布时由草稿关系复制而来 */
    private static final String METADATA_DATA_ID_PUBLISHED = "MetaDataType.selectMetaDataByRescatalogId";
    /** 资料集管理编辑态的元数据关系（草稿表 bdst_catalog_metadata_rel_record，且要求元数据已启用） */
    private static final String METADATA_DATA_ID_DRAFT = "Rescatalog.selectMetaDataByRescatalogId";

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectTableColumnsComponent", memo = "获取指定表的字段信息并与元数据匹配", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "connectId", comment = "连接id"),
            @ParamItem(type = "java.lang.String", name = "tableName", comment = "表名"),
            @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资源目录ID，可空；不传则只返回源表字段(table_all_fields)，不做元数据匹配"),
            @ParamItem(type = "java.lang.String", name = "prefer_draft", comment = "是否优先按资料集管理(草稿)关系表读元数据：true/1 优先草稿；缺省按已发布(正式)关系表优先。两者互为兜底")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "columns", comment = "返回字段映射列表")})
    public Object run(Map param) {
        String connectId = MapUtils.getString(param, "connectId");
        if (StringUtils.isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }

        String tableName = MapUtils.getString(param, "tableName");
        if (StringUtils.isBlank(tableName)) {
            throw new RuntimeException("表名不能为空");
        }

        String rescatalogId = MapUtils.getString(param, "rescatalog_id");
        // rescatalog_id 可空：不传时只返回源表字段（table_all_fields），不做元数据匹配，field_mappings 为空
        boolean needMetadata = !StringUtils.isBlank(rescatalogId);

        List<Map<String, Object>> metadataFields = new ArrayList<>();
        if (needMetadata) {
            // 默认读已发布（正式）关系表、为空回退草稿表：本构件服务于采集配置，字段以发布快照为准
            // 需要看编辑中字段的场景，传 prefer_draft=true 反转优先级
            boolean preferDraft = isTrue(MapUtils.getString(param, "prefer_draft"));
            List<Map> metadataList = queryMetadata(param,
                    preferDraft ? METADATA_DATA_ID_DRAFT : METADATA_DATA_ID_PUBLISHED);
            if (CollectionUtils.isEmpty(metadataList)) {
                String fallbackDataId = preferDraft ? METADATA_DATA_ID_PUBLISHED : METADATA_DATA_ID_DRAFT;
                log.info("资料集[{}]按{}口径未取到元数据，回退[{}]",
                        rescatalogId, preferDraft ? "草稿" : "已发布", fallbackDataId);
                metadataList = queryMetadata(param, fallbackDataId);
            }

            if (!CollectionUtils.isEmpty(metadataList)) {
                for (Map metadataItem : metadataList) {
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("target_field_name", MapUtils.getString(metadataItem, "metadata_name"));
                    field.put("target_field", MapUtils.getString(metadataItem, "metadata_code"));
                    field.put("target_field_type", MapUtils.getString(metadataItem, "data_type"));
                    field.put("target_field_length", MapUtils.getString(metadataItem, "data_length"));
//                field.put("source_field", MapUtils.getString(metadataItem, "name_item"));

                    metadataFields.add(field);
                }
            }

            if (metadataFields.isEmpty()) {
                throw new RuntimeException("未找到有效的元数据字段信息，rescatalog_id:" + rescatalogId);
            }
        }

        // 获取连接配置信息
        Map<String, Object> connectParam = new HashMap<>(param);
        connectParam.put("dataId", "StructuredGather.selectConfigById");
        List<Map> run = (List<Map>) queryData.run(connectParam);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }

        Map<String, Object> connectInfo = run.get(0);
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        if (StringUtils.isEmpty(databaseType)) {
            throw new RuntimeException("数据库类型不存在，connectId:" + connectId);
        }

        // 处理Neo4j数据源和字段查询
        List<Map<String, Object>> allTableFields = new ArrayList<>();
        Map<String, Map<String, Object>> tableFieldMap = new LinkedHashMap<>();
        Map map = new HashMap();
        map.put("username", connectInfo.get("db_username"));
        map.put("password", connectInfo.get("db_password"));

        if (databaseType.equals("neo4j")) {
            // 添加Neo4j数据源
            map.put("url", MapUtils.getString(connectInfo, "url_config") +
                    MapUtils.getString(connectInfo, "db_server_ip") + ":" +
                    MapUtils.getString(connectInfo, "db_server_port"));
            ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).addDataSource(connectId, map);

            // 查询Neo4j节点字段信息
            param.put("dataId", "selectNeo4jData.getLabelFieldsSimple");
            param.put("persistenceUnit", connectId);
            param.put("label", tableName);
            List<Map> neo4jFields = (List<Map>) queryData.run(param);

            // 将Neo4j字段转换为与关系型数据库一致的格式
            if (!CollectionUtils.isEmpty(neo4jFields)) {
                for (Map field : neo4jFields) {
                    String fieldName = MapUtils.getString(field, "key");
                    String sampleValue = MapUtils.getString(field, "sampleValue");

                    if (StringUtils.isNotBlank(fieldName)) {
                        Map<String, Object> fieldMap = new LinkedHashMap<>();
                        fieldMap.put("COLUMN_NAME", fieldName);
                        fieldMap.put("DATA_TYPE", inferDataType(sampleValue));
                        fieldMap.put("DATA_LENGTH", String.valueOf(sampleValue != null ? sampleValue.length() : 0));
                        fieldMap.put("SCALE", "0");
                        fieldMap.put("COLUMN_COMMENT", fieldName);

                        tableFieldMap.put(fieldName, fieldMap);
                        allTableFields.add(fieldMap);
                    }
                }
            }
        } else if (databaseType.equals("elasticsearch")) {
            // 添加Elasticsearch数据源
            if (!ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).containDataSource(connectId)) {
                map.put("url", connectInfo.get("url_config").toString()+connectInfo.get("db_server_ip")+":"+connectInfo.get("db_server_port"));
                ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connectId, map);
            }
            // 查询索引映射信息
            Map<String, Object> queryParam1 = new HashMap<>();
            queryParam1.put("dataId", "selectEsData.esGetMapping");
            queryParam1.put("persistenceUnit", connectId);
            queryParam1.put("indexName", tableName);
            queryParam1.put("ip",connectInfo.get("db_server_ip"));
            queryParam1.put("port", connectInfo.get("db_server_port"));
            List<Map> rs = (List<Map>) queryData.run(queryParam1);

            // 解析Elasticsearch映射信息，提取字段
            if (!CollectionUtils.isEmpty(rs)) {
                for (Map indexMap : rs) {
                    for (Object keyObj : indexMap.keySet()) {
                        String indexName = keyObj.toString();
                        if (indexName.startsWith(".")) {
                            continue;
                        }

                        Map<String, Object> indexData = (Map<String, Object>) indexMap.get(indexName);
                        if (indexData == null) {
                            continue;
                        }

                        Map<String, Object> mappings = (Map<String, Object>) indexData.get("mappings");
                        if (mappings == null) {
                            continue;
                        }

                        Map<String, Object> properties = (Map<String, Object>) mappings.get("properties");
                        if (properties == null) {
                            continue;
                        }

                        for (Map.Entry<String, Object> fieldEntry : properties.entrySet()) {
                            String fieldName = fieldEntry.getKey();
                            Map<String, Object> fieldProps = (Map<String, Object>) fieldEntry.getValue();

                            Map<String, Object> fieldMap = new LinkedHashMap<>();
                            fieldMap.put("COLUMN_NAME", fieldName);
                            fieldMap.put("DATA_TYPE", MapUtils.getString(fieldProps, "type", "string"));
                            fieldMap.put("DATA_LENGTH", getElasticsearchFieldLength(fieldProps));
                            fieldMap.put("SCALE", MapUtils.getString(fieldProps, "scale", "0"));
                            fieldMap.put("COLUMN_COMMENT", fieldName);

                            tableFieldMap.put(fieldName, fieldMap);
                            allTableFields.add(fieldMap);
                        }
                    }
                }
            }
        } else if (isPostgresLike(databaseType)) {
            // ========== PostgreSQL / 人大金仓 单独处理，使用 Connection 直接查询（金仓兼容 pg_catalog） ==========
            try {
                // 获取连接
                Map<String, Object> connParam = new HashMap<>();
                connParam.put("connectId", connectId);
                // 传入连接配置信息
                connParam.putAll(connectInfo);

                Map run1 = (Map) connectionById.run(connParam);
                Connection connection = (Connection) run1.get("connection");

                if (connection == null) {
                    throw new RuntimeException("获取 PostgreSQL 连接失败");
                }

                // schema 候选：db_public（连接上配置的模式名）→ public（PG / 金仓默认）→ db_schema（兜底）。
                // 注意：PG 系里 db_schema 存的是「库名」(URL 用它拼 jdbc:...://ip:port/库名)，
                // 不是 schema(命名空间)，故不能直接当 schema 用；逐个候选试到有字段为止。
                List<Map<String, Object>> fieldResult = new ArrayList<>();
                for (String schema : schemaCandidates(connectInfo)) {
                    fieldResult = executePostgresQuery(connection, schema, tableName);
                    if (!CollectionUtils.isEmpty(fieldResult)) {
                        log.info("表[{}]字段命中 schema[{}]，共 {} 列", tableName, schema, fieldResult.size());
                        break;
                    }
                    log.warn("表[{}]在 schema[{}] 下未查到字段，尝试下一个候选 schema", tableName, schema);
                }

                if (!CollectionUtils.isEmpty(fieldResult)) {
                    for (Map<String, Object> fieldRow : fieldResult) {
                        String columnName = MapUtils.getString(fieldRow, "COLUMN_NAME");
                        if (StringUtils.isNotBlank(columnName)) {
                            Map<String, Object> fieldMap = new LinkedHashMap<>();
                            fieldMap.put("COLUMN_NAME", columnName);
                            fieldMap.put("DATA_TYPE", MapUtils.getString(fieldRow, "DATA_TYPE"));
                            fieldMap.put("DATA_LENGTH", MapUtils.getString(fieldRow, "DATA_LENGTH"));
                            fieldMap.put("SCALE", MapUtils.getString(fieldRow, "SCALE"));
                            fieldMap.put("COLUMN_COMMENT", MapUtils.getString(fieldRow, "COLUMN_COMMENT"));

                            tableFieldMap.put(columnName, fieldMap);
                            allTableFields.add(fieldMap);
                        }
                    }
                }

                // 注意：不要在这里关闭 connection，由调用方管理

            } catch (Exception e) {
                log.error("PostgreSQL 查询失败", e);
                throw new RuntimeException("PostgreSQL 查询失败：" + e.getMessage(), e);
            }
        } else {
            // 处理关系型数据库（MySQL、Oracle、SQLServer等）
            if (!ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).containDataSource(connectId)) {
                map.put("driverClassName", connectInfo.get("database_driver"));
                map.put("dialect", getDialect(databaseType));
                // JDBC URL 需按数据库类型区分：MySQL 需要字符集/时区参数；
                // Oracle 等不支持这些参数，若附加会被当作 service name 的一部分导致连接失败或挂起。
                String baseUrl = connectInfo.get("url_config").toString()
                        + connectInfo.get("db_server_ip") + ":"
                        + connectInfo.get("db_server_port") + "/"
                        + connectInfo.get("db_schema");
                if ("mysql".equalsIgnoreCase(databaseType) || "mariadb".equalsIgnoreCase(databaseType)) {
                    map.put("url", baseUrl + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC");
                } else {
                    map.put("url", baseUrl);
                }
                ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).addDataSource(connectId, map);
            }
            // 查询表字段信息（使用MyBatis）
            Map<String, Object> fieldParam = new HashMap<>();
            fieldParam.put("dbSchema", connectInfo.get("db_schema"));
            fieldParam.put("tableName", tableName);
            fieldParam.put("persistenceUnit", connectId);

            List<Map> fieldResult = null;
            if (databaseType.equalsIgnoreCase("mysql") || databaseType.equalsIgnoreCase("mariadb")) {
                fieldParam.put("dataId", "selectTableColumns.mysql");
                fieldResult = (List<Map>) queryData.run(fieldParam);
            } else if (isOracleLike(databaseType)) {
                // Oracle / 达梦：以登录用户名(大写)作为 owner，否则 all_tab_columns 匹配不到任何列
                Object dbUser = connectInfo.get("db_username");
                String owner = (dbUser != null && !dbUser.toString().trim().isEmpty())
                        ? dbUser.toString().trim().toUpperCase()
                        : String.valueOf(connectInfo.get("db_schema"));
                fieldParam.put("owner", owner);
                fieldParam.put("dataId", databaseType.toLowerCase().contains("oracle")
                        ? "selectTableColumns.oracle" : "selectTableColumns.dm8");
                fieldResult = (List<Map>) queryData.run(fieldParam);
            } else if (databaseType.equalsIgnoreCase("sqlserver")) {
                fieldParam.put("dataId", "selectTableColumns.sqlserver");
                fieldResult = (List<Map>) queryData.run(fieldParam);
            } else {
                // 未识别的类型明确报错，避免静默返回空字段列表（历史上 kingbase8/kingbasees 等写法会走到这里）
                throw new RuntimeException("暂不支持的源库类型[" + databaseType
                        + "]，当前支持 MySQL/MariaDB、Oracle、达梦、PostgreSQL、人大金仓、SQL Server，connectId:" + connectId);
            }

            if (CollectionUtils.isEmpty(fieldResult)) {
                // 输出上下文便于定位
                log.warn("未查询到表字段：databaseType={}, dbSchema={}, owner={}, tableName={}, connectId={}",
                        databaseType, connectInfo.get("db_schema"), fieldParam.get("owner"),
                        tableName, connectId);
            }

            if (!CollectionUtils.isEmpty(fieldResult)) {
                for (Map fieldRow : fieldResult) {
                    String columnName = MapUtils.getString(fieldRow, "COLUMN_NAME");
                    if (StringUtils.isNotBlank(columnName)) {
                        Map<String, Object> fieldMap = new LinkedHashMap<>();
                        fieldMap.put("COLUMN_NAME", columnName);
                        fieldMap.put("DATA_TYPE", MapUtils.getString(fieldRow, "DATA_TYPE"));
                        fieldMap.put("DATA_LENGTH", MapUtils.getString(fieldRow, "DATA_LENGTH"));
                        fieldMap.put("SCALE", MapUtils.getString(fieldRow, "SCALE"));
                        fieldMap.put("COLUMN_COMMENT", MapUtils.getString(fieldRow, "COLUMN_COMMENT"));

                        tableFieldMap.put(columnName, fieldMap);
                        allTableFields.add(fieldMap);
                    }
                }
            }
        }

        // 过滤平台保留列：该列由采集执行器写入，不属于可采集业务字段，
        // 若混入 table_all_fields 会让前端把它当源字段提交，被采集接口以“源字段不存在”拒绝
        allTableFields.removeIf(f -> RESERVED_SOURCE_COLUMN.equalsIgnoreCase(MapUtils.getString(f, "COLUMN_NAME")));
        tableFieldMap.keySet().removeIf(k -> RESERVED_SOURCE_COLUMN.equalsIgnoreCase(k));

        // 构建字段映射结果
        List<Map<String, Object>> fieldMappings = new ArrayList<>();
        int matchedCount = 0;

        for (Map<String, Object> metadataField : metadataFields) {
            String matchFieldName = MapUtils.getString(metadataField, "target_field");
            if (StringUtils.isBlank(matchFieldName)) {
                matchFieldName = MapUtils.getString(metadataField, "source_field");
            }

            Map<String, Object> matchedTableField = null;
            if (StringUtils.isNotBlank(matchFieldName)) {
                matchedTableField = tableFieldMap.get(matchFieldName);
                // Oracle 列名通常为大写(PROJECT_NAME)，而元数据 target_field 多为小写(project_name)，
                // 精确匹配失败时回退为忽略大小写匹配，避免因大小写差异导致全部字段匹配不上。
                if (matchedTableField == null) {
                    for (Map.Entry<String, Map<String, Object>> entry : tableFieldMap.entrySet()) {
                        if (entry.getKey().equalsIgnoreCase(matchFieldName)) {
                            matchedTableField = entry.getValue();
                            break;
                        }
                    }
                }
            }

            Map<String, Object> fieldMapping = new LinkedHashMap<>();

            fieldMapping.put("target_field_name", MapUtils.getString(metadataField, "target_field_name"));
            fieldMapping.put("target_field", MapUtils.getString(metadataField, "target_field"));
            fieldMapping.put("target_field_type", MapUtils.getString(metadataField, "target_field_type"));
            fieldMapping.put("target_field_length", MapUtils.getString(metadataField, "target_field_length"));

            if (matchedTableField != null) {
                fieldMapping.put("source_field_name", MapUtils.getString(matchedTableField, "COLUMN_COMMENT"));
                fieldMapping.put("source_field", MapUtils.getString(matchedTableField, "COLUMN_NAME"));
                fieldMapping.put("source_field_type", MapUtils.getString(matchedTableField, "DATA_TYPE"));
                fieldMapping.put("source_field_length", getFieldLength(matchedTableField));
                matchedCount++;
            } else {
                fieldMapping.put("source_field_name", "");
                fieldMapping.put("source_field", "");
                fieldMapping.put("source_field_type", "");
                fieldMapping.put("source_field_length", "");
            }

            fieldMappings.add(fieldMapping);
        }

        // 格式化所有表字段
        List<Map<String, Object>> formattedTableFields = new ArrayList<>();
        for (Map<String, Object> tableField : allTableFields) {
            Map<String, Object> formattedField = new LinkedHashMap<>();
            formattedField.put("source_field", MapUtils.getString(tableField, "COLUMN_NAME"));
            formattedField.put("source_field_name", MapUtils.getString(tableField, "COLUMN_COMMENT"));
            formattedField.put("source_field_type", MapUtils.getString(tableField, "DATA_TYPE"));
            formattedField.put("source_field_length", getFieldLength(tableField));
            formattedTableFields.add(formattedField);
        }

        // 组装最终结果
        Map<String, Object> finalResult = new LinkedHashMap<>();
        String rescatalogIdValue = rescatalogId == null ? "" : rescatalogId;
        finalResult.put("rescatalog_id", rescatalogIdValue);
        finalResult.put("in_db_config_id", rescatalogIdValue);
        finalResult.put("target_table_name", tableName);
        finalResult.put("total_metadata_fields", metadataFields.size());
        finalResult.put("matched_count", matchedCount);
        finalResult.put("unmatched_count", metadataFields.size() - matchedCount);
        finalResult.put("field_mappings", fieldMappings);
        finalResult.put("table_all_fields", formattedTableFields);
        finalResult.put("total_table_fields", allTableFields.size());

        return finalResult;
    }

    /** 按 dataId 查询资料集元数据（沿用调用方传入的 rescatalog_id 等参数） */
    private List<Map> queryMetadata(Map param, String dataId) {
        Map<String, Object> queryParam = new HashMap<>(param);
        queryParam.put("dataId", dataId);
        return (List<Map>) queryData.run(queryParam);
    }

    /** 参数是否为真值（true / 1 / yes / on，忽略大小写） */
    private static boolean isTrue(String value) {
        if (StringUtils.isBlank(value)) {
            return false;
        }
        String text = value.trim();
        return "true".equalsIgnoreCase(text) || "1".equals(text)
                || "yes".equalsIgnoreCase(text) || "on".equalsIgnoreCase(text);
    }

    /** PostgreSQL 系（含人大金仓：金仓兼容 pg_catalog，走同一条直查路径）。关键字包含匹配，容忍字典文本写法差异 */
    private static boolean isPostgresLike(String databaseType) {
        String type = databaseType == null ? "" : databaseType.trim().toLowerCase();
        return type.contains("postgres") || type.contains("pgsql") || type.contains("kingbase");
    }

    /** Oracle 系（含达梦：达梦兼容 all_tab_columns / all_col_comments）。达梦只用 dm8/dameng，避免裸 dm 误命中 */
    private static boolean isOracleLike(String databaseType) {
        String type = databaseType == null ? "" : databaseType.trim().toLowerCase();
        return type.contains("oracle") || type.contains("dm8") || type.contains("dameng");
    }

    /**
     * PG 系 schema 候选顺序：db_public（连接上显式配置的模式名）→ public（PG / 金仓默认模式）
     * → db_schema（兜底，兼容有人把模式名填进了「数据库实例」字段）。
     */
    private static List<String> schemaCandidates(Map<String, Object> connectInfo) {
        List<String> candidates = new ArrayList<>();
        addCandidate(candidates, MapUtils.getString(connectInfo, "db_public"));
        addCandidate(candidates, "public");
        addCandidate(candidates, MapUtils.getString(connectInfo, "db_schema"));
        return candidates;
    }

    private static void addCandidate(List<String> candidates, String value) {
        if (StringUtils.isNotBlank(value) && !candidates.contains(value.trim())) {
            candidates.add(value.trim());
        }
    }

    /**
     * 执行 PostgreSQL 查询获取表字段信息
     */
    private List<Map<String, Object>> executePostgresQuery(Connection connection, String dbSchema, String tableName) {
        List<Map<String, Object>> resultList = new ArrayList<>();

        String sql = "SELECT " +
                "    a.attname AS COLUMN_NAME, " +
                "    pg_catalog.format_type(a.atttypid, a.atttypmod) AS DATA_TYPE, " +
                "    COALESCE(a.atttypmod - 4, 0) AS DATA_LENGTH, " +
                "    CASE " +
                "        WHEN a.atttypmod > 0 THEN a.atttypmod - 4 " +
                "        ELSE 0 " +
                "    END AS DATA_LENGTH2, " +
                "    CASE " +
                "        WHEN t.typtype = 'd' THEN " +
                "            pg_catalog.format_type(t.typbasetype, a.atttypmod) " +
                "        ELSE " +
                "            pg_catalog.format_type(a.atttypid, a.atttypmod) " +
                "    END AS DATA_TYPE2, " +
                "    (SELECT pg_catalog.pg_get_expr(d.adbin, d.adrelid) " +
                "     FROM pg_catalog.pg_attrdef d " +
                "     WHERE d.adrelid = a.attrelid AND d.adnum = a.attnum AND a.atthasdef) AS DEFAULT_VALUE, " +
                "    COALESCE(pg_catalog.col_description(a.attrelid, a.attnum), '') AS COLUMN_COMMENT, " +
                "    CASE WHEN a.attnotnull THEN 'NO' ELSE 'YES' END AS IS_NULLABLE, " +
                "    a.attnum AS ORDINAL_POSITION " +
                "FROM pg_catalog.pg_attribute a " +
                "JOIN pg_catalog.pg_class c ON a.attrelid = c.oid " +
                "JOIN pg_catalog.pg_namespace n ON c.relnamespace = n.oid " +
                "LEFT JOIN pg_catalog.pg_type t ON a.atttypid = t.oid " +
                "WHERE n.nspname = ? " +
                "  AND c.relname = ? " +
                "  AND a.attnum > 0 " +
                "  AND NOT a.attisdropped " +
                "ORDER BY a.attnum";

        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, dbSchema);
            pstmt.setString(2, tableName);

            rs = pstmt.executeQuery();

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("COLUMN_NAME", rs.getString("COLUMN_NAME"));
                row.put("DATA_TYPE", rs.getString("DATA_TYPE"));
                // 处理 DATA_LENGTH
                Object dataLength = rs.getObject("DATA_LENGTH");
                if (dataLength != null) {
                    row.put("DATA_LENGTH", dataLength.toString());
                } else {
                    row.put("DATA_LENGTH", "0");
                }
                row.put("SCALE", "0");
                row.put("COLUMN_COMMENT", rs.getString("COLUMN_COMMENT"));
                row.put("IS_NULLABLE", rs.getString("IS_NULLABLE"));
                row.put("ORDINAL_POSITION", rs.getInt("ORDINAL_POSITION"));

                resultList.add(row);
            }

            log.info("PostgreSQL 查询成功，表: {}，字段数: {}", tableName, resultList.size());

        } catch (Exception e) {
            log.error("PostgreSQL 查询执行失败", e);
            throw new RuntimeException("PostgreSQL 查询执行失败：" + e.getMessage(), e);
        } finally {
            // 关闭资源（不关闭 Connection，由调用方管理）
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
            } catch (Exception e) {
                log.warn("关闭资源失败", e);
            }
        }

        return resultList;
    }

    /**
     * 根据示例值推断Neo4j字段的数据类型
     */
    private String inferDataType(String sampleValue) {
        if (sampleValue == null) {
            return "STRING";
        }

        try {
            if (sampleValue.contains(".")) {
                Double.parseDouble(sampleValue);
                return "DECIMAL";
            } else {
                Long.parseLong(sampleValue);
                return "INTEGER";
            }
        } catch (NumberFormatException e) {
            // 不是数字
        }

        if ("true".equalsIgnoreCase(sampleValue) || "false".equalsIgnoreCase(sampleValue)) {
            return "BOOLEAN";
        }

        if (sampleValue.matches("\\d{4}-\\d{2}-\\d{2}") ||
                sampleValue.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
            return "TIMESTAMP";
        }

        return "STRING";
    }

    /**
     * 获取字段长度信息
     */
    private String getFieldLength(Map<String, Object> tableField) {
        Object dataLength = tableField.get("DATA_LENGTH");
        Object scale = tableField.get("SCALE");

        if (dataLength != null && scale != null) {
            try {
                int len = Integer.parseInt(dataLength.toString());
                int sc = Integer.parseInt(scale.toString());
                if (sc > 0) {
                    return len + "," + sc;
                }
                return String.valueOf(len);
            } catch (NumberFormatException e) {
                return dataLength.toString();
            }
        } else if (dataLength != null) {
            return dataLength.toString();
        } else if (scale != null) {
            return scale.toString();
        }
        return "";
    }

    /**
     * 获取数据库方言
     */
    public String getDialect(String databaseType) {
        if (databaseType == null) return "MySQLDialect";
        String type = databaseType.toLowerCase();
        switch (type) {
            case "mysql":
            case "mariadb":
                return "MySQLDialect";
            case "oracle":
                return "OracleDialect";
            case "postgresql":
            case "postgres":
                return "PostgreSQLDialect";
            case "sqlserver":
            case "mssql":
                return "SQLServerDialect";
            case "kingbase":
            case "kingbase8":
            case "kingbasees":
                return "PostgreSQLDialect";
            case "dm8":
            case "dameng":
                return "OracleDialect";
            case "h2":
                return "H2Dialect";
            case "db2":
                return "DB2Dialect";
            default:
                return "MySQLDialect";
        }
    }

    /**
     * 获取Elasticsearch字段长度
     */
    private String getElasticsearchFieldLength(Map<String, Object> fieldProps) {
        String type = MapUtils.getString(fieldProps, "type");
        if (type == null) {
            return "0";
        }

        switch (type) {
            case "text":
            case "keyword":
                Object ignoreAbove = fieldProps.get("ignore_above");
                if (ignoreAbove != null) {
                    return ignoreAbove.toString();
                }
                return "255";
            case "integer":
            case "long":
                return "11";
            case "float":
            case "double":
                Object scale = fieldProps.get("scale");
                if (scale != null) {
                    return "15," + scale;
                }
                return "15,2";
            case "date":
                return "19";
            case "boolean":
                return "1";
            default:
                return "0";
        }
    }
}