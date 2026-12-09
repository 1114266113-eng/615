package com.sunsheen.hearken.hkbdst.analysis.component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.analysis.service.AnalysisWidgetService;
import com.sunsheen.hearken.hkbdst.appcenter.service.DataFlowService;

/**
 * 分析结果组件库数据接口。
 *
 * <p>POST /data/AnalysisWidgetData.json
 * <p>请求：{@code {"component_id":"cmp_rd_kpi","dataset_id":"ds_rd_proc_v1","threshold":75,"sort_by":"riskScore"}}
 * <p>响应：{@code {"code":200,"message":"ok","data":{...}}}，结构对齐前端 AnalysisWidgetRenderer。
 */
@RestController
@RequestMapping("/data")
public class AnalysisWidgetController {

    private static final Logger log = LoggerFactory.getLogger(AnalysisWidgetController.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private AnalysisWidgetService analysisWidgetService;

    @Autowired
    private DataFlowService dataFlowService;

    @PostMapping({"/AnalysisWidgetData", "/AnalysisWidgetData.json"})
    public Map<String, Object> query(@RequestBody(required = false) Map<String, Object> body) {
        long started = System.currentTimeMillis();
        Map<String, Object> request = body == null ? new LinkedHashMap<>() : body;
        String componentId = str(request.get("component_id"));
        try {
            String runId = str(request.get("run_id"));
            if (runId.isEmpty()) {
                runId = str(request.get("runId"));
            }
            Map<String, Object> data;
            if (!runId.isEmpty()) {
                data = dataFlowService.runResult(runId);
                if (data == null) {
                    throw new IllegalArgumentException("流程执行结果不存在：" + runId);
                }
            } else {
                data = analysisWidgetService.buildWidgetData(request);
            }
            data.put("meta", meta(componentId, request, started));
            return ok(data);
        } catch (Exception e) {
            log.error("分析组件数据计算失败 componentId={}", componentId, e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> meta(String componentId, Map<String, Object> request, long started) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("componentId", componentId);
        meta.put("apiPath", "/api/widgets/" + componentId);
        meta.put("request", request);
        meta.put("requestId", "REQ-" + System.currentTimeMillis());
        meta.put("serverTime", LocalDateTime.now().format(TIME_FMT));
        meta.put("latencyMs", System.currentTimeMillis() - started);
        return meta;
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "ok");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        result.put("message", msg == null || msg.isEmpty() ? "分析数据计算失败" : msg);
        result.put("data", null);
        return result;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
