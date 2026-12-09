package com.sunsheen.hearken.hkbdst.dedup.component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.dedup.service.AnomalyFlowExecuteService;
import com.sunsheen.hearken.hkbdst.dedup.service.AnomalyFlowService;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 异常检测规则与检测效果追踪接口。
 *
 * <p>POST /data/AnomalyFlowSave.json          保存规则
 * <p>POST /data/AnomalyFlowQuery.json         规则列表
 * <p>POST /data/AnomalyFlowGet.json           规则详情
 * <p>POST /data/AnomalyFlowDelete.json        删除规则
 * <p>POST /data/AnomalyExecute.json           执行规则（异步）
 * <p>POST /data/AnomalyTraceQuery.json        追踪概览
 * <p>POST /data/AnomalyTraceDataQuery.json    异常结果/原始数据分页
 * <p>GET  /data/AnomalyTraceExport.json       导出 CSV
 */
@RestController
@RequestMapping("/data")
public class AnomalyController {

    private static final Logger log = LoggerFactory.getLogger(AnomalyController.class);

    @Autowired
    private AnomalyFlowService anomalyFlowService;

    @Autowired
    private AnomalyFlowExecuteService anomalyFlowExecuteService;

    @Autowired
    private DedupTraceService dedupTraceService;

    @PostMapping("/AnomalyFlowSave")
    public Map<String, Object> save(@RequestBody Map<String, Object> body) {
        try {
            anomalyFlowService.save(body);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("flow_id", body.get("flow_id"));
            return ok(data, "保存成功");
        } catch (Exception e) {
            log.error("保存异常检测规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyFlowQuery")
    public Map<String, Object> query() {
        try {
            return ok(anomalyFlowService.list(), "成功");
        } catch (Exception e) {
            log.error("查询异常检测规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyFlowGet")
    public Map<String, Object> get(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            Map<String, Object> flow = anomalyFlowService.get(flowId);
            if (flow == null) {
                throw new RuntimeException("规则不存在：" + flowId);
            }
            return ok(flow, "成功");
        } catch (Exception e) {
            log.error("查询异常检测规则详情失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyFlowDelete")
    public Map<String, Object> delete(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            anomalyFlowService.delete(flowId);
            return ok(null, "删除成功");
        } catch (Exception e) {
            log.error("删除异常检测规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyExecute")
    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            return ok(anomalyFlowExecuteService.execute(flowId), "已开始执行");
        } catch (Exception e) {
            log.error("执行异常检测规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyTraceQuery")
    public Map<String, Object> traceQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            String runId = body == null ? "" : str(body.get("run_id"));
            Map<String, Object> data = dedupTraceService.getAnomalyOverview(flowId, runId);
            Object run = data.get("run");
            String effectiveFlowId = flowId;
            if (effectiveFlowId.isEmpty() && run instanceof Map<?, ?> runMap) {
                effectiveFlowId = str(runMap.get("flow_id"));
            }
            data.put("flow", effectiveFlowId.isEmpty() ? null : anomalyFlowService.get(effectiveFlowId));
            return ok(data, "成功");
        } catch (Exception e) {
            log.error("查询异常检测追踪失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/AnomalyTraceDataQuery")
    public Map<String, Object> traceDataQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            String type = body == null ? "result" : str(body.get("type"));
            int page = body == null ? 1 : intValue(body.get("page"), 1);
            int size = body == null ? 20 : intValue(body.get("size"), 20);
            return ok(dedupTraceService.anomalyDataPage(runId, type, page, size), "成功");
        } catch (Exception e) {
            log.error("查询异常检测数据失败", e);
            return fail(e.getMessage());
        }
    }

    @GetMapping("/AnomalyTraceExport")
    public void export(@RequestParam("run_id") String runId,
                       @RequestParam(value = "type", required = false, defaultValue = "result") String type,
                       HttpServletResponse response) throws IOException {
        String label = "source".equalsIgnoreCase(type) ? "原始数据" : "异常数据";
        String fileName = "异常检测效果追踪_" + label + "_" + runId + ".csv";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        try {
            dedupTraceService.exportSnapshotCsv(runId, type, response.getWriter());
        } catch (Exception e) {
            log.error("导出异常检测追踪数据失败 runId={}, type={}", runId, type, e);
            if (!response.isCommitted()) {
                response.reset();
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("导出失败：" + (e.getMessage() == null ? "未知错误" : e.getMessage()));
            }
        }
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

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private int intValue(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? defaultValue : Integer.parseInt(value.toString().trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
