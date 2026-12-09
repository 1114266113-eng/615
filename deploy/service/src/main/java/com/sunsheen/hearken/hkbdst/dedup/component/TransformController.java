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

import com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService;
import com.sunsheen.hearken.hkbdst.dedup.service.TransformFlowExecuteService;
import com.sunsheen.hearken.hkbdst.dedup.service.TransformFlowService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 格式转换规则与转换效果追踪接口。
 *
 * <p>POST /data/TransformFlowSave.json         保存规则
 * <p>POST /data/TransformFlowQuery.json        规则列表
 * <p>POST /data/TransformFlowGet.json          规则详情
 * <p>POST /data/TransformFlowDelete.json       删除规则
 * <p>POST /data/TransformExecute.json          执行规则（异步）
 * <p>POST /data/TransformTraceQuery.json       追踪概览
 * <p>POST /data/TransformTraceDataQuery.json   转换前/后数据分页
 * <p>POST /data/TransformTraceChangedQuery.json 变更明细分页
 * <p>POST /data/TransformTraceCompare.json     单行转换前后对比
 * <p>GET  /data/TransformTraceExport.json      导出 CSV
 */
@RestController
@RequestMapping("/data")
public class TransformController {

    private static final Logger log = LoggerFactory.getLogger(TransformController.class);

    @Autowired
    private TransformFlowService transformFlowService;

    @Autowired
    private TransformFlowExecuteService transformFlowExecuteService;

    @Autowired
    private DedupTraceService dedupTraceService;

    @PostMapping("/TransformFlowSave")
    public Map<String, Object> save(@RequestBody Map<String, Object> body) {
        try {
            transformFlowService.save(body);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("flow_id", body.get("flow_id"));
            return ok(data, "保存成功");
        } catch (Exception e) {
            log.error("保存格式转换规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformFlowQuery")
    public Map<String, Object> query() {
        try {
            return ok(transformFlowService.list(), "成功");
        } catch (Exception e) {
            log.error("查询格式转换规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformFlowGet")
    public Map<String, Object> get(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            Map<String, Object> flow = transformFlowService.get(flowId);
            if (flow == null) {
                throw new RuntimeException("规则不存在：" + flowId);
            }
            return ok(flow, "成功");
        } catch (Exception e) {
            log.error("查询格式转换规则详情失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformFlowDelete")
    public Map<String, Object> delete(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            transformFlowService.delete(flowId);
            return ok(null, "删除成功");
        } catch (Exception e) {
            log.error("删除格式转换规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformExecute")
    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            return ok(transformFlowExecuteService.execute(flowId), "已开始执行");
        } catch (Exception e) {
            log.error("执行格式转换规则失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformTraceQuery")
    public Map<String, Object> traceQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            String runId = body == null ? "" : str(body.get("run_id"));
            Map<String, Object> data = dedupTraceService.getTransformOverview(flowId, runId);
            Object run = data.get("run");
            String effectiveFlowId = flowId;
            if (effectiveFlowId.isEmpty() && run instanceof Map<?, ?> runMap) {
                effectiveFlowId = str(runMap.get("flow_id"));
            }
            data.put("flow", effectiveFlowId.isEmpty() ? null : transformFlowService.get(effectiveFlowId));
            return ok(data, "成功");
        } catch (Exception e) {
            log.error("查询转换追踪失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformTraceDataQuery")
    public Map<String, Object> traceDataQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            String type = body == null ? "result" : str(body.get("type"));
            int page = body == null ? 1 : intValue(body.get("page"), 1);
            int size = body == null ? 20 : intValue(body.get("size"), 20);
            return ok(dedupTraceService.transformDataPage(runId, type, page, size), "成功");
        } catch (Exception e) {
            log.error("查询转换数据失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformTraceChangedQuery")
    public Map<String, Object> traceChangedQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            int page = body == null ? 1 : intValue(body.get("page"), 1);
            int size = body == null ? 20 : intValue(body.get("size"), 20);
            return ok(dedupTraceService.transformChangedPage(runId, page, size), "成功");
        } catch (Exception e) {
            log.error("查询转换变更明细失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/TransformTraceCompare")
    public Map<String, Object> traceCompare(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            String rowId = body == null ? "" : str(body.get("row_id"));
            return ok(dedupTraceService.transformCompare(runId, rowId), "成功");
        } catch (Exception e) {
            log.error("查询转换行对比失败", e);
            return fail(e.getMessage());
        }
    }

    @GetMapping("/TransformTraceExport")
    public void export(@RequestParam("run_id") String runId,
                       @RequestParam(value = "type", required = false, defaultValue = "result") String type,
                       HttpServletResponse response) throws IOException {
        String label = "changed".equalsIgnoreCase(type) ? "变更明细"
                : ("source".equalsIgnoreCase(type) ? "转换前数据" : "转换后数据");
        String fileName = "转换效果追踪_" + label + "_" + runId + ".csv";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        try {
            if ("changed".equalsIgnoreCase(type)) {
                dedupTraceService.exportTransformChangedCsv(runId, response.getWriter());
            } else {
                dedupTraceService.exportSnapshotCsv(runId, type, response.getWriter());
            }
        } catch (Exception e) {
            log.error("导出转换追踪数据失败 runId={}, type={}", runId, type, e);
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
