package com.sunsheen.hearken.hkbdst.analysis.component;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.analysis.service.RdReportFlowService;

/**
 * 研发过程运行趋势分析报告：数据编排执行与结果查询接口。
 */
@RestController
@RequestMapping("/data")
public class RdReportFlowController {

    @Autowired
    private RdReportFlowService service;

    /** 启动 4 条数据编排 */
    @PostMapping({"/RdReportFlowExecute", "/RdReportFlowExecute.json"})
    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(service.execute(body == null ? new LinkedHashMap<>() : body));
        } catch (Exception e) {
            return fail(e.getMessage());
        }
    }

    /** 查询 4 张报告表数据 */
    @PostMapping({"/RdReportData", "/RdReportData.json"})
    public Map<String, Object> data(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(service.queryData());
        } catch (Exception e) {
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "ok");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        result.put("message", message == null || message.isEmpty() ? "执行失败" : message);
        result.put("data", null);
        return result;
    }
}
