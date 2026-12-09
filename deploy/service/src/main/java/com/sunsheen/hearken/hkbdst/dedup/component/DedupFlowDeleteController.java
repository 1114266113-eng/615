package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;

/**
 * 数据去重流程删除接口。
 *
 * <p>POST /data/DedupFlowDelete  删除去重/融合清洗流程定义
 */
@RestController
@RequestMapping("/data")
public class DedupFlowDeleteController {

    private static final Logger log = LoggerFactory.getLogger(DedupFlowDeleteController.class);

    @Autowired
    private DedupFlowService dedupFlowService;

    @PostMapping("/DedupFlowDelete")
    public Map<String, Object> delete(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null || body.get("flow_id") == null ? "" : body.get("flow_id").toString();
            dedupFlowService.delete(flowId);
            return ok(null, "删除成功");
        } catch (Exception e) {
            log.error("删除去重流程失败", e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> ok(Object data, String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", msg);
        result.put("msg", msg);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        String message = msg == null || msg.isBlank() ? "操作失败" : msg;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        result.put("message", message);
        result.put("msg", message);
        result.put("data", null);
        return result;
    }
}
