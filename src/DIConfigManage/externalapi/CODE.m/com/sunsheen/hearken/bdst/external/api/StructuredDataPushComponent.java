package com.sunsheen.hearken.bdst.external.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.gather.component.ElasticsearchStructuredGatherDataComponent;
import com.sunsheen.hearken.hkbdst.gather.component.Neo4jStructuredGatherDataComponent;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 结构化数据录入构件
 * 通过 rescatalog_id 向资料集对应的目标存储批量写入结构化数据，支持三种目标库：
 * <ul>
 *   <li>关系型数据库（MySQL/Oracle/PostgreSQL/SQLServer）：写 JDBC 物理表</li>
 *   <li>Neo4j：建节点</li>
 *   <li>Elasticsearch：写索引文档</li>
 * </ul>
 * 请求方式 POST /json/StructuredDataPush.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID",
 *     "data": [ { "字段名": "值" }, ... ]
 *   }
 * 字段校验沿用资料集元数据定义，唯一性校验沿用目标存储已有机制。
 * 数据质量控制（必填/判重/正则）在写入前执行，规则来自 bdst_qc_rule 表。
 */
@Service("StructuredDataPushComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class StructuredDataPushComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addConfigById;

    @Autowired
    @Qualifier("Neo4jStructuredGatherDataComponent")
    Neo4jStructuredGatherDataComponent neo4jGather;

    @Autowired
    @Qualifier("ElasticsearchStructuredGatherDataComponent")
    ElasticsearchStructuredGatherDataComponent esGather;

    @Autowired
    @Qualifier("QcValidationComponent")
    QcValidationComponent qcValidation;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "StructuredDataPushComponent", memo = "结构化数据录入", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.util.List", name = "data", comment = "结构化数据行集合，每行一个对象")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "录入结果，包含成功/失败条数")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        List<Map<String, Object>> dataList = (List<Map<String, Object>>) param.get("data");
        if (dataList == null || dataList.isEmpty()) {
            throw new RuntimeException("参数 data 不能为空，需为结构化数据行集合");
        }

        // 1. 查询资料集的目标连接与目标物理表
        Map<String, Object> config = getRescatalogConfig(rescatalogId);
        if (config == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 对应的资料集配置");
        }
        String rescatalogType = config.get("rescatalog_type") == null ? "" : config.get("rescatalog_type").toString();
        if ("02".equals(rescatalogType)) {
            throw new RuntimeException("资料集为非结构化类型，请调用非结构化录入接口");
        }
        String targetConnectId = config.get("target_connect_id") == null ? "" : config.get("target_connect_id").toString();
        String tableCode = config.get("table_code") == null ? "" : config.get("table_code").toString();
        if (targetConnectId.isEmpty() || tableCode.isEmpty()) {
            throw new RuntimeException("资料集未发布或未配置目标连接/目标物理表，无法录入数据");
        }

        // 2. 查询资料集元数据字段（用于过滤、规整字段）
        List<Map<String, Object>> metadataList = getMetadataFields(rescatalogId);
        if (metadataList == null || metadataList.isEmpty()) {
            throw new RuntimeException("资料集未配置元数据字段，无法录入数据");
        }

        // 3. 规整数据：仅保留元数据字段，补来源标识
        List<String> fieldNames = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> row : dataList) {
            Map<String, Object> clean = new HashMap<>();
            for (Map<String, Object> meta : metadataList) {
                // 物理列名优先取 metadata_code（与发布建表列名一致），name_item 作为回退
                String col = resolveColumn(meta);
                if (col.isEmpty()) {
                    continue;
                }
                if (!fieldNames.contains(col)) {
                    fieldNames.add(col);
                }
                Object value = row.get(col);
                clean.put(col, value);
            }
            clean.put("bdst_in_config_id", rescatalogId);
            rows.add(clean);
        }

        // 4. 查询目标连接类型
        String databaseType = getTargetDatabaseType(targetConnectId);

        // 4.5 数据质量控制校验（必填/判重/正则），仅作用于结构化录入接口
        QcValidationComponent.QcValidationResult qcResult = qcValidation.validate(
                rescatalogId, targetConnectId, tableCode, databaseType, rows);
        List<Map<String, Object>> passRows = qcResult.getPassRows();
        List<Map<String, Object>> failRows = qcResult.getFailRows();
        if (failRows != null && !failRows.isEmpty()) {
            log.warn("数据质量控制校验未通过 {} 条，原因: {}", failRows.size(), qcResult.getFailReasons());
        }
        if (passRows == null || passRows.isEmpty()) {
            throw new RuntimeException("数据质量控制校验未通过，全部 " + rows.size()
                    + " 条数据被拦截: " + qcResult.getFailReasons());
        }
        rows = passRows;

        // 5. 按目标库类型分发写入
        Map<String, Object> result;
        long start = System.currentTimeMillis();
        int failCount = failRows == null ? 0 : failRows.size();
        try {
            if (isRelationalDb(databaseType)) {
                // 关系型数据库：复用 AddDatabaseConfigById 注册数据源 + SaveDataComponent 写 JDBC 表
                result = writeToRelationalDb(targetConnectId, tableCode, rows, rescatalogId);
            } else if ("neo4j".equalsIgnoreCase(databaseType)) {
                // Neo4j：复用 Neo4j 采集构件的 Driver + Cypher 批量建节点
                result = writeToNeo4j(targetConnectId, tableCode, fieldNames, rows, rescatalogId);
            } else if ("elasticsearch".equalsIgnoreCase(databaseType)) {
                // ES：复用 ES 采集构件的客户端 + Bulk 写索引
                result = writeToElasticsearch(targetConnectId, tableCode, rows, rescatalogId);
            } else {
                throw new RuntimeException("暂不支持的目标库类型: " + databaseType);
            }
        } catch (RuntimeException e) {
            // 写入失败时也记录一条推送记录（状态=失败）
            savePushRecord(config, rescatalogId, tableCode, dataList.size(), 0, 2,
                    System.currentTimeMillis() - start, dataList, e.getMessage());
            throw e;
        }
        // 6. 写入成功后记录推送日志
        savePushRecord(config, rescatalogId, tableCode, dataList.size(), rows.size(), 0,
                System.currentTimeMillis() - start, dataList, null);
        // 7. 附加质量控制结果
        result.put("qc_fail_count", failCount);
        result.put("qc_fail_reasons", qcResult.getFailReasons());
        return result;
    }

    /**
     * 写入数据推送记录（bdst_data_push_record）
     */
    private void savePushRecord(Map<String, Object> config, String rescatalogId, String tableCode,
                                int dataCount, int successCount, int pushStatus,
                                long durationTime, List<Map<String, Object>> pushData, String errorMsg) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("data_push_record_id", UUID.randomUUID().toString().replace("-", ""));
            data.put("rescatalog_id", rescatalogId);
            data.put("rescatalog_name", config.get("rescatalog_name") == null ? "" : config.get("rescatalog_name").toString());
            data.put("rescatalog_type", config.get("rescatalog_type") == null ? "" : config.get("rescatalog_type").toString());
            data.put("target_type", config.get("database_type") == null ? "" : config.get("database_type").toString());
            data.put("table_code", tableCode);
            data.put("data_count", dataCount);
            data.put("success_count", successCount);
            data.put("fail_count", dataCount - successCount);
            data.put("push_status", pushStatus);
            data.put("push_time", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            data.put("duration_time", durationTime);
            data.put("push_data", toJson(pushData));
            data.put("error_msg", errorMsg);
            data.put("created_user_id", null);

            Map<String, Object> record = new HashMap<>();
            record.put("dataId", "DataPush.insertPushRecord");
            record.put("data", data);
            saveData.run(record);
        } catch (Exception e) {
            // 推送记录写入失败不影响主流程，仅打印日志
            log.error("数据推送记录写入失败", e);
        }
    }

    /**
     * 将推送数据列表序列化为 JSON 字符串
     */
    private String toJson(List<Map<String, Object>> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(data);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 查询目标连接的数据库类型
     */
    private String getTargetDatabaseType(String targetConnectId) {
        Map<String, Object> param = new HashMap<>();
        param.put("connectId", targetConnectId);
        param.put("dataId", "StructuredGather.selectConfigById");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("未找到目标连接配置，connectId:" + targetConnectId);
        }
        Object type = list.get(0).get("database_type");
        return type == null ? "" : type.toString().toLowerCase();
    }

    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    /**
     * 写入关系型数据库
     */
    private Map<String, Object> writeToRelationalDb(String targetConnectId, String tableCode,
                                                    List<Map<String, Object>> rows, String rescatalogId) {
        // 补主键（tableCode_id），沿用采集构件生成主键的方式
        for (Map<String, Object> row : rows) {
            row.put(tableCode + "_id", UUID.randomUUID().toString().replace("-", ""));
        }
        String databaseType = addConfigById.run(targetConnectId).toString();
        String insertSql = buildInsertSql(tableCode, rows.get(0).keySet(), databaseType);
        Map<String, Object> saveParam = new HashMap<>();
        saveParam.put("system_persistenceUnit", targetConnectId);
        saveParam.put("$SQL", insertSql);
        saveParam.put("data", rows);
        saveParam.put("dataId", "Bdst_base.insert_data");
        saveData.run(saveParam);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("table_code", tableCode);
        result.put("target_type", "relational_db");
        result.put("success_count", rows.size());
        result.put("msg", "数据录入成功");
        return result;
    }

    /**
     * 写入 Neo4j（复用 Neo4j 采集构件能力）
     */
    private Map<String, Object> writeToNeo4j(String targetConnectId, String label,
                                             List<String> fieldNames,
                                             List<Map<String, Object>> rows, String rescatalogId) {
        List<String> nodeFields = new ArrayList<>(fieldNames);
        nodeFields.add("id");
        for (Map<String, Object> row : rows) {
            row.put("id", UUID.randomUUID().toString().replace("-", ""));
        }
        neo4jGather.pushNodes(targetConnectId, label, nodeFields, rows, rescatalogId);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("table_code", label);
        result.put("target_type", "neo4j");
        result.put("success_count", rows.size());
        result.put("msg", "数据录入成功");
        return result;
    }

    /**
     * 写入 Elasticsearch（复用 ES 采集构件能力）
     */
    private Map<String, Object> writeToElasticsearch(String targetConnectId, String indexName,
                                                     List<Map<String, Object>> rows, String rescatalogId) {
        esGather.pushDocuments(targetConnectId, indexName, rows, rescatalogId);

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("table_code", indexName);
        result.put("target_type", "elasticsearch");
        result.put("success_count", rows.size());
        result.put("msg", "数据录入成功");
        return result;
    }

    /**
     * 查询资料集目标连接与目标物理表配置
     */
    private Map<String, Object> getRescatalogConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 查询资料集元数据字段定义
     */
    private List<Map<String, Object>> getMetadataFields(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    /**
     * 根据字段名集合构建 INSERT SQL
     */
    private String buildInsertSql(String tableCode, java.util.Set<String> fieldNames, String databaseType) {
        String idColumnName = tableCode + "_id";
        StringBuilder columns = new StringBuilder();
        StringBuilder placeholders = new StringBuilder();
        for (String col : fieldNames) {
            if (col == null || col.trim().isEmpty() || "bdst_in_config_id".equals(col)
                    || idColumnName.equals(col)) {
                // 跳过来源标识列（单独追加）和主键列（单独追加），避免重复
                continue;
            }
            if (columns.length() > 0) {
                columns.append(",");
                placeholders.append(",");
            }
            columns.append(quote(col, databaseType));
            placeholders.append(":").append(col);
        }
        String idColumn = quote(idColumnName, databaseType);
        // 数据接入配置ID（标识来源资料集）
        String configIdColumn = quote("bdst_in_config_id", databaseType);
        if (columns.length() > 0) {
            columns.append(",");
            placeholders.append(",");
        }
        columns.append(configIdColumn);
        placeholders.append(":bdst_in_config_id");
        return "INSERT INTO " + tableCode + " (" + idColumn + "," + columns + ") VALUES (:" + idColumnName + "," + placeholders + ")";
    }

    private String quote(String name, String databaseType) {
        if ("mysql".equals(databaseType)) {
            return "`" + name + "`";
        }
        // Oracle / PostgreSQL 等使用双引号
        return "\"" + name + "\"";
    }

    /**
     * 解析物理列名：优先取 metadata_code（与发布建表 MySQL 列名一致），name_item 作为回退
     */
    private String resolveColumn(Map<String, Object> meta) {
        Object code = meta.get("metadata_code");
        if (code != null && !code.toString().trim().isEmpty()) {
            return code.toString().trim();
        }
        Object nameItem = meta.get("name_item");
        return nameItem == null ? "" : nameItem.toString().trim();
    }
}
