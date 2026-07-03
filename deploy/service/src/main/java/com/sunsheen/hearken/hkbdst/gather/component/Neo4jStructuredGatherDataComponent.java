package com.sunsheen.hearken.hkbdst.gather.component;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service("Neo4jStructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class Neo4jStructuredGatherDataComponent extends ABaseComponent {

    private static final int PAGE_SIZE = 1000;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    private IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryData;
    @Autowired
    @Qualifier("SaveDataComponent")
    private  IDataPort saveData;

    @Override
    @WebRemote
    @Component(name = "Neo4jStructuredGatherDataComponent", memo = "获取Neo4j图数据并采集", type = "data")
    @Params({
            @ParamItem(type = "java.util.Map", name = "tableConfig", comment = "资料集采集配置"),
            @ParamItem(type = "java.util.List", name = "fieldList", comment = "字段映射配置")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        Map tableConfig = (Map) param.get("tableConfig");
        List<Map<String, Object>> fieldList = (List<Map<String, Object>>) param.get("fieldList");

        if (CollectionUtils.isEmpty(fieldList)) {
            throw new RuntimeException("字段映射配置不能为空");
        }

        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        if (!StringUtils.hasText(sourceConnectId)) {
            throw new RuntimeException("源连接ID不能为空");
        }
        // 执行采集
        doGather(tableConfig, fieldList, sourceConnectId);
        log.info("Neo4j数据采集完成");
        return "Neo4j数据采集成功";
    }

    private Map<String, Object> getConnectionConfig(String connectId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "StructuredGather.selectConfigById");
        param.put("connectId", connectId);
        List<Map> result = (List<Map>) queryData.run(param);
        if (CollectionUtils.isEmpty(result)) {
            throw new RuntimeException("未找到连接配置，connectId:" + connectId);
        }
        return result.get(0);
    }

    private void registerNeo4jDataSource(String connectId, Map<String, Object> connInfo) {
        if (ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).containDataSource(connectId)) {
            return;
        }

        String url = String.format("bolt://%s:%s",
                MapUtils.getString(connInfo, "db_server_ip"),
                MapUtils.getString(connInfo, "db_server_port"));

        Map<String, Object> config = new HashMap<>();
        config.put("url", url);
        config.put("username", MapUtils.getString(connInfo, "db_username"));
        config.put("password", MapUtils.getString(connInfo, "db_password"));

        ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J)
                .addDataSource(connectId, config);
        log.info("Neo4j数据源注册成功: {}", connectId);
    }

    private void doGather(Map tableConfig, List<Map<String, Object>> fieldList, String sourceConnectId) {
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetTableName = (String) tableConfig.get("target_table_name");
        String label = (String) tableConfig.get("source_table_name");
        String relationDepth = (String) tableConfig.get("relation_depth");

        if (!StringUtils.hasText(label)) {
            throw new RuntimeException("未指定源节点标签");
        }

        int depth = StringUtils.hasText(relationDepth) ? Integer.parseInt(relationDepth) : 1;

        // 构建字段映射
        Map<String, String> fieldMapping = new LinkedHashMap<>();
        List<String> targetFields = new ArrayList<>();
        for (Map<String, Object> field : fieldList) {
            String source = (String) field.get("source_field");
            String target = (String) field.get("target_field_name");
            if (StringUtils.hasText(source) && StringUtils.hasText(target)) {
                fieldMapping.put(source, target);
                targetFields.add(target);
            }
        }

        if (fieldMapping.isEmpty()) {
            throw new RuntimeException("字段映射不能为空");
        }

        try {
            // 1. 采集节点数据
            String nodeQuery = buildNodeQuery(label, fieldList);
            log.info("开始采集节点数据");
            int nodeTotal = gatherNodes(nodeQuery, sourceConnectId, targetTableName,
                    targetFields, fieldMapping, targetConnectId);
            log.info("节点采集完成，共 {} 条", nodeTotal);

            // 2. 采集关系数据
            String relationQuery = buildRelationQuery(label, depth);
            log.info("开始采集关系数据");
            int relationTotal = gatherRelations(relationQuery, sourceConnectId,
                    targetTableName, targetConnectId);
            log.info("关系采集完成，共 {} 条", relationTotal);

            log.info("全部采集完成，节点: {} 条，关系: {} 条", nodeTotal, relationTotal);

        } catch (Exception e) {
            throw new RuntimeException("采集失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建节点查询
     */
    private String buildNodeQuery(String label, List<Map<String, Object>> fieldList) {
        String fields = fieldList.stream()
                .filter(f -> StringUtils.hasText((String) f.get("source_field")))
                .map(f -> "n." + f.get("source_field") + " AS " + f.get("source_field"))
                .collect(Collectors.joining(", "));

        String returnClause = StringUtils.hasText(fields) ? fields : "n";
        String orderField = fieldList.stream()
                .findFirst()
                .map(f -> "n." + f.get("source_field"))
                .orElse("n");

        return "MATCH (n:" + label + ") RETURN " + returnClause + " ORDER BY " + orderField;
    }

    /**
     * 构建关系查询
     */
    private String buildRelationQuery(String label, int depth) {
        return "MATCH (n:" + label + ")-[r*1.." + depth + "]-(m) " +
                "RETURN n, r, m ORDER BY elementId(n)";
    }

    /**
     * 采集节点数据
     */
    private int gatherNodes(String cypherQuery, String sourceConnectId,
                            String targetTableName, List<String> targetFields,
                            Map<String, String> fieldMapping, String targetConnectId) {
        int skip = 0;
        int total = 0;

        while (true) {
            String pageQuery = cypherQuery + " SKIP " + skip + " LIMIT " + PAGE_SIZE;
            List<Map<String, Object>> data = executeQuery(sourceConnectId, pageQuery);

            if (data.isEmpty()) {
                break;
            }

            // 转换节点数据
            List<Map<String, Object>> transformed = data.stream()
                    .map(row -> {
                        Map<String, Object> newRow = new LinkedHashMap<>();
                        fieldMapping.forEach((source, target) -> {
                            Object val = row.get(source);
                            if (val instanceof org.neo4j.driver.types.Node) {
                                val = ((org.neo4j.driver.types.Node) val).asMap();
                            }
                            newRow.put(target, val);
                        });
                        newRow.put("id", UUID.randomUUID().toString().replace("-", ""));
                        return newRow;
                    })
                    .collect(Collectors.toList());

            // 插入节点数据
            insertBatch(targetTableName, targetFields, transformed, targetConnectId);

            total += data.size();
            log.info("已采集节点 {} 条", total);

            if (data.size() < PAGE_SIZE) {
                break;
            }
            skip += PAGE_SIZE;
        }

        return total;
    }

    /**
     * 采集关系数据
     */
    private int gatherRelations(String cypherQuery, String sourceConnectId,
                                String targetTableName, String targetConnectId) {
        String relationTableName = targetTableName + "_relation";
        List<String> relationFields = Arrays.asList("start_node_id", "end_node_id",
                "relation_type", "properties");
        int skip = 0;
        int total = 0;

        while (true) {
            String pageQuery = cypherQuery + " SKIP " + skip + " LIMIT " + PAGE_SIZE;
            List<Map<String, Object>> data = executeQuery(sourceConnectId, pageQuery);

            if (data.isEmpty()) {
                break;
            }

            // 转换关系数据
            List<Map<String, Object>> transformed = new ArrayList<>();
            for (Map<String, Object> row : data) {
                Object rel = row.get("r");
                if (rel instanceof org.neo4j.driver.types.Relationship) {
                    org.neo4j.driver.types.Relationship relationship =
                            (org.neo4j.driver.types.Relationship) rel;

                    Map<String, Object> newRow = new LinkedHashMap<>();
                    newRow.put("start_node_id", relationship.startNodeId());
                    newRow.put("end_node_id", relationship.endNodeId());
                    newRow.put("relation_type", relationship.type());
                    newRow.put("properties", relationship.asMap().toString());
                    newRow.put("id", UUID.randomUUID().toString().replace("-", ""));
                    transformed.add(newRow);
                }
            }

            // 插入关系数据
            if (!transformed.isEmpty()) {
                insertBatch(relationTableName, relationFields, transformed, targetConnectId);
            }

            total += data.size();
            log.info("已采集关系 {} 条", total);

            if (data.size() < PAGE_SIZE) {
                break;
            }
            skip += PAGE_SIZE;
        }

        return total;
    }

    private List<Map<String, Object>> executeQuery(String connectId, String cypher) {
         registerNeo4jDataSource(connectId,getConnectionConfig(connectId));
         Map rs =new HashMap();
         rs.put("dataId", "selectNeo4jData.insertAndSelect");
         rs.put("sql", cypher);
         rs.put("persistenceUnit", connectId);
        List<Map<String, Object>> mapList = (List<Map<String, Object>>)queryData.run(rs);
        return mapList;
    }
    private void insertBatch(String table, List<String> fields,
                             List<Map<String, Object>> data, String connectId) {
        if (data.isEmpty()) {
            log.warn("数据为空，跳过插入");
            return;
        }

        // 检查表名
        if (!StringUtils.hasText(table)) {
            throw new RuntimeException("表名不能为空");
        }

        // 检查字段
        if (CollectionUtils.isEmpty(fields)) {
            throw new RuntimeException("字段列表不能为空");
        }

        registerNeo4jDataSource(connectId, getConnectionConfig(connectId));

        try {
            // Neo4j使用Cypher创建节点
            String cypher = buildCypherInsert(table, fields);
            log.debug("执行Cypher: {}", cypher);

            // 确保每条数据都有id
            data.forEach(row -> {
                if (!row.containsKey("id")) {
                    row.put("id", UUID.randomUUID().toString().replace("-", ""));
                }
            });
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", "selectNeo4jData.insertAndSelect");
            param.put("persistenceUnit", connectId);
            for (Map<String, Object> row : data){
                row.put("sql", cypher);
            }
            param.put("data", data);
            List<Map> result = (List<Map>) saveData.run(param);
            log.info("Neo4j批量插入成功，共 {} 条", data.size());
        } catch (Exception e) {
            log.error("Neo4j批量插入失败", e);
            throw new RuntimeException("Neo4j批量插入失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建Cypher插入语句
     */
    private String buildCypherInsert(String label, List<String> fields) {
        List<String> validFields = fields.stream()
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
        if (validFields.isEmpty()) {
            throw new RuntimeException("没有有效的字段");
        }
        String params = validFields.stream()
                .map(f -> f + ":" + f)
                .collect(Collectors.joining(", "));
        params += ", id:id";
        return " CREATE (n:" + label + " {" + params + "})";
    }

}