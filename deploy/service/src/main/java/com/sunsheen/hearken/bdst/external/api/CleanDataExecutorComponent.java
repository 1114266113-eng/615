package com.sunsheen.hearken.bdst.external.api;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.util.HKDataSourceConfig;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.gather.component.ElasticsearchStructuredGatherDataComponent;
import com.sunsheen.hearken.hkbdst.gather.component.Neo4jStructuredGatherDataComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据清理执行引擎
 * 根据资料集的数据清理规则（清理条件），按目标库类型分派删除数据：
 *   - 关系型数据库：复用 Bdst_base.execute_clean 空模板透传 DELETE SQL（SaveDataComponent 执行）
 *   - Neo4j：按属性条件删除节点（复用 Neo4j 构件 Driver）
 *   - Elasticsearch：按条件删除文档（复用 ES 构件 delete_by_query）
 * 支持被定时任务调用，也支持手动触发。
 */
@Service("CleanDataExecutorComponent")
@Slf4j
public class CleanDataExecutorComponent {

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
    HKDataSourceConfig dataSources;

    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;

    @Autowired
    InterfaceUtils inter;

    @Autowired
    @Qualifier("Neo4jStructuredGatherDataComponent")
    Neo4jStructuredGatherDataComponent neo4jGather;

    @Autowired
    @Qualifier("ElasticsearchStructuredGatherDataComponent")
    ElasticsearchStructuredGatherDataComponent esGather;

    public long executeClean(String rescatalogId) {
        Map<String, Object> config = getRescatalogConfig(rescatalogId);
        if (config == null) {
            log.warn("数据清理跳过：未找到资料集配置 {}", rescatalogId);
            return 0L;
        }
        String targetConnectId = str(config.get("target_connect_id"));
        String tableCode = str(config.get("table_code"));
        String databaseType = str(config.get("database_type")).toLowerCase();
        if (targetConnectId.isEmpty() || tableCode.isEmpty()) {
            log.warn("数据清理跳过：资料集 {} 未发布或未配置目标库", rescatalogId);
            return 0L;
        }

        Map<String, Object> rule = getCleanRule(rescatalogId);
        if (rule == null) {
            log.info("数据清理跳过：资料集 {} 未配置清理规则", rescatalogId);
            return 0L;
        }
        String cleanRuleId = str(rule.get("clean_rule_id"));
        if (!"1".equals(str(rule.get("enabled")))) {
            log.info("数据清理跳过：资料集 {} 清理功能未开启", rescatalogId);
            return 0L;
        }
        List<Map<String, Object>> conditions = getCleanConditions(cleanRuleId);
        if (conditions == null || conditions.isEmpty()) {
            log.info("数据清理跳过：资料集 {} 无清理条件", rescatalogId);
            return 0L;
        }

        long deleted;
        try {
            if (isRelationalDb(databaseType)) {
                deleted = deleteRelational(targetConnectId, tableCode, databaseType, conditions);
            } else if ("neo4j".equals(databaseType)) {
                deleted = neo4jGather.deleteByConditions(targetConnectId, tableCode, conditions);
            } else if ("elasticsearch".equals(databaseType)) {
                deleted = deleteElasticsearch(targetConnectId, tableCode, conditions);
            } else {
                log.warn("数据清理跳过：暂不支持的目标库类型 {}", databaseType);
                return 0L;
            }
        } catch (Exception e) {
            log.error("资料集 {} 数据清理执行失败", rescatalogId, e);
            throw new RuntimeException("数据清理执行失败: " + e.getMessage(), e);
        }

        updateLastCleanTime(rescatalogId, str(rule.get("clean_time")));
        log.info("资料集 {} 数据清理完成，删除 {} 条", rescatalogId, deleted);
        return deleted;
    }

