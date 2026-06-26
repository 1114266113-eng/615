package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.alibaba.fastjson.JSON;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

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
        String connectId = MapUtils.getString(param, "connectId");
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
            Map config = new HashMap();
            config.put("username", MapUtils.getString(connectInfo, "db_username"));
            config.put("password", MapUtils.getString(connectInfo, "db_password"));
            ServiceContexts.getDataSourceAdapter("elasticsearch").addDataSource(connectId, config);

            // 构建 DSL
            String dsl = buildDsl(param, from, pageSize);
            System.out.println("ES DSL: " + dsl);

            param.put("dataId", "selectEsData.esSelectByDsl");
            param.put("persistenceUnit", connectId);
            param.put("dsl", dsl);
            List<Map> esResult = (List<Map>) queryData.run(param);

            ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH.getCode()).deleteDataSource(connectId);

            return buildResult(esResult, pageNum, pageSize);

        } catch (Exception e) {
            ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH.getCode()).deleteDataSource(connectId);
            throw new RuntimeException(e);
        }
    }

    /**
     * 构建 ES DSL，支持模糊查询
     */
    private String buildDsl(Map param, int from, int size) {
        Map<String, Object> dsl = new LinkedHashMap<>();

        Map<String, Object> query = new LinkedHashMap<>();
        Map<String, Object> bool = new LinkedHashMap<>();
        List<Map<String, Object>> mustList = new ArrayList<>();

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
            Map<String, Object> match = new LinkedHashMap<>();
            match.put("book_name", Map.of("query", bookName, "operator", "and"));
            mustList.add(Map.of("match", match));
        }

        // 2. chapter 模糊查询
        if (StringUtils.isNotBlank(chapter)) {
            Map<String, Object> match = new LinkedHashMap<>();
            match.put("chapter", Map.of("query", chapter, "operator", "and"));
            mustList.add(Map.of("match", match));
        }

        // 3. text 模糊查询（书籍简介/全文）
        if (StringUtils.isNotBlank(text)) {
            Map<String, Object> match = new LinkedHashMap<>();
            match.put("text", Map.of("query", text, "operator", "and"));
            mustList.add(Map.of("match", match));
        }

        // 4. keywords 模糊查询（数组字段，用 match 可匹配数组元素）
        if (StringUtils.isNotBlank(keywords)) {
            Map<String, Object> match = new LinkedHashMap<>();
            match.put("keywords", Map.of("query", keywords, "operator", "and"));
            mustList.add(Map.of("match", match));
        }

        // 5. page 精确查询（数字类型，不支持模糊）
        if (StringUtils.isNotBlank(page) && !"0".equals(page)) {
            try {
                int pageNumVal = Integer.parseInt(page);
                mustList.add(Map.of("term", Map.of("page", pageNumVal)));
            } catch (NumberFormatException e) {
                // 如果 page 传的是字符串，用通配符模糊匹配（需将 page 设为 text 类型）
                // mustList.add(Map.of("wildcard", Map.of("page", "*" + page + "*")));
            }
        }

        // 6. created_at 范围查询
        if (StringUtils.isNotBlank(createdAtStart) && StringUtils.isNotBlank(createdAtEnd)) {
            Map<String, Object> range = new LinkedHashMap<>();
            range.put("gte", createdAtStart);
            range.put("lte", createdAtEnd);
            mustList.add(Map.of("range", Map.of("created_at", range)));
        } else if (StringUtils.isNotBlank(createdAtStart)) {
            mustList.add(Map.of("range", Map.of("created_at", Map.of("gte", createdAtStart))));
        } else if (StringUtils.isNotBlank(createdAtEnd)) {
            mustList.add(Map.of("range", Map.of("created_at", Map.of("lte", createdAtEnd))));
        }

        // 如果没有条件，返回全部
        if (mustList.isEmpty()) {
            mustList.add(Map.of("match_all", Map.of()));
        }

        bool.put("must", mustList);
        query.put("bool", bool);
        dsl.put("query", query);

        // from / size
        dsl.put("from", from);
        dsl.put("size", size);

        // sort
        String sortField = MapUtils.getString(param, "sort_field");
        String sortOrder = MapUtils.getString(param, "sort_order", "desc");
        Map<String, Object> sortMap = new LinkedHashMap<>();
        if (StringUtils.isNotBlank(sortField)) {
            sortMap.put(sortField, Map.of("order", sortOrder));
        } else {
            sortMap.put("_score", Map.of("order", "desc"));
        }
        dsl.put("sort", List.of(sortMap));

        return JSON.toJSONString(dsl);
    }

    private Map<String, Object> buildResult(List<Map> esResult, int pageNum, int pageSize) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (CollectionUtils.isEmpty(esResult)) {
            result.put("columns", new ArrayList<>());
            result.put("data", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            result.put("totalCount", 0);
            result.put("totalPages", 0);
            result.put("success", true);
            return result;
        }

        // 提取字段名（包含中文映射）
        Set<String> fieldSet = new LinkedHashSet<>();
        for (Map<String, Object> hit : esResult) {
            if (hit != null) {
                fieldSet.addAll(hit.keySet());
            }
        }

        // 字段中文名映射
        Map<String, String> fieldCommentMap = new LinkedHashMap<>();
        fieldCommentMap.put("book_name", "书籍名称");
        fieldCommentMap.put("chapter", "章节");
        fieldCommentMap.put("text", "书籍简介");
        fieldCommentMap.put("keywords", "关键词");
        fieldCommentMap.put("page", "页码");
        fieldCommentMap.put("created_at", "创建时间");
        fieldCommentMap.put("section", "小节");
        fieldCommentMap.put("title", "标题");
        fieldCommentMap.put("interpretation", "解读");
        fieldCommentMap.put("related_syndromes", "相关证候");
        fieldCommentMap.put("related_prescriptions", "相关方剂");
        fieldCommentMap.put("source", "来源");
        fieldCommentMap.put("chunk_index", "分块索引");

        List<Map<String, String>> columns = new ArrayList<>();
        for (String fieldName : fieldSet) {
            Map<String, String> col = new LinkedHashMap<>();
            col.put("fieldName", fieldName);
            col.put("comment", fieldCommentMap.getOrDefault(fieldName, ""));
            columns.add(col);
        }

        long totalCount = esResult.size();
        result.put("columns", columns);
        result.put("data", esResult);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("totalCount", totalCount);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);
        return result;
    }
}