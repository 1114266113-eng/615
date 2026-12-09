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

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 去重效果追踪接口。
 *
 * <p>POST /data/DedupTraceQuery.json       查询规则执行追踪概览（执行列表 + 当前执行 + 列信息）
 * <p>POST /data/DedupTraceDataQuery.json   明细分页（type=clean 清洗后数据 / type=removed 被移除数据）
 * <p>POST /data/DedupTraceGroupQuery.json  重复组分页（保留行 + 被移除条数）
 * <p>POST /data/DedupTraceGroupDetail.json 重复组详情（保留行 + 被移除行）
 * <p>GET  /data/DedupTraceExport.json      导出明细 CSV
 */
@RestController
@RequestMapping("/data")
public class DedupTraceController {

    private static final Logger log = LoggerFactory.getLogger(DedupTraceController.class);

    @Autowired
    private DedupTraceService dedupTraceService;

    @Autowired
    private DedupFlowService dedupFlowService;

    /** 查询追踪概览 */
    @PostMapping("/DedupTraceQuery")
    public Map<String, Object> query(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null ? "" : str(body.get("flow_id"));
            String runId = body == null ? "" : str(body.get("run_id"));
            Map<String, Object> data = dedupTraceService.getOverview(flowId, runId);
            Object run = data.get("run");
            String effectiveFlowId = flowId;
            if (effectiveFlowId.isEmpty() && run instanceof Map<?, ?> runMap) {
                effectiveFlowId = str(runMap.get("flow_id"));
            }
            data.put("flow", effectiveFlowId.isEmpty() ? null : dedupFlowService.get(effectiveFlowId));
            return ok(data, "成功");
        } catch (Exception e) {
            log.error("查询去重追踪失败", e);
            return fail(e.getMessage());
        }
    }

    /** 明细分页查询 */
    @PostMapping("/DedupTraceDataQuery")
    public Map<String, Object> dataQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            String type = body == null ? "clean" : str(body.get("type"));
            int pageNum = body == null ? 1 : intValue(body.get("page"), 1);
            int pageSize = body == null ? 20 : intValue(body.get("size"), 20);
            return ok(dedupTraceService.dataPage(runId, type, pageNum, pageSize), "成功");
        } catch (Exception e) {
            log.error("查询去重明细失败", e);
            return fail(e.getMessage());
        }
    }

    /** 重复组分页查询 */
    @PostMapping("/DedupTraceGroupQuery")
    public Map<String, Object> groupQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            int pageNum = body == null ? 1 : intValue(body.get("page"), 1);
            int pageSize = body == null ? 20 : intValue(body.get("size"), 20);
            return ok(dedupTraceService.groupPage(runId, pageNum, pageSize), "成功");
        } catch (Exception e) {
            log.error("查询重复组失败", e);
            return fail(e.getMessage());
        }
    }

    /** 重复组详情 */
    @PostMapping("/DedupTraceGroupDetail")
    public Map<String, Object> groupDetail(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String runId = body == null ? "" : str(body.get("run_id"));
            String keptId = body == null ? "" : str(body.get("kept_id"));
            if (keptId.isEmpty()) {
                throw new RuntimeException("kept_id 不能为空");
            }
            return ok(dedupTraceService.groupDetail(runId, keptId), "成功");
        } catch (Exception e) {
            log.error("查询重复组详情失败", e);
            return fail(e.getMessage());
        }
    }

    /** 导出明细 CSV */
    @GetMapping("/DedupTraceExport")
    public void export(@RequestParam("run_id") String runId,
                       @RequestParam(value = "type", required = false, defaultValue = "clean") String type,
                       HttpServletResponse response) throws IOException {
        String label = "removed".equalsIgnoreCase(type) ? "被移除数据" : "清洗后数据";
        String fileName = "去重追踪_" + label + "_" + runId + ".csv";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        try {
            dedupTraceService.exportCsv(runId, type, response.getWriter());
        } catch (Exception e) {
            log.error("导出清洗追踪明细失败 runId={}, type={}", runId, type, e);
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