    private long deleteRelational(String targetConnectId, String tableCode, String databaseType,
                                  List<Map<String, Object>> conditions) {
        if (conditions.isEmpty()) {
            return 0L;
        }
        // 构造参数化 DELETE SQL（:field 占位符绑定条件值，避免注入并删除所有匹配行）
        StringBuilder sql = new StringBuilder("DELETE FROM ").append(quote(tableCode, databaseType)).append(" WHERE ");
        List<String> conds = new ArrayList<>();
        Map<String, Object> data = new HashMap<>();
        for (Map<String, Object> cond : conditions) {
            String field = str(cond.get("field_name"));
            if (field.isEmpty()) {
                continue;
            }
            String op = mapOperator(str(cond.get("operator")));
            conds.add(quote(field, databaseType) + " " + op + " :" + field);
            data.put(field, cond.get("condition_value"));
        }
        if (conds.isEmpty()) {
            return 0L;
        }
        sql.append(String.join(" AND ", conds));

        // 按资料集配置的目标库表执行删除：临时 DM + $DM_String（与数据按需获取 DataOnDemand 同一套机制），
        // 通过 persistenceUnit=目标数据源 走目标库 UTF-8 连接，data 绑定 :field 参数。
        String namespace = "clean_tmp";
        String id = "del_" + System.nanoTime();
        String persistenceUnit = resolvePersistenceUnitByConnect(targetConnectId, databaseType);
        String dmContent = buildDmContent(namespace, id, sql.toString(), persistenceUnit);
        writeTempDm(namespace, id, dmContent);
        Map<String, Object> execParam = new HashMap<>();
        execParam.put("dataId", namespace + "." + id);
        execParam.put("$DM_String", dmContent);
        if (persistenceUnit != null && !persistenceUnit.isEmpty()) {
            execParam.put("persistenceUnit", persistenceUnit);
        }
        log.info("数据清理通过临时DM执行 DELETE SQL=[{}], data={}, persistenceUnit={}", sql, data, persistenceUnit);
        // 复用 DM 引擎动态解析（$DM_String）+ 目标数据源 JdbcTemplate，执行写操作（NamedParameterJdbcTemplate.update）
        com.sunsheen.hearken.dev.dao.jform.util.JdbcTemplate jt = dataSources.getJdbcTemplate(execParam);
        int n = jt.update(sql.toString(), data);
        log.info("数据清理临时DM(DELETE)执行完成，删除 {} 行", n);
        return n;
    }

    private long deleteElasticsearch(String targetConnectId, String indexName,
                                     List<Map<String, Object>> conditions) {
        StringBuilder must = new StringBuilder();
        boolean first = true;
        for (Map<String, Object> cond : conditions) {
            String field = str(cond.get("field_name"));
            if (field.isEmpty()) {
                continue;
            }
            String op = str(cond.get("operator"));
            Object value = cond.get("condition_value");
            if (!first) {
                must.append(",");
            }
            first = false;
            String queryType;
            if ("eq".equals(op)) {
                queryType = "match_phrase";
            } else {
                queryType = "range";
            }
            if ("range".equals(queryType)) {
                String rangeOp = mapEsRange(op);
                must.append("{\"range\":{\"").append(escapeJson(field)).append("\":{\"")
                        .append(rangeOp).append("\":").append(toJsonValue(value)).append("}}}");
            } else {
                must.append("{\"match_phrase\":{\"").append(escapeJson(field)).append("\":")
                        .append(toJsonValue(value)).append("}}");
            }
        }
        if (must.length() == 0) {
            return 0L;
        }
        String dsl = "{\"query\":{\"bool\":{\"must\":[" + must + "]}},\"size\":1}";
        return esGather.deleteByQuery(targetConnectId, indexName, dsl);
    }

    private String mapOperator(String op) {
        if ("gt".equalsIgnoreCase(op)) {
            return ">";
        } else if ("lt".equalsIgnoreCase(op)) {
            return "<";
        } else if ("gte".equalsIgnoreCase(op)) {
            return ">=";
        } else if ("lte".equalsIgnoreCase(op)) {
            return "<=";
        }
        return "=";
    }

    private String mapEsRange(String op) {
        if ("gt".equalsIgnoreCase(op)) {
            return "gt";
        } else if ("lt".equalsIgnoreCase(op)) {
            return "lt";
        } else if ("gte".equalsIgnoreCase(op)) {
            return "gte";
        } else if ("lte".equalsIgnoreCase(op)) {
            return "lte";
        }
        return "gt";
    }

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

    private Map<String, Object> getCleanRule(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectCleanRule");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    private List<Map<String, Object>> getCleanConditions(String cleanRuleId) {
        // 通过临时 DM + $DM_String 读取系统库清理条件（persistenceUnit=default 指向 hkbdst-db，UTF-8 正确解码中文）
        try {
            String sql = "SELECT condition_id, clean_rule_id, rescatalog_id, field_name, operator, condition_value, condition_seq "
                    + "FROM bdst_rescatalog_clean_condition WHERE clean_rule_id = :clean_rule_id ORDER BY condition_seq ASC";
            String namespace = "clean_tmp";
            String id = "sel_" + System.nanoTime();
            String dmContent = buildDmContent(namespace, id, sql, "default");
            writeTempDm(namespace, id, dmContent);
            Map<String, Object> execParam = new HashMap<>();
            execParam.put("dataId", namespace + "." + id);
            execParam.put("$DM_String", dmContent);
            execParam.put("persistenceUnit", "default");
            execParam.put("clean_rule_id", cleanRuleId);
            IDataPort dbExecComponent = inter.getIDataPortByComponentName("DatabaseQueryForListComponent");
            List<Map<String, Object>> list = (List<Map<String, Object>>) dbExecComponent.run(execParam);
            log.info("读取清理条件 cleanRuleId={} 共 {} 条", cleanRuleId, list == null ? 0 : list.size());
            return list;
        } catch (Exception e) {
            log.error("读取清理条件失败 cleanRuleId={}", cleanRuleId, e);
            throw new RuntimeException("读取清理条件失败: " + e.getMessage(), e);
        }
    }

