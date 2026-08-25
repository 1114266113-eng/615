package com.sunsheen.hearken.bdst.external.api;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.hearken.hkbdst.gather.component.ElasticsearchStructuredGatherDataComponent;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据按需获取构件
 * 通过接口传入 rescatalog_id 与查询语句，自动定位该资料集的目标库，并按目标库类型（关系型/Neo4j/ES）执行只读查询。
 * 仅支持查询，严格禁止增删改操作。
 * 请求方式 POST /json/DataOnDemand.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID（必填）",
 *     "query": "查询语句（必填）：关系型=SQL，Neo4j=Cypher(MATCH...)，ES=查询DSL(JSON)",
 *     "dataId": "customsql.query01（可选，不传自动生成）"
 *   }
 */
@Service("DataOnDemandComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class DataOnDemandComponent extends ABaseComponent {

    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;

    @Autowired
    com.sunsheen.hearken.dev.service.utils.InterfaceUtils inter;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("ElasticsearchStructuredGatherDataComponent")
    ElasticsearchStructuredGatherDataComponent esGather;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DataOnDemandComponent", memo = "数据按需获取（关系型/Neo4j/ES只读查询）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）"),
        @ParamItem(type = "java.lang.String", name = "query", comment = "查询语句（必填）：SQL/Cypher/ES DSL"),
        @ParamItem(type = "java.lang.String", name = "dataId", comment = "DM的namespace.id（可选，不传自动生成）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "执行结果，含目标类型与查询数据")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传（资料集ID）");
        }
        // query 为主参数，兼容 sql 别名
        String query = param.get("query") == null ? null : param.get("query").toString();
        if (query == null || query.trim().isEmpty()) {
            query = param.get("sql") == null ? null : param.get("sql").toString();
        }
        if (query == null || query.trim().isEmpty()) {
            throw new RuntimeException("参数 query 必传（查询语句）");
        }

        String dataId = param.get("dataId") == null ? null : param.get("dataId").toString();
        if (dataId == null || dataId.trim().isEmpty()) {
            dataId = "customsql.auto_" + System.nanoTime();
        }
        if (!dataId.contains(".")) {
            throw new RuntimeException("dataId 格式错误，应为 namespace.id");
        }
        String namespace = dataId.substring(0, dataId.indexOf("."));
        String id = dataId.substring(dataId.indexOf(".") + 1);

        // 查询资料集目标库配置
        Map<String, Object> targetDb = getTargetDbConfig(rescatalogId);
        if (targetDb == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 的资料集配置");
        }
        String targetType = targetDb.get("database_type") == null ? "" : targetDb.get("database_type").toString();
        if (targetType.isEmpty()) {
            throw new RuntimeException("资料集目标库类型为空，无法执行查询");
        }

        Object data;
        String lowerType = targetType.toLowerCase();
        if (isRelationalDb(lowerType)) {
            // 关系型数据库：SQL 只读校验 + DM 执行
            validateSqlReadOnly(query);
            data = executeRelationalDb(namespace, id, targetDb, query);
        } else if ("neo4j".equals(lowerType)) {
            // Neo4j：Cypher 只读校验 + 任意 Cypher 查询
            validateCypherReadOnly(query);
            data = executeNeo4j(targetDb, query);
        } else if ("elasticsearch".equals(lowerType)) {
            // ES：DSL 只读校验 + 查询 DSL
            validateEsReadOnly(query);
            data = executeElasticsearch(targetDb, query);
        } else {
            throw new RuntimeException("暂不支持的目标库类型: " + targetType);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("target_type", targetType);
        result.put("target_schema", targetDb.get("db_schema"));
        result.put("table_code", targetDb.get("table_code"));
        result.put("query", query);
        result.put("data", data);
        return result;
    }

    /**
     * 执行关系型数据库查询（保存 DM + $DM_String 执行）
     */
    private Object executeRelationalDb(String namespace, String id, Map<String, Object> targetDb, String sql) {
        try {
            String persistenceUnit = resolvePersistenceUnit(targetDb);
            String dirPath = getDmDir();
            File dir = new File(dirPath);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("创建DM存储目录失败: " + dirPath);
            }
            String dataId = namespace + "." + id;
            String dmContent = buildDmContent(namespace, id, sql, persistenceUnit);
            File dmFile = new File(dir, dataId.replace(".", "_") + ".dm");
            Files.write(Paths.get(dmFile.getAbsolutePath()), dmContent.getBytes(StandardCharsets.UTF_8));

            Map<String, Object> execParam = new HashMap<>();
            execParam.put("dataId", dataId);
            execParam.put("$DM_String", dmContent);
            if (persistenceUnit != null && !persistenceUnit.isEmpty()) {
                execParam.put("persistenceUnit", persistenceUnit);
            }
            IDataPort dbQueryComponent = inter.getIDataPortByComponentName("DatabaseQueryForListComponent");
            return dbQueryComponent.run(execParam);
        } catch (Exception e) {
            log.error("关系型数据库查询失败", e);
            throw new RuntimeException("关系型数据库查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 执行 Neo4j 查询（复用 selectNeo4jData.insertAndSelect 透传任意 Cypher）
     */
    private Object executeNeo4j(Map<String, Object> targetDb, String cypher) {
        try {
            String connectId = targetDb.get("target_connect_id") == null ? "" : targetDb.get("target_connect_id").toString();
            if (connectId.isEmpty()) {
                throw new RuntimeException("资料集未配置目标连接(target_connect_id)");
            }
            // 构造 Neo4j 连接配置并注册数据源
            Map<String, Object> config = new HashMap<>();
            String url = (targetDb.get("url_config") == null ? "" : targetDb.get("url_config").toString())
                    + (targetDb.get("db_server_ip") == null ? "" : targetDb.get("db_server_ip").toString())
                    + ":" + (targetDb.get("db_server_port") == null ? "" : targetDb.get("db_server_port").toString());
            config.put("url", url);
            config.put("username", MapUtils.getString(targetDb, "db_username"));
            config.put("password", MapUtils.getString(targetDb, "db_password"));
            ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).addDataSource(connectId, config);

            // 执行 Cypher 查询
            Map<String, Object> execParam = new HashMap<>();
            execParam.put("dataId", "selectNeo4jData.insertAndSelect");
            execParam.put("sql", cypher);
            execParam.put("persistenceUnit", connectId);
            return queryDataForList.run(execParam);
        } catch (Exception e) {
            log.error("Neo4j查询失败", e);
            throw new RuntimeException("Neo4j查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 执行 ES 查询（复用 ES 采集构件的信任证书客户端查询 DSL）
     */
    private Object executeElasticsearch(Map<String, Object> targetDb, String dsl) {
        try {
            String connectId = targetDb.get("target_connect_id") == null ? "" : targetDb.get("target_connect_id").toString();
            String indexName = targetDb.get("table_code") == null ? "" : targetDb.get("table_code").toString();
            if (connectId.isEmpty() || indexName.isEmpty()) {
                throw new RuntimeException("资料集未配置目标连接或索引名(table_code)");
            }
            // 复用 ES 采集构件的信任证书客户端查询
            return esGather.queryByDsl(connectId, indexName, dsl);
        } catch (Exception e) {
            log.error("ES查询失败", e);
            throw new RuntimeException("ES查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * SQL 只读校验：以 SELECT 开头，禁止增删改等危险语句
     */
    private void validateSqlReadOnly(String sql) {
        String trimmed = sql.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("SELECT")) {
            throw new RuntimeException("关系型数据库仅支持 SELECT 查询");
        }
        String[] forbidden = {"INSERT", "UPDATE", "DELETE", "DROP", "ALTER", "TRUNCATE",
                "CREATE", "GRANT", "REVOKE", "REPLACE", "MERGE", "RENAME"};
        for (String kw : forbidden) {
            if (upper.contains(kw)) {
                throw new RuntimeException("检测到禁止的SQL关键字: " + kw + "，仅支持查询");
            }
        }
    }

    /**
     * Cypher 只读校验：以 MATCH 或 RETURN 开头，禁止增删改等写操作
     */
    private void validateCypherReadOnly(String cypher) {
        String trimmed = cypher.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("MATCH") && !upper.startsWith("RETURN") && !upper.startsWith("CALL")) {
            throw new RuntimeException("Neo4j仅支持查询（MATCH/RETURN），禁止写操作");
        }
        String[] forbidden = {"CREATE", "DELETE", "DETACH", "SET ", "MERGE", "REMOVE", "FOREACH", "DROP", "LOAD CSV"};
        for (String kw : forbidden) {
            if (upper.contains(kw)) {
                throw new RuntimeException("检测到禁止的Cypher关键字: " + kw.trim() + "，仅支持查询");
            }
        }
    }

    /**
     * ES DSL 只读校验：仅允许查询 DSL（含 query 查询节点），禁止增删改等写入 DSL
     */
    private void validateEsReadOnly(String dsl) {
        String trimmed = dsl.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        // 必须包含 query 节点（查询 DSL 的特征）
        if (!lower.contains("\"query\"")) {
            throw new RuntimeException("ES仅支持查询 DSL（需包含 query 节点）");
        }
        // 禁止写入/删除/更新类 DSL 关键字（query 内部的合法查询关键字不受影响）
        String[] forbidden = {"\"delete_by_query\"", "\"update_by_query\"", "\"_delete\"", "\"_update\"", "\"_doc\""};
        for (String kw : forbidden) {
            if (lower.contains(kw)) {
                throw new RuntimeException("检测到禁止的ES写入操作: " + kw + "，仅支持查询");
            }
        }
    }

    /**
     * 查询资料集的目标库配置
     */
    private Map<String, Object> getTargetDbConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectTargetDbConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 判断是否为关系型数据库
     */
    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    /**
     * 关系型数据库数据源名映射
     */
    private String resolvePersistenceUnit(Map<String, Object> targetDb) {
        String dbSchema = targetDb.get("db_schema") == null ? "" : targetDb.get("db_schema").toString();
        if (dbSchema.isEmpty()) {
            throw new RuntimeException("资料集目标库未配置 db_schema，无法定位数据源");
        }
        switch (dbSchema.toLowerCase()) {
            case "hkbdst-db":
                return "default";
            case "hkbdst-ods":
                return "hkbdstods";
            case "hkbdst-dm":
                return "hkbdstdm";
            case "cds_pro":
                return "cdspro";
            default:
                throw new RuntimeException("暂不支持的数据源(db_schema=" + dbSchema + ")，请在 application-dev.yml 配置对应数据源");
        }
    }

    /**
     * 读取 DM 存储目录
     */
    private String getDmDir() {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "SqlDm.dir");
        Object text = daoEngineComponent.executeFunc("getText", param);
        if (text == null || text.toString().trim().isEmpty()) {
            throw new RuntimeException("未配置DM存储目录(dataId=SqlDm.dir)");
        }
        return text.toString().trim();
    }

    /**
     * 生成 HK6.0 DM 文件内容
     */
    private String buildDmContent(String namespace, String id, String sql, String persistenceUnit) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<sqlMap namespace=\"").append(namespace).append("\">\n");
        sb.append("    <database id=\"").append(id).append("\" resultMap=\"java.util.HashMap\"");
        if (persistenceUnit != null && !persistenceUnit.isEmpty()) {
            sb.append(" persistenceUnit=\"$P.persistenceUnit\"");
        }
        sb.append(" description=\"自定义SQL\">\n");
        sb.append("        <![CDATA[\n");
        sb.append(sql).append("\n");
        sb.append("        ]]>\n");
        sb.append("    </database>\n");
        sb.append("</sqlMap>\n");
        return sb.toString();
    }
}
