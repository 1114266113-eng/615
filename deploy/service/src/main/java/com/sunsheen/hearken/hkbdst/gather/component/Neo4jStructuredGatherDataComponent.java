package com.sunsheen.hearken.hkbdst.gather.component;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.hearken.hkbdst.common.db.util.LogErrorRecord;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferInfo;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferProgress;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Service("Neo4jStructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class Neo4jStructuredGatherDataComponent extends ABaseComponent {

    private static final int PAGE_SIZE = 1000;


    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryData;

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;
    // 缓存Driver
    private final Map<String, Driver> driverCache = new ConcurrentHashMap<>();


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
        String inDbConfigId = (String) tableConfig.get("in_db_config_id");
        if (!StringUtils.hasText(label)) {
            throw new RuntimeException("未指定源节点标签");
        }

        int depth = StringUtils.hasText(relationDepth) ? Integer.parseInt(relationDepth) : 1;

        // 构建字段映射
        Map<String, String> fieldMapping = new LinkedHashMap<>();
        List<String> targetFields = new ArrayList<>();
        targetFields.add("bdst_in_config_id");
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
        List<DataTransferInfo> dataTransferInfos=new ArrayList<>();
        try {
            registerNeo4jDataSource(sourceConnectId,getConnectionConfig(sourceConnectId));
            //采集任务启动
             String buildNodeCountQuery = buildNodeCountQuery(label);
            Map rs =new HashMap();
            rs.put("dataId", "selectNeo4jData.insertAndSelect");
            rs.put("sql", buildNodeCountQuery);
            rs.put("persistenceUnit", sourceConnectId);
            List<Map> countNode=(List<Map>)queryData.run(rs);
            if (countNode.size()>0){
                Object value = countNode.get(0).get("total");
                long totalCount = value == null ? 0 : ((Number) value).longValue();
                 dataTransferInfos = addDataTransferInfo(tableConfig, totalCount);
            }
            // 0. 先删除目标数据库中相同标签的节点和关系
            log.info("开始清理目标数据库中的旧数据，标签: {}", targetTableName);
            cleanTargetDatabase(targetConnectId, targetTableName);
            log.info("旧数据清理完成");
            // 1. 采集节点数据
            String nodeQuery = buildNodeQuery(label, fieldList);
            log.info("开始采集节点数据");
            long nodeStartTime = System.currentTimeMillis();
            int nodeTotal = gatherNodes(nodeQuery, sourceConnectId, targetTableName,
                    targetFields, fieldMapping, targetConnectId, inDbConfigId,dataTransferInfos.get(0));
            long nodeDuration = System.currentTimeMillis() - nodeStartTime;
            log.info("节点采集完成，共 {} 条，耗时 {} ms", nodeTotal, nodeDuration);
            if (nodeTotal > 0) {
                Map param = new HashMap<>();
                param.put("dataId", "dbconfigRecord.insertRecord");
                Map data = new HashMap<>();
                data.put("bdst_in_config_id", inDbConfigId);
                data.put("data_count", nodeTotal);
                data.put("success_data_count", nodeTotal);
                data.put("duration_time", nodeDuration);
                param.put("data", data);
                saveData.run(param);
                //修改采集任务时间
                param.put("dataId", "StructuredGather.updateFileConfigTimeAndDataCount");
                data.put("data_count", nodeTotal);
                data.put("rescatalog_id", tableConfig.get("rescatalog_id"));
                saveData.run(param);
            }
            // 2. 采集关系数据
            String relationQuery = buildRelationQuery(label, depth);
            log.info("开始采集关系数据");
            int relationTotal = gatherRelations(relationQuery, sourceConnectId,
                    targetTableName, targetConnectId,inDbConfigId,dataTransferInfos.get(0));
            log.info("关系采集完成，共 {} 条", relationTotal);

            log.info("全部采集完成，节点: {} 条，关系: {} 条", nodeTotal, relationTotal);
            dataTransferInfos.get(0).setSuccessSize(nodeTotal);
        } catch (Exception e) {
            dataTransferInfos.get(0).setStatus(-1);
            dataTransferInfos.get(0).setStatusName("采集失败");
            LogErrorRecord.recordError(0, targetConnectId);
            throw new RuntimeException("采集失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建节点查询
     */
    private String buildNodeQuery(String label, List<Map<String, Object>> fieldList) {
        // 构建字段列表，添加 elementId
        List<String> fieldParts = new ArrayList<>();

        // 添加 elementId
        fieldParts.add("elementId(n) AS _elementId");

        // 添加用户配置的字段
        fieldList.stream()
                .filter(f -> StringUtils.hasText((String) f.get("source_field")))
                .forEach(f -> {
                    String sourceField = (String) f.get("source_field");
                    fieldParts.add("n." + sourceField + " AS " + sourceField);
                });

        String fields = String.join(", ", fieldParts);
        String orderField = fieldList.stream()
                .findFirst()
                .map(f -> "n." + f.get("source_field"))
                .orElse("elementId(n)");

        return "MATCH (n:" + label + ") RETURN " + fields + " ORDER BY " + orderField;
    }

    /**
     * 构建关系查询
     */
    private String buildRelationQuery(String label, int depth) {
        return "MATCH (n:" + label + ")-[r*1.." + depth + "]-(m) " +
                "RETURN n, r, m ORDER BY elementId(n)";
    }

    private int gatherNodes(String cypherQuery, String sourceConnectId,
                            String targetTableName, List<String> targetFields,
                            Map<String, String> fieldMapping, String targetConnectId,String inDbConfigId,DataTransferInfo dataTransferInfos) {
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

                        // 获取源的 elementId 作为节点的 id
                        String sourceElementId = (String) row.get("_elementId");
                        if (StringUtils.hasText(sourceElementId)) {
                            // 直接使用 sourceElementId 作为 id
                            newRow.put("id", sourceElementId);
                            newRow.put("bdst_in_config_id", inDbConfigId);
                            // 同时也保存一份原始的 source_element_id（可选）
                            newRow.put("source_element_id", sourceElementId);
                        } else {
                            // 如果没有 _elementId，生成 UUID
                            newRow.put("id", UUID.randomUUID().toString().replace("-", ""));
                        }

                        // 映射用户配置的字段
                        fieldMapping.forEach((source, target) -> {
                            Object val = row.get(source);
                            if (val instanceof org.neo4j.driver.types.Node) {
                                val = ((org.neo4j.driver.types.Node) val).asMap();
                            }
                            newRow.put(target, val);
                        });

                        return newRow;
                    })
                    .collect(Collectors.toList());

            // 插入节点数据（不需要额外添加 source_element_id）
            taskExecutor.execute(() -> {
                insertBatch(targetTableName, targetFields, transformed, targetConnectId,inDbConfigId, dataTransferInfos);
            });

            total += data.size();
            log.info("已采集节点 {} 条", total);

            if (data.size() < PAGE_SIZE) {
                break;
            }
            skip += PAGE_SIZE;
        }

        return total;
    }
    private int gatherRelations(String cypherQuery, String sourceConnectId,
                                String targetTableName, String targetConnectId,String  inDbConfigId,DataTransferInfo dataTransferInfos) {
        String relationTableName = targetTableName + "_relation";
        int skip = 0;
        int totalQueried = 0;
        int totalInserted = 0;

        while (true) {
            String pageQuery = cypherQuery + " SKIP " + skip + " LIMIT " + PAGE_SIZE;
            List<Map<String, Object>> data = executeQuery(sourceConnectId, pageQuery);

            if (data.isEmpty()) {
                break;
            }

            // 转换关系数据
            List<Map<String, Object>> transformed = new ArrayList<>();
            for (Map<String, Object> row : data) {
                Object relObj = row.get("r");

                if (relObj instanceof List) {
                    List<?> relList = (List<?>) relObj;
                    for (Object relItem : relList) {
                        if (relItem instanceof org.neo4j.driver.types.Relationship) {
                            org.neo4j.driver.types.Relationship relationship =
                                    (org.neo4j.driver.types.Relationship) relItem;
                            // 不再需要 targetConnectId，直接用 relationship 构建
                            Map<String, Object> newRow = buildRelationRow(relationship);
                            if (newRow != null && !newRow.isEmpty()) {
                                transformed.add(newRow);
                            }
                        }
                    }
                } else if (relObj instanceof org.neo4j.driver.types.Relationship) {
                    org.neo4j.driver.types.Relationship relationship =
                            (org.neo4j.driver.types.Relationship) relObj;
                    Map<String, Object> newRow = buildRelationRow(relationship);
                    if (newRow != null && !newRow.isEmpty()) {
                        transformed.add(newRow);
                    }
                }
            }

            // 插入关系数据
            if (!transformed.isEmpty()) {
                log.info("转换后的第一条关系数据: {}", transformed.get(0));
                final int[] insertedCount = {0};
                taskExecutor.execute(() -> {
                    insertedCount[0] = insertRelations(relationTableName, transformed, targetConnectId,inDbConfigId,dataTransferInfos);
                });
                totalInserted += insertedCount[0];
                log.info("本批次实际插入关系 {} 条", insertedCount[0]);
            } else {
                log.warn("本批次没有转换出任何关系数据");
            }

            totalQueried += data.size();
            log.info("已查询 {} 条记录，已插入 {} 条关系", totalQueried, totalInserted);

            if (data.size() < PAGE_SIZE) {
                break;
            }
            skip += PAGE_SIZE;
        }

        log.info("关系采集完成，共查询 {} 条记录，实际插入 {} 条关系", totalQueried, totalInserted);
        return totalInserted;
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

    private int insertBatch(String table, List<String> fields,
                            List<Map<String, Object>> data, String connectId,String inDbConfigId,DataTransferInfo dataTransferInfos) {
        if (data == null || data.isEmpty()) {
            log.warn("数据为空，跳过插入");
            return 0;
        }

        int totalInserted = 0;

        try {
            Driver driver = getOrCreateDriver(connectId);

            try (Session session = driver.session()) {
                data.forEach(row -> {
                    if (!row.containsKey("id") || row.get("id") == null) {
                        row.put("id", UUID.randomUUID().toString().replace("-", ""));
                    }
                });

                // 构建Cypher语句
                String fieldsStr = fields.stream()
                        .filter(StringUtils::hasText)
                        .map(f -> f + ": node." + f)
                        .collect(Collectors.joining(", "));
                fieldsStr += ", id: node.id, bdst_in_config_id: node.bdst_in_config_id";

                String cypher = "UNWIND $batch AS node CREATE (n:`" + table + "` {" + fieldsStr + "})";

                int batchSize = 500;
                for (int i = 0; i < data.size(); i += batchSize) {
                    int end = Math.min(i + batchSize, data.size());
                    List<Map<String, Object>> batch = data.subList(i, end);

                    Map<String, Object> params = new HashMap<>();
                    params.put("batch", batch);

                    session.run(cypher, params);
                    totalInserted += batch.size();
                    log.info("已插入 {}/{} 条", end, data.size());
                }

                log.info("Neo4j批量插入成功，共 {} 条", data.size());
                return totalInserted;

            }

        } catch (Exception e) {
            LogErrorRecord.recordError(totalInserted, inDbConfigId);
            dataTransferInfos.setStatus(-1);
            dataTransferInfos.setStatusName("采集失败");
            log.error("Neo4j批量插入失败", e);
            throw new RuntimeException("Neo4j批量插入失败: " + e.getMessage(), e);
        }
    }
    /**
     * 构建关系行数据 - 从源数据库查询节点的 id 属性
     */
    private Map<String, Object> buildRelationRow(org.neo4j.driver.types.Relationship relationship) {
        Map<String, Object> newRow = new LinkedHashMap<>();

        // 直接使用关系中的 elementId
        newRow.put("start_node_id", relationship.startNodeElementId());
        newRow.put("end_node_id", relationship.endNodeElementId());
        newRow.put("relation_type", relationship.type());
        newRow.put("properties", relationship.asMap().toString());
        newRow.put("elementId", relationship.elementId());
        newRow.put("id", UUID.randomUUID().toString().replace("-", ""));

        return newRow;
    }
    private int insertRelations(String relationTableName, List<Map<String, Object>> data, String connectId,String inDbConfigId,DataTransferInfo dataTransferInfos) {
        if (data == null || data.isEmpty()) {
            log.warn("关系数据为空，跳过插入");
            return 0;
        }

        log.info("准备插入 {} 条关系，第一条数据: {}", data.size(), data.get(0));
        int totalInserted = 0;
        try {
            Driver driver = getOrCreateDriver(connectId);

            try (Session session = driver.session()) {
                String relType = relationTableName.replaceAll("[^a-zA-Z0-9_]", "_");

                // 直接使用 id 匹配（id 就是 elementId）
                String cypher =
                        "UNWIND $batch AS rel " +
                                "MATCH (startNode {id: rel.start_node_id}) " +
                                "MATCH (endNode {id: rel.end_node_id}) " +      // id 就是 elementId
                                "CREATE (startNode)-[r:`" + relType + "`]->(endNode) " +
                                "SET " +
                                "  r.id = rel.id, " +
                                "  r.relation_type = rel.relation_type, " +
                                "  r.properties = rel.properties, " +
                                "  r.source_element_id = rel.elementId " +
                                "RETURN count(r)";

                int batchSize = 500;
                for (int i = 0; i < data.size(); i += batchSize) {
                    int end = Math.min(i + batchSize, data.size());
                    List<Map<String, Object>> batch = data.subList(i, end);

                    Map<String, Object> params = new HashMap<>();
                    params.put("batch", batch);

                    log.info("执行关系插入，批次 {}-{}, 关系类型: {}", i, end, relType);

                    Result result = session.run(cypher, params);
                    if (result.hasNext()) {
                        Record record = result.next();
                        long count = record.get(0).asLong();
                        totalInserted += count;
                        log.info("本批次成功创建 {} 条关系", count);
                    }
                }

                log.info("Neo4j关系批量插入完成，共 {} 条", totalInserted);
                return totalInserted;

            }

        } catch (Exception e) {
            LogErrorRecord.recordError(totalInserted, inDbConfigId);
            dataTransferInfos.setStatus(-1);
            dataTransferInfos.setStatusName("采集失败");
            log.error("Neo4j关系批量插入失败", e);
            throw new RuntimeException("Neo4j关系批量插入失败: " + e.getMessage(), e);
        }
    }
    private Driver getOrCreateDriver(String connectId) {
        return driverCache.computeIfAbsent(connectId, id -> {
            Map<String, Object> connectionConfig = getConnectionConfig(id);
            String uri = String.format("bolt://%s:%s",
                    MapUtils.getString(connectionConfig, "db_server_ip"),
                    MapUtils.getString(connectionConfig, "db_server_port"));
            String username = MapUtils.getString(connectionConfig, "db_username");
            String password = MapUtils.getString(connectionConfig, "db_password");
            return GraphDatabase.driver(uri, AuthTokens.basic(username, password));
        });
    }
    /**
     * 清理目标数据库中的旧数据
     */
    private void cleanTargetDatabase(String targetConnectId, String targetTableName) {
        try {
            Driver driver = getOrCreateDriver(targetConnectId);
            try (Session session = driver.session()) {
                // 1. 先删除所有关系（包括关系表和关系类型）
                String relationTableName = targetTableName + "_relation";

                // 删除关系类型为 targetTableName 的关系
                String deleteRelations = "MATCH ()-[r:`" + targetTableName + "`]-() DELETE r";
                Result relResult = session.run(deleteRelations);
                log.info("已删除 {} 类型的关系", targetTableName);

                // 删除关系类型为 relationTableName 的关系
                String deleteRelationTable = "MATCH ()-[r:`" + relationTableName + "`]-() DELETE r";
                Result relTableResult = session.run(deleteRelationTable);
                log.info("已删除 {} 类型的关系", relationTableName);
                // 2. 删除所有节点
                session.run("MATCH (n:`" + targetTableName + "`) DETACH DELETE n");
                log.info("已删除 {} 类型的所有节点", targetTableName);
            }
        } catch (Exception e) {
            LogErrorRecord.recordError(0, targetConnectId);
            log.error("清理目标数据库失败: {}", e.getMessage(), e);
            throw new RuntimeException("清理目标数据库失败: " + e.getMessage(), e);
        }
    }
    private List<DataTransferInfo> addDataTransferInfo(Map tableConfig,  long source_totalCount) {
        // TODO Auto-generated method stub
        DataTransferInfo dataTransferInfo = new DataTransferInfo();
        dataTransferInfo.setIn_db_config_id((String) tableConfig.get("in_db_config_id"));
        dataTransferInfo.setIn_db_config_name((String) tableConfig.get("in_db_config_name"));
        dataTransferInfo.setSize(source_totalCount);
        dataTransferInfo.setStatusName("正在传输");
        dataTransferInfo.setStatus(0);
        dataTransferInfo.setName("Neo4j数据");
        List<DataTransferInfo> dataInfoList = new ArrayList<>();
        dataInfoList.add(dataTransferInfo);
        DataTransferProgress.addDataInfoListForCurrentUser(dataInfoList);
        return dataInfoList;
    }
    private String buildNodeCountQuery(String label) {
        return "MATCH (n:" + label + ") RETURN count(n) AS total";
    }

    /**
     * 数据接入：将结构化数据直接写入 Neo4j 节点（复用采集构件的 Driver 与 Cypher 写入机制）
     *
     * @param targetConnectId 目标 Neo4j 连接ID
     * @param label           节点标签（目标资料集节点标签）
     * @param fieldList       字段名列表（节点属性名）
     * @param dataList        待写入数据行（每行 Map：属性名 -> 值，已含 id / bdst_in_config_id）
     */
    public void pushNodes(String targetConnectId, String label, List<String> fieldList,
                          List<Map<String, Object>> dataList, String inDbConfigId) {
        if (dataList == null || dataList.isEmpty()) {
            log.warn("数据为空，跳过Neo4j节点写入");
            return;
        }
        Driver driver = getOrCreateDriver(targetConnectId);
        try (Session session = driver.session()) {
            dataList.forEach(row -> {
                if (!row.containsKey("id") || row.get("id") == null) {
                    row.put("id", UUID.randomUUID().toString().replace("-", ""));
                }
                if (!row.containsKey("bdst_in_config_id") || row.get("bdst_in_config_id") == null) {
                    row.put("bdst_in_config_id", inDbConfigId);
                }
            });

            // 构建 Cypher：UNWIND 批量建节点
            String fieldsStr = fieldList.stream()
                    .filter(StringUtils::hasText)
                    .map(f -> f + ": node." + f)
                    .collect(Collectors.joining(", "));
            fieldsStr += ", id: node.id, bdst_in_config_id: node.bdst_in_config_id";

            String cypher = "UNWIND $batch AS node CREATE (n:`" + label + "` {" + fieldsStr + "})";

            int batchSize = 500;
            for (int i = 0; i < dataList.size(); i += batchSize) {
                int end = Math.min(i + batchSize, dataList.size());
                List<Map<String, Object>> batch = dataList.subList(i, end);
                Map<String, Object> params = new HashMap<>();
                params.put("batch", batch);
                session.run(cypher, params);
                log.info("Neo4j数据接入已写入 {}/{} 条", end, dataList.size());
            }
        } catch (Exception e) {
            log.error("Neo4j数据接入写入失败", e);
            throw new RuntimeException("Neo4j数据接入写入失败: " + e.getMessage(), e);
        }
    }

    /**
     * 判重查询：按组合字段查询目标标签下是否存在相同属性组合的节点（复用 Driver 与参数化 Cypher）
     *
     * @param targetConnectId 目标 Neo4j 连接ID
     * @param label           节点标签
     * @param fields          判重字段名列表（节点属性名）
     * @param row             待判重数据行
     * @return 命中节点数（&gt;0 表示已存在重复）
     */
    public long countByFields(String targetConnectId, String label, List<String> fields,
                              Map<String, Object> row) {
        Driver driver = getOrCreateDriver(targetConnectId);
        try (Session session = driver.session()) {
            List<String> conds = new ArrayList<>();
            Map<String, Object> params = new HashMap<>();
            for (String f : fields) {
                Object v = row.get(f);
                params.put(f, v == null ? "" : v);
                conds.add("n.`" + f + "` = $" + f);
            }
            String cypher = "MATCH (n:`" + label + "`) WHERE " + String.join(" AND ", conds)
                    + " RETURN count(n) AS cnt";
            Result result = session.run(cypher, params);
            if (result.hasNext()) {
                Object cnt = result.next().get("cnt").asObject();
                return cnt instanceof Number ? ((Number) cnt).longValue() : 0L;
            }
            return 0L;
        } catch (Exception e) {
            log.error("Neo4j判重查询失败", e);
            throw new RuntimeException("Neo4j判重查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 数据清理：按条件删除目标标签下满足条件的节点（复用 Driver 与参数化 Cypher）
     *
     * @param targetConnectId 目标 Neo4j 连接ID
     * @param label           节点标签
     * @param conditions      清理条件列表，每个元素含 field_name(属性名)、operator(eq/gt/lt/gte/lte)、condition_value
     * @return 删除节点数
     */
    public long deleteByConditions(String targetConnectId, String label,
                                   List<Map<String, Object>> conditions) {
        Driver driver = getOrCreateDriver(targetConnectId);
        try (Session session = driver.session()) {
            if (conditions == null || conditions.isEmpty()) {
                return 0L;
            }
            List<String> conds = new ArrayList<>();
            Map<String, Object> params = new HashMap<>();
            int idx = 0;
            for (Map<String, Object> cond : conditions) {
                String field = cond.get("field_name") == null ? "" : cond.get("field_name").toString();
                if (field.isEmpty()) {
                    continue;
                }
                String op = cond.get("operator") == null ? "eq" : cond.get("operator").toString();
                String opSymbol = mapOperator(op);
                String paramName = "p" + idx++;
                params.put(paramName, cond.get("condition_value"));
                conds.add("n.`" + field + "` " + opSymbol + " $" + paramName);
            }
            if (conds.isEmpty()) {
                return 0L;
            }
            String cypher = "MATCH (n:`" + label + "`) WHERE " + String.join(" AND ", conds)
                    + " DETACH DELETE n RETURN count(n) AS cnt";
            Result result = session.run(cypher, params);
            if (result.hasNext()) {
                Object cnt = result.next().get("cnt").asObject();
                return cnt instanceof Number ? ((Number) cnt).longValue() : 0L;
            }
            return 0L;
        } catch (Exception e) {
            log.error("Neo4j数据清理失败", e);
            throw new RuntimeException("Neo4j数据清理失败: " + e.getMessage(), e);
        }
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
}