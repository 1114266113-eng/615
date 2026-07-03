package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.*;

@Service("GetEsDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GetEsDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "GetEsDataComponent", memo = "获取es的数据", type = "data")
    @Params({@ParamItem(type = "java.util.Map", name = "param", comment = "参数")})
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "返回分页数据")})
    public Object run(Map param) {
        Map result = new HashMap();
        String connectId = MapUtils.getString(param, "connectId");
        RestHighLevelClient client = null;
        try {
            if (StringUtils.isBlank(connectId)) {
                throw new RuntimeException("连接id不能为空");
            }
            // 分页参数
            int pageNum = MapUtils.getInteger(param, "pageNum", 1);
            int pageSize = MapUtils.getInteger(param, "pageSize", 10);
            int from = (pageNum - 1) * pageSize;

            // 获取连接配置
            param.put("dataId", "StructuredGather.selectConfigById");
            List<Map> run = (List<Map>) queryData.run(param);
            if (CollectionUtils.isEmpty(run)) {
                throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
            }
            Map<String, Object> connectInfo = run.get(0);

            // 获取索引名称
            param.put("dataId", "Rescatalog.selectRescataLogNew");
            List<Map> pretty = (List<Map>) queryData.run(param);
            if (CollectionUtils.isEmpty(pretty)) {
                throw new RuntimeException("未找到索引配置");
            }
            String indexName = MapUtils.getString(pretty.get(0), "table_code");
            if (StringUtils.isBlank(indexName)) {
                throw new RuntimeException("索引名称不能为空");
            }

            // ========== 核心修改：使用 getEsClient 直接查询 ==========
            client = getEsClient(connectId);

            // 构建查询请求
            SearchRequest searchRequest = new SearchRequest(indexName);
            SearchSourceBuilder sourceBuilder = buildSearchSource(param, from, pageSize);
            searchRequest.source(sourceBuilder);

            // 执行查询
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

            // 解析结果
            List<Map<String, Object>> dataList = new ArrayList<>();
            for (SearchHit hit : searchResponse.getHits().getHits()) {
                Map<String, Object> sourceMap = hit.getSourceAsMap();
                // 可以添加 _id 和 _score 到结果中
                sourceMap.put("_id", hit.getId());
                sourceMap.put("_score", hit.getScore());
                dataList.add(sourceMap);
            }

            long totalHits = searchResponse.getHits().getTotalHits().value;

            result.put("result", buildResult(dataList, pageNum, pageSize, totalHits));
            result.put("type", "elasticsearch");
            return result;

        } catch (Exception e) {
            throw new RuntimeException("查询ES失败: " + e.getMessage(), e);
        } finally {
            // 关闭客户端释放资源
            if (client != null) {
                try {
                    client.close();
                } catch (Exception e) {
                    // 忽略关闭异常
                }
            }
        }
    }

    /**
     * 使用 SearchSourceBuilder 构建查询条件（替代 DSL 字符串方式）
     */
    private SearchSourceBuilder buildSearchSource(Map param, int from, int size) {
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();

        // 分页
        sourceBuilder.from(from);
        sourceBuilder.size(size);

        // 构建 BoolQuery
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        // 获取查询参数
        String bookName = MapUtils.getString(param, "book_name");
        String chapter = MapUtils.getString(param, "chapter");
        String text = MapUtils.getString(param, "text");
        String keywords = MapUtils.getString(param, "keywords");
        String page = MapUtils.getString(param, "page");
        String createdAtStart = MapUtils.getString(param, "created_at_start");
        String createdAtEnd = MapUtils.getString(param, "created_at_end");

        // 1. book_name 模糊查询
        if (StringUtils.isNotBlank(bookName)) {
            boolQuery.must(QueryBuilders.matchQuery("book_name", bookName).operator(org.elasticsearch.index.query.Operator.AND));
        }

        // 2. chapter 模糊查询
        if (StringUtils.isNotBlank(chapter)) {
            boolQuery.must(QueryBuilders.matchQuery("chapter", chapter).operator(org.elasticsearch.index.query.Operator.AND));
        }

        // 3. text 模糊查询
        if (StringUtils.isNotBlank(text)) {
            boolQuery.must(QueryBuilders.matchQuery("text", text).operator(org.elasticsearch.index.query.Operator.AND));
        }

        // 4. keywords 模糊查询
        if (StringUtils.isNotBlank(keywords)) {
            boolQuery.must(QueryBuilders.matchQuery("keywords", keywords).operator(org.elasticsearch.index.query.Operator.AND));
        }

        // 5. page 精确查询
        if (StringUtils.isNotBlank(page) && !"0".equals(page)) {
            try {
                int pageNumVal = Integer.parseInt(page);
                boolQuery.must(QueryBuilders.termQuery("page", pageNumVal));
            } catch (NumberFormatException e) {
                // 如果转换失败，使用通配符查询
                boolQuery.must(QueryBuilders.wildcardQuery("page", "*" + page + "*"));
            }
        }

        // 6. created_at 范围查询
        if (StringUtils.isNotBlank(createdAtStart) && StringUtils.isNotBlank(createdAtEnd)) {
            boolQuery.must(QueryBuilders.rangeQuery("created_at")
                    .gte(createdAtStart)
                    .lte(createdAtEnd));
        } else if (StringUtils.isNotBlank(createdAtStart)) {
            boolQuery.must(QueryBuilders.rangeQuery("created_at").gte(createdAtStart));
        } else if (StringUtils.isNotBlank(createdAtEnd)) {
            boolQuery.must(QueryBuilders.rangeQuery("created_at").lte(createdAtEnd));
        }

        // 如果没有条件，查询全部
        if (!boolQuery.hasClauses()) {
            sourceBuilder.query(QueryBuilders.matchAllQuery());
        } else {
            sourceBuilder.query(boolQuery);
        }

        // 排序
        String sortField = MapUtils.getString(param, "sort_field");
        String sortOrder = MapUtils.getString(param, "sort_order", "desc");
        if (StringUtils.isNotBlank(sortField)) {
            sourceBuilder.sort(sortField, "desc".equalsIgnoreCase(sortOrder) ? SortOrder.DESC : SortOrder.ASC);
        } else {
            sourceBuilder.sort("_score", SortOrder.DESC);
        }

        return sourceBuilder;
    }

    private Map<String, Object> buildResult(List<Map<String, Object>> dataList, int pageNum, int pageSize, long totalCount) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (CollectionUtils.isEmpty(dataList)) {
            result.put("columns", new ArrayList<>());
            result.put("data", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            result.put("totalCount", 0);
            result.put("totalPages", 0);
            result.put("success", true);
            return result;
        }

        // 提取所有字段名（从所有数据中提取）
        Set<String> fieldSet = new LinkedHashSet<>();
        for (Map<String, Object> data : dataList) {
            if (data != null) {
                fieldSet.addAll(data.keySet());
            }
        }

        // 构建columns，comment直接使用字段名（不做映射）
        List<Map<String, String>> columns = new ArrayList<>();
        for (String fieldName : fieldSet) {
            Map<String, String> col = new LinkedHashMap<>();
            col.put("fieldName", fieldName);
            col.put("comment", fieldName);  // 直接使用字段名，不做映射
            columns.add(col);
        }

        result.put("columns", columns);
        result.put("data", dataList);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("totalCount", totalCount);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);
        return result;
    }
    /**
     * 获取 ES 客户端（已配置 SSL 忽略）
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
            String scheme = "https"; // 强制使用 HTTPS

            String username = MapUtils.getString(connInfo, "db_username");
            String password = MapUtils.getString(connInfo, "db_password");

            // 创建 CredentialsProvider
            final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            if (username != null && !username.trim().isEmpty()) {
                credentialsProvider.setCredentials(AuthScope.ANY,
                        new UsernamePasswordCredentials(username, password));
            }

            // 信任所有SSL证书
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
}