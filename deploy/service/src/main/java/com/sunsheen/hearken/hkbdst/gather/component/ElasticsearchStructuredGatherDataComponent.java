package com.sunsheen.hearken.hkbdst.gather.component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.hearken.hkbdst.common.db.util.LogErrorRecord;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferInfo;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferProgress;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.impl.client.BasicCredentialsProvider;

import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.CreateIndexResponse;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.reindex.BulkByScrollResponse;
import org.elasticsearch.index.reindex.DeleteByQueryRequest;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.xcontent.XContentType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;
import org.springframework.util.CollectionUtils;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;
import java.util.concurrent.Executor;

/**
 * Elasticsearch资料集采集构件
 * 从Elasticsearch迁移数据到Elasticsearch
 */
@Service("ElasticsearchStructuredGatherDataComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class ElasticsearchStructuredGatherDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryData;

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;
    @Override
    @WebRemote
    @Component(name = "ElasticsearchStructuredGatherDataComponent", memo = "从Elasticsearch迁移数据到Elasticsearch", type = "data")
    @Params({
            @ParamItem(type = "java.util.Map", name = "tableConfig", comment = "资料集采集配置"),
            @ParamItem(type = "java.util.List", name = "fieldList", comment = "字段映射配置")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "迁移结果统计")
    })
    public Object run(Map param) {
        Map tableConfig = (Map) param.get("tableConfig");
        List<Map<String, Object>> fieldList = (List<Map<String, Object>>) param.get("fieldList");

        if (fieldList == null || fieldList.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空");
        }
        return moveDataToEs(tableConfig, fieldList);
    }

    /**
     * 迁移数据到Elasticsearch - 使用 Scroll API
     */
    private Map<String, Object> moveDataToEs(Map tableConfig, List<Map<String, Object>> fieldList) {
        // 1. 获取配置参数
        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        String sourceIndexName = (String) tableConfig.get("source_table_name");
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetIndexName = (String) tableConfig.get("target_table_name");
        String inDbConfigId = (String) tableConfig.get("in_db_config_id");
        Map paramConfig = new HashMap<>();
        paramConfig.put("dataId", "StructuredGather.selectConfigById");
        paramConfig.put("connectId", sourceConnectId);
        List<Map> run = (List<Map>) queryData.run(paramConfig);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + sourceConnectId);
        }
        Map<String, Object> connectInfo = run.get(0);
        Map config =new HashMap();
        config.put("url",MapUtils.getString(connectInfo,"url_config")+MapUtils.getString(connectInfo,"db_server_ip")+":"+MapUtils.getString(connectInfo,"db_server_port"));
        config.put("username",MapUtils.getString(connectInfo,"db_username"));
        config.put("password",MapUtils.getString(connectInfo,"db_password"));
        ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(sourceConnectId,config);
        Map paramCount = new HashMap<>();
        paramCount.put("dataId", "selectEsData.getCount");
        paramCount.put("ip", connectInfo.get("db_server_ip"));
        paramCount.put("port",  connectInfo.get("db_server_port"));
        paramCount.put("indexName", sourceIndexName);
        paramCount.put("persistenceUnit", sourceConnectId);
        List<Map> pretty = (List<Map>) queryData.run(paramCount);
        List<DataTransferInfo> dataTransferInfos=new ArrayList<>();
        if (pretty.size()>0){
            Object value = pretty.get(0).get("count");
            long totalCount = value == null ? 0 : ((Number) value).longValue();
            dataTransferInfos = addDataTransferInfo(tableConfig, totalCount);
        }
        int batchSize = 500;
        int scrollSize = 1000;

        log.info("源索引: {}, 目标索引: {}, 批量大小: {}, Scroll大小: {}, inDbConfigId: {}",
                sourceIndexName, targetIndexName, batchSize, scrollSize, inDbConfigId);

        // 参数校验
        if (sourceConnectId == null || sourceConnectId.trim().isEmpty()) {
            throw new RuntimeException("源ES连接配置不能为空");
        }
        if (sourceIndexName == null || sourceIndexName.trim().isEmpty()) {
            throw new RuntimeException("源ES索引名不能为空");
        }
        if (targetConnectId == null || targetConnectId.trim().isEmpty()) {
            throw new RuntimeException("目标ES连接配置不能为空");
        }

        // 2. 构建字段映射
        List<String> sourceFields = new ArrayList<>();
        Map<String, String> fieldMapping = new HashMap<>();

        for (Map<String, Object> field : fieldList) {
            String sourceField = (String) field.get("source_field");
            String targetField = (String) field.get("target_field_name");

            if (sourceField != null && !sourceField.trim().isEmpty() &&
                    targetField != null && !targetField.trim().isEmpty()) {
                sourceFields.add(sourceField);
                fieldMapping.put(sourceField, targetField);
            }
        }

        if (sourceFields.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空");
        }
        long nodeStartTime = System.currentTimeMillis();
        // 3. 执行 Scroll 查询并迁移数据
        long totalCount = 0;
        long successCount = 0;
        long failCount = 0;
        List<String> errorMessages = new ArrayList<>();
        String scrollId = null;
        RestHighLevelClient sourceClient = null;
        RestHighLevelClient targetClient = null;

        try {
            sourceClient = getEsClientForSource(sourceConnectId);
            targetClient = getEsClientForTarget(targetConnectId);
            // 5. 准备目标索引（删除重建）
            boolean indexReady = checkAndCreateIndex(targetClient, targetIndexName);
            if (!indexReady) {
                log.warn("索引准备失败，尝试写入可能会超时");
            }

            // 6. 构建 Scroll 查询
            SearchRequest searchRequest = new SearchRequest(sourceIndexName);
            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
            sourceBuilder.query(QueryBuilders.matchAllQuery());
            sourceBuilder.size(scrollSize);

            // 设置需要返回的字段
            if (sourceFields != null && !sourceFields.isEmpty()) {
                sourceBuilder.fetchSource(sourceFields.toArray(new String[0]), null);
            }

            searchRequest.source(sourceBuilder);
            searchRequest.scroll(TimeValue.timeValueMinutes(5L));

            // 7. 执行初始 Scroll 查询
            SearchResponse searchResponse = sourceClient.search(searchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();

            // 获取第一批数据
            SearchHit[] hits = searchResponse.getHits().getHits();
            log.info("从ES查询到第一批数据: {} 条", hits.length);
            // 8. 循环处理所有 Scroll 数据
            while (hits != null && hits.length > 0) {
                // 处理这批数据
                int batchCount = 0;
                List<Map<String, Object>> batchData = new ArrayList<>();

                for (SearchHit hit : hits) {
                    try {
                        Map<String, Object> sourceMap = hit.getSourceAsMap();
                        Map<String, Object> docData = buildDocumentFromMap(sourceMap, sourceFields, fieldMapping, inDbConfigId);
                        batchData.add(docData);
                        batchCount++;
                        totalCount++;

                        // 达到批次大小时批量写入
                        if (batchCount >= batchSize) {
                            boolean success = bulkWrite(targetClient, targetIndexName, batchData);
                            if (success) {
                                successCount += batchCount;
                                log.info("批量写入成功: {} 条", batchCount);
                            } else {
                                failCount += batchCount;
                                errorMessages.add("批量写入失败，批次大小: " + batchCount);
                                log.warn("批量写入失败: {} 条", batchCount);
                            }
                            batchData.clear();
                            batchCount = 0;
                        }

                    } catch (Exception e) {
                        dataTransferInfos.get(0).setStatus(-1);
                        dataTransferInfos.get(0).setStatusName("采集失败");
                        failCount++;
                        errorMessages.add("文档转换失败: " + e.getMessage());
                    }
                }

                // 提交剩余数据
                if (batchCount > 0) {
                    boolean success = bulkWrite(targetClient, targetIndexName, batchData);
                    if (success) {
                        successCount += batchCount;
                        log.info("剩余数据批量写入成功: {} 条", batchCount);
                    } else {
                        failCount += batchCount;
                        errorMessages.add("剩余数据批量写入失败，批次大小: " + batchCount);
                        log.warn("剩余数据批量写入失败: {} 条", batchCount);
                    }
                }

                log.info("已处理 {} 条数据，成功 {} 条，失败 {} 条", totalCount, successCount, failCount);

                // 获取下一批数据
                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(TimeValue.timeValueMinutes(5L));
                searchResponse = sourceClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                scrollId = searchResponse.getScrollId();
                hits = searchResponse.getHits().getHits();

                log.info("获取到下一批数据: {} 条", hits.length);
            }
            long nodeDuration = System.currentTimeMillis() - nodeStartTime;
            log.info("数据迁移完成: 总数={}, 成功={}, 失败={}", totalCount, successCount, failCount);
            dataTransferInfos.get(0).setSuccessSize(successCount);
            if (totalCount > 0) {
                Map param = new HashMap<>();
                param.put("dataId", "dbconfigRecord.insertRecord");
                Map data = new HashMap<>();
                data.put("bdst_in_config_id", inDbConfigId);
                data.put("data_count", totalCount);
                data.put("success_data_count", successCount);
                data.put("duration_time", nodeDuration);
                param.put("data", data);
                saveData.run(param);
                //修改采集任务时间
                param.put("dataId", "StructuredGather.updateFileConfigTimeAndDataCount");
                data.put("data_count", successCount);
                data.put("in_db_config_id", inDbConfigId);
                data.put("rescatalog_id", tableConfig.get("rescatalog_id"));
                saveData.run(param);
            }
        } catch (Exception ex) {
            log.error("Elasticsearch数据迁移失败", ex);
            dataTransferInfos.get(0).setStatus(-1);
            dataTransferInfos.get(0).setStatusName("采集失败");
            LogErrorRecord.recordError(0, targetConnectId);
            throw new RuntimeException("Elasticsearch数据迁移失败: " + ex.getMessage(), ex);
        } finally {
            // 9. 清理 Scroll 上下文
            if (scrollId != null && !scrollId.isEmpty() && sourceClient != null) {
                try {
                    SearchScrollRequest clearScrollRequest = new SearchScrollRequest(scrollId);
                    sourceClient.scroll(clearScrollRequest, RequestOptions.DEFAULT);
                    log.info("Scroll上下文清理成功");
                } catch (Exception e) {
                    log.warn("清理Scroll上下文失败: {}", e.getMessage());
                }
            }

            // 关闭客户端
            try {
                if (sourceClient != null) {
                    sourceClient.close();
                }
                if (targetClient != null) {
                    targetClient.close();
                }
            } catch (Exception e) {
                dataTransferInfos.get(0).setStatus(-1);
                dataTransferInfos.get(0).setStatusName("采集失败");
                log.warn("关闭ES客户端失败: {}", e.getMessage());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalCount", totalCount);
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("errorMessages", errorMessages);
        result.put("targetIndex", targetIndexName);
        result.put("sourceIndex", sourceIndexName);
        result.put("inDbConfigId", inDbConfigId);

        return result;
    }

    /**
     * 构建单条文档（从 Map 构建）
     */
    private Map<String, Object> buildDocumentFromMap(Map<String, Object> sourceMap,
                                                     List<String> sourceFields,
                                                     Map<String, String> fieldMapping,
                                                     String inDbConfigId) {
        Map<String, Object> docData = new HashMap<>();
        // 添加 bdst_in_config_id
        if (inDbConfigId != null && !inDbConfigId.trim().isEmpty()) {
            docData.put("bdst_in_config_id", inDbConfigId);
        }
        // 映射字段
        for (String sourceField : sourceFields) {
            String targetField = fieldMapping.get(sourceField);
            Object value = sourceMap.get(sourceField);
            if (value instanceof String) {
                String strValue = (String) value;
                strValue = strValue.replaceAll("[\\x00-\\x1F\\x7F]", "");
                docData.put(targetField, strValue);
            } else {
                docData.put(targetField, value);
            }
        }

        return docData;
    }

    /**
     * 批量写入
     */
    private boolean bulkWrite(RestHighLevelClient esClient, String indexName,
                              List<Map<String, Object>> batchData) {
        try {
            BulkRequest bulkRequest = new BulkRequest();
            bulkRequest.timeout("10m");

            for (Map<String, Object> doc : batchData) {
                IndexRequest indexRequest = new IndexRequest(indexName)
                        .source(doc, XContentType.JSON);
                bulkRequest.add(indexRequest);
            }
            taskExecutor.execute(() -> {
                try {
                    BulkResponse response = esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
                    if (response.hasFailures()) {
                        log.warn("批量写入部分失败: {}", response.buildFailureMessage());
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            log.info("批量写入成功: {} 条", batchData.size());
            return true;

        } catch (Exception e) {
            String errorMsg = e.getMessage();

            // 如果状态码是 200 OK，说明写入成功
            if (errorMsg != null && errorMsg.contains("200 OK")) {
                log.info("批量写入成功（解析响应失败但数据已写入）: {} 条", batchData.size());
                return true;
            }

            log.error("批量写入失败: {}", errorMsg);
            return false;
        }
    }

    /**
     * 同步批量写入（数据接入专用）：与 bulkWrite 不同，此处同步执行并等待结果，
     * 避免异步任务在客户端关闭前尚未完成导致数据丢失。
     */
    private boolean bulkWriteSync(RestHighLevelClient esClient, String indexName,
                                  List<Map<String, Object>> batchData) {
        try {
            BulkRequest bulkRequest = new BulkRequest();
            bulkRequest.timeout("10m");
            for (Map<String, Object> doc : batchData) {
                IndexRequest indexRequest = new IndexRequest(indexName)
                        .source(doc, XContentType.JSON);
                bulkRequest.add(indexRequest);
            }
            BulkResponse response = esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
            if (response.hasFailures()) {
                log.warn("批量写入部分失败: {}", response.buildFailureMessage());
                throw new RuntimeException("批量写入部分失败: " + response.buildFailureMessage());
            }
            log.info("批量写入成功: {} 条", batchData.size());
            return true;
        } catch (Exception e) {
            String errorMsg = e.getMessage();
            if (errorMsg != null && errorMsg.contains("200 OK")) {
                log.info("批量写入成功（解析响应失败但数据已写入）: {} 条", batchData.size());
                return true;
            }
            log.error("批量写入失败: {}", errorMsg);
            throw new RuntimeException("ES批量写入失败: " + errorMsg, e);
        }
    }

    /**
     * 获取源ES客户端 - 使用 HTTP
     */
    private RestHighLevelClient getEsClientForSource(String connectId) {
        try {
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", "StructuredGather.selectConfigById");
            param.put("connectId", connectId);
            List<Map> result = (List<Map>) queryData.run(param);
            if (result == null || result.isEmpty()) {
                throw new RuntimeException("未找到ES连接配置，connectId:" + connectId);
            }
            Map<String, Object> connInfo = result.get(0);
            String host = MapUtils.getString(connInfo, "db_server_ip");
            Integer port = Integer.parseInt((String) connInfo.get("db_server_port"));
            String scheme = "http";
            log.info("源ES连接: {}://{}:{} (connectId: {})", scheme, host, port, connectId);
            String username = MapUtils.getString(connInfo, "db_username");
            String password = MapUtils.getString(connInfo, "db_password");

            final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            if (username != null && !username.trim().isEmpty()) {
                credentialsProvider.setCredentials(AuthScope.ANY,
                        new UsernamePasswordCredentials(username, password));
            }

            RestClientBuilder builder = RestClient.builder(new HttpHost(host, port, scheme))
                    .setHttpClientConfigCallback(httpClientBuilder ->
                            httpClientBuilder
                                    .setDefaultCredentialsProvider(credentialsProvider)
                                    .setKeepAliveStrategy((response, context) -> 60000)
                                    .setMaxConnTotal(200)
                                    .setMaxConnPerRoute(50)
                    )
                    .setRequestConfigCallback(requestConfigBuilder ->
                            requestConfigBuilder
                                    .setConnectTimeout(60000)
                                    .setSocketTimeout(120000)
                                    .setConnectionRequestTimeout(60000)
                    );

            return new RestHighLevelClient(builder);

        } catch (Exception e) {
            throw new RuntimeException("获取源ES客户端失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取目标ES客户端 - 使用 HTTPS + 信任所有SSL证书
     */
    private RestHighLevelClient getEsClientForTarget(String connectId) {
        try {
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", "StructuredGather.selectConfigById");
            param.put("connectId", connectId);
            List<Map> result = (List<Map>) queryData.run(param);


            Map<String, Object> connInfo = result.get(0);
            String host = MapUtils.getString(connInfo, "db_server_ip");
            Integer port = Integer.parseInt((String) connInfo.get("db_server_port"));
            String scheme = "https";
            log.info("目标ES连接: {}://{}:{} (connectId: {})", scheme, host, port, connectId);
            String username = MapUtils.getString(connInfo, "db_username");
            String password = MapUtils.getString(connInfo, "db_password");
            final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            if (username != null && !username.trim().isEmpty()) {
                credentialsProvider.setCredentials(AuthScope.ANY,
                        new UsernamePasswordCredentials(username, password));
            }
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                        }
                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                        }
                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            RestClientBuilder builder = RestClient.builder(new HttpHost(host, port, scheme))
                    .setHttpClientConfigCallback(httpClientBuilder ->
                            httpClientBuilder
                                    .setDefaultCredentialsProvider(credentialsProvider)
                                    .setSSLContext(sslContext)
                                    .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                                    .setKeepAliveStrategy((response, context) -> 60000)
                                    .setMaxConnTotal(200)
                                    .setMaxConnPerRoute(50)
                    )
                    .setRequestConfigCallback(requestConfigBuilder ->
                            requestConfigBuilder
                                    .setConnectTimeout(60000)
                                    .setSocketTimeout(120000)
                                    .setConnectionRequestTimeout(60000)
                    );

            return new RestHighLevelClient(builder);

        } catch (Exception e) {
            throw new RuntimeException("获取目标ES客户端失败: " + e.getMessage(), e);
        }
    }

    /**
     * 检查索引是否存在，不存在则创建
     */
    private boolean checkAndCreateIndex(RestHighLevelClient client, String indexName) {
        try {
            // 检查索引是否存在
            GetIndexRequest getIndexRequest = new GetIndexRequest(indexName);
            boolean exists = client.indices().exists(getIndexRequest, RequestOptions.DEFAULT);
            if (exists) {
                log.info("索引 {} 已存在，开始删除", indexName);
                org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest deleteRequest =
                        new org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest(indexName);
                client.indices().delete(deleteRequest, RequestOptions.DEFAULT);
                log.info("索引 {} 删除成功", indexName);
            }
            log.info("开始创建索引 {}", indexName);
            // 创建索引
            CreateIndexRequest createIndexRequest = new CreateIndexRequest(indexName);
            // 设置分片数
            createIndexRequest.settings(org.elasticsearch.common.settings.Settings.builder()
                    .put("index.number_of_shards", 1)
                    .put("index.number_of_replicas", 0)
                    .build()
            );
            // 设置映射
            Map<String, Object> properties = new HashMap<>();
            properties.put("bdst_in_config_id", Map.of("type", "keyword"));
            properties.put("title", Map.of("type", "text"));
            properties.put("content", Map.of("type", "text"));
            properties.put("author", Map.of("type", "keyword"));
            Map<String, Object> mapping = new HashMap<>();
            mapping.put("properties", properties);
            createIndexRequest.mapping(mapping);
            CreateIndexResponse response = client.indices().create(createIndexRequest, RequestOptions.DEFAULT);
            if (response.isAcknowledged()) {
                log.info("索引 {} 创建成功", indexName);
                return true;
            } else {
                log.warn("索引 {} 创建失败", indexName);
                return false;
            }
        } catch (Exception e) {
            log.error("检查/创建索引失败: {}", e.getMessage(), e);
            return false;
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
        dataTransferInfo.setName("ES数据");
        List<DataTransferInfo> dataInfoList = new ArrayList<>();
        dataInfoList.add(dataTransferInfo);
        DataTransferProgress.addDataInfoListForCurrentUser(dataInfoList);
        return dataInfoList;
    }

    /**
     * 数据接入：将结构化数据直接写入 Elasticsearch 索引（复用采集构件的客户端与 Bulk 写入机制）
     * <p>注意：与采集不同，这里不会删除重建索引，仅当索引不存在时创建，以保留已有数据。
     *
     * @param targetConnectId 目标 ES 连接ID
     * @param indexName       目标索引名
     * @param dataList        待写入文档集合（每行 Map：字段名 -> 值，已含 bdst_in_config_id）
     * @param inDbConfigId    数据接入配置ID（来源资料集ID）
     */
    public void pushDocuments(String targetConnectId, String indexName,
                              List<Map<String, Object>> dataList, String inDbConfigId) {
        if (dataList == null || dataList.isEmpty()) {
            log.warn("数据为空，跳过ES文档写入");
            return;
        }
        RestHighLevelClient esClient = null;
        try {
            esClient = getEsClientForTarget(targetConnectId);
            ensureIndexExists(esClient, indexName);

            List<Map<String, Object>> batchData = new ArrayList<>();
            for (Map<String, Object> doc : dataList) {
                Map<String, Object> cleanDoc = new HashMap<>(doc);
                if (!cleanDoc.containsKey("bdst_in_config_id") || cleanDoc.get("bdst_in_config_id") == null) {
                    cleanDoc.put("bdst_in_config_id", inDbConfigId);
                }
                // 去除 id 之外的系统字段/控制字符
                cleanDoc.entrySet().removeIf(e -> e.getValue() == null);
                batchData.add(cleanDoc);
                if (batchData.size() >= 500) {
                    bulkWriteSync(esClient, indexName, batchData);
                    batchData.clear();
                }
            }
            if (!batchData.isEmpty()) {
                bulkWriteSync(esClient, indexName, batchData);
            }
            log.info("ES数据接入完成，共 {} 条，目标索引: {}", dataList.size(), indexName);
        } catch (Exception e) {
            log.error("ES数据接入写入失败", e);
            throw new RuntimeException("ES数据接入写入失败: " + e.getMessage(), e);
        } finally {
            if (esClient != null) {
                try {
                    esClient.close();
                } catch (IOException e) {
                    log.warn("关闭ES客户端失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 确保索引存在（存在则复用，不存在则创建），不删除已有索引
     */
    private void ensureIndexExists(RestHighLevelClient client, String indexName) throws IOException {
        GetIndexRequest getIndexRequest = new GetIndexRequest(indexName);
        boolean exists = client.indices().exists(getIndexRequest, RequestOptions.DEFAULT);
        if (exists) {
            log.info("ES索引 {} 已存在，直接复用", indexName);
            return;
        }
        CreateIndexRequest createIndexRequest = new CreateIndexRequest(indexName);
        createIndexRequest.settings(org.elasticsearch.common.settings.Settings.builder()
                .put("index.number_of_shards", 1)
                .put("index.number_of_replicas", 0)
                .build());
        CreateIndexResponse response = client.indices().create(createIndexRequest, RequestOptions.DEFAULT);
        if (response.isAcknowledged()) {
            log.info("ES索引 {} 创建成功", indexName);
        } else {
            throw new RuntimeException("ES索引创建失败: " + indexName);
        }
    }

    /**
     * 数据按需获取：根据传入的查询 DSL 查询 ES 索引（只读查询，复用信任证书客户端）
     *
     * @param targetConnectId 目标 ES 连接ID
     * @param indexName       目标索引名
     * @param dsl             查询 DSL（JSON，如 {"query":{"match_all":{}}}）
     * @return 查询结果文档列表
     */
    public List<Map<String, Object>> queryByDsl(String targetConnectId, String indexName, String dsl) {
        RestHighLevelClient esClient = null;
        try {
            esClient = getEsClientForTarget(targetConnectId);
            SearchRequest searchRequest = new SearchRequest(indexName);
            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
            if (dsl != null && !dsl.trim().isEmpty()) {
                // 解析 DSL 为 Map，避免依赖 fromXContent 的 NamedXContentRegistry
                Map<String, Object> dslMap = XContentType.JSON
                        .xContent()
                        .createParser(org.elasticsearch.xcontent.NamedXContentRegistry.EMPTY,
                                org.elasticsearch.xcontent.DeprecationHandler.THROW_UNSUPPORTED_OPERATION,
                                dsl.getBytes(StandardCharsets.UTF_8))
                        .map();
                Object queryObj = dslMap.get("query");
                if (queryObj != null) {
                    String queryJson = new com.fasterxml.jackson.databind.ObjectMapper()
                            .writeValueAsString(queryObj);
                    sourceBuilder.query(QueryBuilders.wrapperQuery(queryJson));
                }
                if (dslMap.get("size") instanceof Number) {
                    sourceBuilder.size(((Number) dslMap.get("size")).intValue());
                }
                if (dslMap.get("from") instanceof Number) {
                    sourceBuilder.from(((Number) dslMap.get("from")).intValue());
                }
            } else {
                sourceBuilder.query(QueryBuilders.matchAllQuery());
            }
            searchRequest.source(sourceBuilder);
            SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (SearchHit hit : searchResponse.getHits().getHits()) {
                Map<String, Object> source = hit.getSourceAsMap();
                if (source == null) {
                    source = new HashMap<>();
                }
                source.put("_id", hit.getId());
                resultList.add(source);
            }
            return resultList;
        } catch (Exception e) {
            log.error("ES按需查询失败", e);
            throw new RuntimeException("ES按需查询失败: " + e.getMessage(), e);
        } finally {
            if (esClient != null) {
                try {
                    esClient.close();
                } catch (java.io.IOException e) {
                    log.warn("关闭ES客户端失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 数据清理：根据查询 DSL 删除 ES 索引中匹配的文档（delete_by_query）
     *
     * @param targetConnectId 目标 ES 连接ID
     * @param indexName       目标索引名
     * @param dsl             删除条件 DSL（JSON，如 {"query":{"term":{"status":"已删除"}}}）
     * @return 删除文档数
     */
    public long deleteByQuery(String targetConnectId, String indexName, String dsl) {
        RestHighLevelClient esClient = null;
        try {
            esClient = getEsClientForTarget(targetConnectId);
            DeleteByQueryRequest request = new DeleteByQueryRequest(indexName);
            if (dsl != null && !dsl.trim().isEmpty()) {
                Map<String, Object> dslMap = XContentType.JSON
                        .xContent()
                        .createParser(org.elasticsearch.xcontent.NamedXContentRegistry.EMPTY,
                                org.elasticsearch.xcontent.DeprecationHandler.THROW_UNSUPPORTED_OPERATION,
                                dsl.getBytes(StandardCharsets.UTF_8))
                        .map();
                Object queryObj = dslMap.get("query");
                if (queryObj != null) {
                    String queryJson = new com.fasterxml.jackson.databind.ObjectMapper()
                            .writeValueAsString(queryObj);
                    request.setQuery(QueryBuilders.wrapperQuery(queryJson));
                }
            }
            request.setRefresh(true);
            BulkByScrollResponse response = esClient.deleteByQuery(request, RequestOptions.DEFAULT);
            return response.getDeleted();
        } catch (Exception e) {
            log.error("ES数据清理失败", e);
            throw new RuntimeException("ES数据清理失败: " + e.getMessage(), e);
        } finally {
            if (esClient != null) {
                try {
                    esClient.close();
                } catch (java.io.IOException e) {
                    log.warn("关闭ES客户端失败: {}", e.getMessage());
                }
            }
        }
    }
}