    private void updateLastCleanTime(String rescatalogId, String cleanTime) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("rescatalog_id", rescatalogId);
            data.put("clean_time", cleanTime);
            data.put("last_clean_time", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            Map<String, Object> record = new HashMap<>();
            record.put("dataId", "DataPush.updateCleanRuleTime");
            record.put("data", data);
            saveData.run(record);
        } catch (Exception e) {
            log.warn("更新清理时间失败: {}", e.getMessage());
        }
    }

    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    /**
     * 读取 DM 存储目录（与数据按需获取 DataOnDemand 一致）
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
     * 生成 HK6.0 DM 文件内容（与 DataOnDemand 一致）
     */
    private String buildDmContent(String namespace, String id, String sql, String persistenceUnit) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<sqlMap namespace=\"").append(namespace).append("\">\n");
        sb.append("    <database id=\"").append(id).append("\" resultMap=\"java.util.HashMap\"");
        if (persistenceUnit != null && !persistenceUnit.isEmpty()) {
            sb.append(" persistenceUnit=\"$P.persistenceUnit\"");
        }
        sb.append(" description=\"数据清理临时SQL\">\n");
        sb.append("        <![CDATA[\n");
        sb.append(sql).append("\n");
        sb.append("        ]]>\n");
        sb.append("    </database>\n");
        sb.append("</sqlMap>\n");
        return sb.toString();
    }

    /**
     * 将临时 DM 写入 DM 存储目录（供引擎加载/持久化），写入前清理旧的 clean_tmp 临时文件避免累积
     */
    private void writeTempDm(String namespace, String id, String dmContent) {
        try {
            String dirPath = getDmDir();
            File dir = new File(dirPath);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("创建DM存储目录失败: " + dirPath);
            }
            // 清理历史临时 DM 文件（clean_tmp_*.dm）
            File[] old = dir.listFiles((d, name) -> name.startsWith("clean_tmp_") && name.endsWith(".dm"));
            if (old != null) {
                for (File f : old) {
                    try {
                        f.delete();
                    } catch (Exception ignore) {
                    }
                }
            }
            String dataId = namespace + "." + id;
            File dmFile = new File(dir, dataId.replace(".", "_") + ".dm");
            Files.write(Paths.get(dmFile.getAbsolutePath()), dmContent.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("写入临时DM文件失败", e);
        }
    }

    /**
     * 按目标连接解析持久化单元名：优先按资料集配置的 db_schema 映射，找不到则回退到默认数据源名
     */
    private String resolvePersistenceUnitByConnect(String targetConnectId, String databaseType) {
        // 查询该连接对应的 db_schema，映射到 application-dev.yml 中配置的数据源 persistenceUnit
        try {
            Map<String, Object> param = new HashMap<>();
            param.put("connect_id", targetConnectId);
            param.put("dataId", "Connention.getConfigById");
            List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
            if (list != null && !list.isEmpty()) {
                String dbSchema = str(list.get(0).get("db_schema"));
                switch (dbSchema.toLowerCase()) {
                    case "hkbdst-db":
                        return "default";
                    case "hkbdst-ods":
                        return "hkbdstods";
                    case "hkbdst-dm":
                        return "hkbdstdm";
                    case "hkbdst-dw":
                        return "hkbdstdw";
                    case "cds_pro":
                        return "cdspro";
                    default:
                        break;
                }
            }
        } catch (Exception e) {
            log.warn("查询目标连接配置失败: {}", e.getMessage());
        }
        // 回退：MySQL 目标库默认映射 hkbdstods
        if ("mysql".equals(databaseType)) {
            return "hkbdstods";
        }
        return "default";
    }

    private String quote(String name, String databaseType) {
        if ("mysql".equals(databaseType)) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    private String escapeJson(String v) {
        return v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String toJsonValue(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v.toString();
        }
        return "\"" + escapeJson(v.toString()) + "\"";
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
