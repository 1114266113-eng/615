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
 * 数据加工流程接口。
 *
 * <p>数据加工流程独立保存在 BDST_PROCESS_FLOW，与「数据去重」流程（BDST_DEDUP_FLOW）互不影响。
 * 执行复用清洗流程执行引擎，支持服务取数、复杂规则、保存等节点。
 *
 * <p>POST /data/ProcessFlowQuery    流程列表
 * <p>POST /data/ProcessFlowGet      流程详情
 * <p>POST /data/ProcessFlowSave     保存流程
 * <p>POST /data/ProcessFlowDelete   删除流程
 * <p>POST /data/ProcessFlowExecute  执行流程
 */
@RestController
@RequestMapping("/data")
public class ProcessFlowController {

    private static final Logger log = LoggerFactory.getLogger(ProcessFlowController.class);

    @Autowired
    private DedupFlowService dedupFlowService;

    @Autowired
    private DedupFlowExecuteComponent dedupFlowExecuteComponent;

    /** 查询数据加工流程列表 */
    @PostMapping("/ProcessFlowQuery")
    public Map<String, Object> query(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(dedupFlowService.listFrom(DedupFlowService.PROCESS_FLOW_TABLE));
        } catch (Exception e) {
            log.error("查询数据加工流程失败", e);
            return fail(e.getMessage());
        }
    }

    /** 查询数据加工流程详情 */
    @PostMapping("/ProcessFlowGet")
    public Map<String, Object> get(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(dedupFlowService.getFrom(DedupFlowService.PROCESS_FLOW_TABLE, str(body, "flow_id")));
        } catch (Exception e) {
            log.error("查询数据加工流程详情失败", e);
            return fail(e.getMessage());
        }
    }

    /** 保存数据加工流程 */
    @PostMapping("/ProcessFlowSave")
    public Map<String, Object> save(@RequestBody(required = false) Map<String, Object> body) {
        try {
            Map<String, Object> params = body == null ? new LinkedHashMap<>() : body;
            dedupFlowService.saveTo(DedupFlowService.PROCESS_FLOW_TABLE, params);
            return ok(dedupFlowService.getFrom(DedupFlowService.PROCESS_FLOW_TABLE, str(body, "flow_id")),
                    "保存成功");
        } catch (Exception e) {
            log.error("保存数据加工流程失败", e);
            return fail(e.getMessage());
        }
    }

    /** 删除数据加工流程 */
    @PostMapping("/ProcessFlowDelete")
    public Map<String, Object> delete(@RequestBody(required = false) Map<String, Object> body) {
        try {
            dedupFlowService.deleteFrom(DedupFlowService.PROCESS_FLOW_TABLE, str(body, "flow_id"));
            return ok(null, "删除成功");
        } catch (Exception e) {
            log.error("删除数据加工流程失败", e);
            return fail(e.getMessage());
        }
    }

    /** 执行数据加工流程 */
    @PostMapping("/ProcessFlowExecute")
    public Map<String, Object> execute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = str(body, "flow_id");
            if (flowId.isEmpty()) {
                throw new RuntimeException("flow_id 不能为空");
            }
            return ok(dedupFlowExecuteComponent.startExecute(flowId, DedupFlowService.PROCESS_FLOW_TABLE),
                    "流程已开始执行");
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
}
