package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.dedup.service.ProcessSqlService;

/**
 * 数据加工 - SQL 查询加工接口。
 *
 * <p>POST /data/ProcessDataSourceQuery  数据源列表
 * <p>POST /data/ProcessTableQuery       数据源下的表清单
 * <p>POST /data/ProcessColumnQuery      表的字段清单
 * <p>POST /data/ProcessDataQuery        通用查询：按数据集 + 元数据字段查询数据
 * <p>POST /data/ProcessDataSave         通用保存：按数据集 + 元数据字段保存数据
 * <p>POST /data/ProcessSqlExecute       执行流程并把查询结果写入目标宽表
 */
@RestController
@RequestMapping("/data")
public class ProcessSqlController {

    private static final Logger log = LoggerFactory.getLogger(ProcessSqlController.class);

    @Autowired
    private ProcessSqlService processSqlService;

    @PostMapping("/ProcessDataSourceQuery")
    public Map<String, Object> dataSources(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.listDataSources());
        } catch (Exception e) {
            log.error("查询数据源失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessTableQuery")
    public Map<String, Object> tables(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.listTables(str(body, "datasource")));
        } catch (Exception e) {
            log.error("查询表清单失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessColumnQuery")
    public Map<String, Object> columns(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.listColumns(str(body, "datasource"), str(body, "table")));
        } catch (Exception e) {
            log.error("查询表字段失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessDatasetQuery")
    public Map<String, Object> datasets(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.listDatasets(str(body, "keyword")));
        } catch (Exception e) {
            log.error("查询数据集失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessDataQuery")
    public Map<String, Object> dataQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.queryByDataset(str(body, "dataset"), strList(body, "fields"),
                    intVal(body, "limit"), intVal(body, "offset")), "查询成功");
        } catch (Exception e) {
            log.error("通用数据查询失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessDataSave")
    public Map<String, Object> dataSave(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.saveByDataset(str(body, "dataset"), strList(body, "fields"),
                    rowList(body, "rows"), !"false".equalsIgnoreCase(str(body, "overwrite"))), "保存成功");
        } catch (Exception e) {
            log.error("通用数据保存失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/ProcessSqlExecute")
    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(processSqlService.execute(str(body, "flow_id")), "加工完成");
        } catch (Exception e) {
            log.error("执行数据加工流程失败", e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> ok(Object data) {
        return ok(data, "成功");
    }

    private Map<String, Object> ok(Object data, String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 1);
        result.put("status", 200);
        result.put("msg", msg);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 0);
        result.put("status", 500);
        result.put("msg", msg == null || msg.isEmpty() ? "操作失败" : msg);
        result.put("data", null);
        return result;
    }

    private String str(Map<String, Object> body, String key) {
        if (body == null) {
            return "";
        }
        Object value = body.get(key);
        return value == null ? "" : value.toString().trim();
    }

    private List<String> strList(Map<String, Object> body, String key) {
        List<String> result = new ArrayList<>();
        if (body == null) {
            return result;
        }
        Object value = body.get(key);
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item != null && !item.toString().trim().isEmpty()) {
                    result.add(item.toString().trim());
                }
            }
        } else if (value != null && !value.toString().trim().isEmpty()) {
            result.add(value.toString().trim());
        }
        return result;
    }

    private Integer intVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null) {
            return null;
        }
        try {
            return Integer.valueOf(body.get(key).toString().trim());
        } catch (Exception ignore) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rowList(Map<String, Object> body, String key) {
        if (body == null || !(body.get(key) instanceof List<?> list)) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                rows.add((Map<String, Object>) map);
            }
        }
        return rows;
    }
}
