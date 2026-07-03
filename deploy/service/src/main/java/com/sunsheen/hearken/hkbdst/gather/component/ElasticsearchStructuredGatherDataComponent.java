package com.sunsheen.hearken.hkbdst.gather.component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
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
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.CreateIndexResponse;
import org.elasticsearch.client.indices.GetIndexRequest;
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
     * 迁移数据到Elasticsearch
     */
    private Map<String, Object> moveDataToEs(Map tableConfig, List<Map<String, Object>> fieldList) {
        // 1. 获取配置参数
        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        String sourceIndexName = (String) tableConfig.get("source_table_name");
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetIndexName = (String) tableConfig.get("target_table_name");

        int batchSize = 200;

        log.info("源索引: {}, 目标索引: {}, 批量大小: {}", sourceIndexName, targetIndexName, batchSize);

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

        // 3. 从Elasticsearch查询数据
        long totalCount = 0;
        long successCount = 0;
        long failCount = 0;
        List<String> errorMessages = new ArrayList<>();

        try {
            String dsl = buildEsQueryDsl(null, sourceFields);
            log.info("ES查询DSL: {}", dsl);

            List<Map<String, Object>> esDataList = executeEsQuery(sourceConnectId, sourceIndexName, dsl);
            log.info("从ES查询到 {} 条数据", esDataList != null ? esDataList.size() : 0);

            if (esDataList == null || esDataList.isEmpty()) {
                log.warn("ES查询结果为空");
                Map<String, Object> result = new HashMap<>();
                result.put("totalCount", 0);
                result.put("successCount", 0);
                result.put("failCount", 0);
                result.put("errorMessages", errorMessages);
                result.put("targetIndex", targetIndexName);
                result.put("sourceIndex", sourceIndexName);
                return result;
            }

            // 4. 获取目标ES客户端
            RestHighLevelClient esClient = getEsClient(targetConnectId);

            boolean indexReady = checkAndCreateIndex(esClient, targetIndexName);
            if (!indexReady) {
                log.warn("索引准备失败，尝试写入可能会超时");
            }

            // 5. 批量写入目标ES
            int batchCount = 0;
            List<Map<String, Object>> batchData = new ArrayList<>();

            for (Map<String, Object> sourceDoc : esDataList) {
                try {
                    Map<String, Object> docData = new HashMap<>();

                    Object source = sourceDoc.get("_source");
                    Map<String, Object> sourceMap;
                    if (source instanceof Map) {
                        sourceMap = (Map<String, Object>) source;
                    } else {
                        sourceMap = sourceDoc;
                    }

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

                    batchData.add(docData);
                    batchCount++;
                    totalCount++;

                    // 达到批次大小时批量写入
                    if (batchCount >= batchSize) {
                        boolean success = bulkWrite(esClient, targetIndexName, batchData);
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
                        Thread.sleep(100);
                    }

                } catch (Exception e) {
                    failCount++;
                    errorMessages.add("文档转换失败: " + e.getMessage());
                }
            }

            // 提交剩余数据
            if (batchCount > 0) {
                boolean success = bulkWrite(esClient, targetIndexName, batchData);
                if (success) {
                    successCount += batchCount;
                    log.info("剩余数据批量写入成功: {} 条", batchCount);
                } else {
                    failCount += batchCount;
                    errorMessages.add("剩余数据批量写入失败，批次大小: " + batchCount);
                    log.warn("剩余数据批量写入失败: {} 条", batchCount);
                }
            }

            log.info("数据迁移完成: 总数={}, 成功={}, 失败={}", totalCount, successCount, failCount);

        } catch (Exception ex) {
            throw new RuntimeException("Elasticsearch数据迁移失败: " + ex.getMessage(), ex);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalCount", totalCount);
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("errorMessages", errorMessages);
        result.put("targetIndex", targetIndexName);
        result.put("sourceIndex", sourceIndexName);

        return result;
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

            BulkResponse response = esClient.bulk(bulkRequest, RequestOptions.DEFAULT);

            if (response.hasFailures()) {
                log.warn("批量写入部分失败: {}", response.buildFailureMessage());
                return false;
            }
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
     * 构建ES查询DSL
     */
    private String buildEsQueryDsl(String customDsl, List<String> sourceFields) {
        if (customDsl != null && !customDsl.trim().isEmpty()) {
            return customDsl;
        }

        StringBuilder dsl = new StringBuilder();
        dsl.append("{\n");
        dsl.append("  \"query\": {\n");
        dsl.append("    \"match_all\": {}\n");
        dsl.append("  },\n");

        if (sourceFields != null && !sourceFields.isEmpty()) {
            dsl.append("  \"_source\": [\n");
            for (int i = 0; i < sourceFields.size(); i++) {
                dsl.append("    \"").append(sourceFields.get(i)).append("\"");
                if (i < sourceFields.size() - 1) {
                    dsl.append(",");
                }
                dsl.append("\n");
            }
            dsl.append("  ],\n");
        }

        dsl.append("  \"size\": 10000\n");
        dsl.append("}");

        return dsl.toString();
    }

    /**
     * 查询
     */
    private List<Map<String, Object>> executeEsQuery(String connectId, String indexName, String dsl) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "StructuredGather.selectConfigById");
        param.put("connectId", connectId);
        List<Map> configResult = (List<Map>) queryData.run(param);

        if (CollectionUtils.isEmpty(configResult)) {
            throw new RuntimeException("未找到ES连接配置，connectId:" + connectId);
        }

        Map<String, Object> connectInfo = configResult.get(0);
        Map<String, Object> esmap = new HashMap<>();
        esmap.put("username", MapUtils.getString(connectInfo, "db_username"));
        esmap.put("password", MapUtils.getString(connectInfo, "db_password"));
        ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connectId, esmap);

        String host = MapUtils.getString(connectInfo, "db_server_ip");
        String port = MapUtils.getString(connectInfo, "db_server_port");
        String scheme = "http";
        String esUrl = scheme + "://" + host + ":" + port + "/" + indexName + "/_search?pretty";

        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "selectEsData.esSelectByDsl");
        queryParam.put("persistenceUnit", connectId);
        queryParam.put("url", esUrl);
        queryParam.put("dsl", dsl);
        queryParam.put("username", MapUtils.getString(connectInfo, "db_username"));
        queryParam.put("password", MapUtils.getString(connectInfo, "db_password"));

        Object rs = queryData.run(queryParam);
        return (List<Map<String, Object>>) rs;
    }

    /**
     * 获取ES客户端 - HTTPS + 信任所有SSL证书
     */
    private RestHighLevelClient getEsClient(String connectId) {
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

            // ========== 修改：强制使用 HTTPS ==========
            String scheme = "https";

            String username = MapUtils.getString(connInfo, "db_username");
            String password = MapUtils.getString(connInfo, "db_password");

            // 创建 CredentialsProvider
            final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            if (username != null && !username.trim().isEmpty()) {
                credentialsProvider.setCredentials(AuthScope.ANY,
                        new UsernamePasswordCredentials(username, password));
            }

            // ========== 关键：信任所有SSL证书 ==========
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                            // 信任所有客户端证书
                        }
                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                            // 信任所有服务端证书
                        }
                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            // 构建 RestClient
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
            throw new RuntimeException("获取ES客户端失败: " + e.getMessage(), e);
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
                log.info("索引 {} 已存在", indexName);
                return true;
            }

            log.info("索引 {} 不存在，开始创建", indexName);

            // 创建索引
            CreateIndexRequest createIndexRequest = new CreateIndexRequest(indexName);

            // 设置分片数
            createIndexRequest.settings(org.elasticsearch.common.settings.Settings.builder()
                    .put("index.number_of_shards", 1)
                    .put("index.number_of_replicas", 0)
                    .build()
            );

            // 设置映射 - 使用 Map 方式
            Map<String, Object> properties = new HashMap<>();
            properties.put("title", Map.of("type", "text"));
            properties.put("content", Map.of("type", "text"));
            properties.put("author", Map.of("type", "keyword"));
            // 如果有其他字段，继续添加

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
}