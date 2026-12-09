package com.sunsheen.hearken.hkbdst.appcenter.component;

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

import com.sunsheen.hearken.hkbdst.appcenter.service.AppAssemblyService;
import com.sunsheen.hearken.hkbdst.appcenter.service.AppCenterRepository;
import com.sunsheen.hearken.hkbdst.appcenter.service.AppScheduleService;
import com.sunsheen.hearken.hkbdst.appcenter.service.ComponentCatalogService;
import com.sunsheen.hearken.hkbdst.appcenter.service.DataFlowService;
import com.sunsheen.hearken.hkbdst.appcenter.service.InsightDecisionService;
import com.sunsheen.hearken.hkbdst.appcenter.service.UserMenuVisibilityService;
import com.sunsheen.hearken.hkbdst.fq.service.PageFlowService;

/**
 * 智慧应用中心后端接口：组件库、数据编排、页面组装、洞察、决策。
 */
@RestController
@RequestMapping("/data")
public class AppCenterController {

    private static final Logger log = LoggerFactory.getLogger(AppCenterController.class);

    @Autowired
    private ComponentCatalogService componentService;

    @Autowired
    private DataFlowService dataFlowService;

    @Autowired
    private UserMenuVisibilityService userMenuVisibilityService;

    @Autowired
    private AppAssemblyService appAssemblyService;

    @Autowired
    private InsightDecisionService insightDecisionService;

    @Autowired
    private AppScheduleService appScheduleService;

    @Autowired
    private PageFlowService pageFlowService;

    // ==================== 组件库 ====================

    @PostMapping("/WidgetComponentQuery")
    public Map<String, Object> componentQuery(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> componentService.list(str(body, "keyword"), str(body, "category"),
                str(body, "domain"), str(body, "chartType")));
    }

    @PostMapping("/WidgetComponentGet")
    public Map<String, Object> componentGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> componentService.get(str(body, "id")));
    }

    @PostMapping("/WidgetComponentDict")
    public Map<String, Object> componentDict() {
        return run(componentService::dictionaries);
    }

    @PostMapping("/WidgetComponentUsages")
    public Map<String, Object> componentUsages(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> componentService.usages(str(body, "id")));
    }

    // ==================== 数据编排 ====================

    @PostMapping("/DataFlowQuery")
    public Map<String, Object> dataFlowQuery(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> dataFlowService.list(str(body, "keyword")));
    }

    @PostMapping("/DataFlowGet")
    public Map<String, Object> dataFlowGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> dataFlowService.get(str(body, "flow_id")));
    }

    @PostMapping("/DataFlowSave")
    public Map<String, Object> dataFlowSave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            dataFlowService.save(body == null ? new LinkedHashMap<>() : body);
            return dataFlowService.get(str(body, "flow_id"));
        });
    }

    @PostMapping("/DataFlowPublish")
    public Map<String, Object> dataFlowPublish(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> dataFlowService.publish(str(body, "flow_id")));
    }

    @PostMapping("/DataFlowExecute")
    public Map<String, Object> dataFlowExecute(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> params = new LinkedHashMap<>(body == null ? Map.of() : body);
        String flowId = str(body, "flow_id");
        // 页面编排流程：按画布节点执行（查询数据源 → 复杂规则计算 → 写入目标表）
        if (pageFlowService.supports(flowId)) {
            return run(() -> {
                Map<String, Object> result;
                try {
                    result = pageFlowService.execute(flowId);
                } catch (Exception e) {
                    dataFlowService.recordRun(flowId, params, null, 0, "失败", e.getMessage());
                    throw e;
                }
                int rowCount = 0;
                if (result.get("tables") instanceof Map<?, ?> tables) {
                    for (Object value : tables.values()) {
                        if (value instanceof Number number) {
                            rowCount += number.intValue();
                        }
                    }
                }
                String runId = dataFlowService.recordRun(flowId, params, result, rowCount, "成功", null);
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("run_id", runId);
                out.put("flow_id", flowId);
                out.put("row_count", rowCount);
                out.put("tables", result.get("tables"));
                out.put("steps", result.get("steps"));
                out.put("result", result);
                return out;
            });
        }
        return run(() -> dataFlowService.execute(flowId, params));
    }

    @PostMapping("/DataFlowRunQuery")
    public Map<String, Object> dataFlowRunQuery(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> dataFlowService.runs(str(body, "flow_id")));
    }

    @PostMapping("/DataFlowRunResult")
    public Map<String, Object> dataFlowRunResult(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> dataFlowService.runResult(str(body, "run_id")));
    }

    @PostMapping("/DataFlowDelete")
    public Map<String, Object> dataFlowDelete(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            dataFlowService.delete(str(body, "flow_id"));
            return null;
        });
    }

    @PostMapping("/DataFlowReorder")
    public Map<String, Object> dataFlowReorder(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            List<String> ids = new ArrayList<>();
            Object value = body == null ? null : body.get("flow_ids");
            if (value instanceof List<?> list) {
                list.forEach(item -> ids.add(String.valueOf(item)));
            }
            dataFlowService.reorder(ids);
            return null;
        });
    }

    /** 定时任务配置保存：把 cycle/cron/concurrency/timeout_min/retry_count 写回 BDST_DATA_FLOW。 */
    @PostMapping("/DataFlowScheduleSave")
    public Map<String, Object> dataFlowScheduleSave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            String flowId = str(body, "flow_id");
            if (flowId == null || flowId.isBlank()) {
                throw new IllegalArgumentException("flow_id 不能为空");
            }
            // 禁用定时：cycle/cron 全部清空
            Boolean enabled = body == null ? null : (Boolean) body.get("enabled");
            if (enabled != null && !enabled) {
                dataFlowService.updateSchedule(flowId, "", "", "", null, null);
                return Map.of("success", true);
            }
            String cycle = str(body, "cycle");
            String cron = str(body, "cron");
            String concurrency = str(body, "concurrency");
            Integer timeout = body == null ? null : (body.get("timeoutMin") == null ? null : Integer.valueOf(body.get("timeoutMin").toString()));
            Integer retry = body == null ? null : (body.get("retryCount") == null ? null : Integer.valueOf(body.get("retryCount").toString()));
            dataFlowService.updateSchedule(flowId, cycle, cron, concurrency, timeout, retry);
            return Map.of("success", true);
        });
    }

    // ==================== 页面显隐配置（按账号） ====================

    @PostMapping("/UserMenuVisibilityUsers")
    public Map<String, Object> userMenuVisibilityUsers(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> userMenuVisibilityService.users(str(body, "keyword")));
    }

    @PostMapping("/UserMenuVisibilityTree")
    public Map<String, Object> userMenuVisibilityTree(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> userMenuVisibilityService.tree(str(body, "account")));
    }

    @PostMapping("/UserMenuVisibilitySave")
    public Map<String, Object> userMenuVisibilitySave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            List<String> hiddenIds = new ArrayList<>();
            Object value = body == null ? null : body.get("hidden_ids");
            if (value instanceof List<?> list) {
                list.forEach(item -> hiddenIds.add(String.valueOf(item)));
            }
            return userMenuVisibilityService.saveHidden(str(body, "account"), hiddenIds);
        });
    }

    // ==================== 应用与页面配置 ====================

    @PostMapping("/AppQuery")
    public Map<String, Object> appQuery(@RequestBody(required = false) Map<String, Object> body) {
        boolean portalOnly = "true".equalsIgnoreCase(str(body, "portalVisible"));
        return run(() -> appAssemblyService.listApps(portalOnly));
    }

    @PostMapping("/AppGet")
    public Map<String, Object> appGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.getApp(str(body, "app_id")));
    }

    @PostMapping("/AppDelete")
    public Map<String, Object> appDelete(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.deleteApp(str(body, "app_id")));
    }

    @PostMapping("/AppPageGet")
    public Map<String, Object> appPageGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.getPageConfig(str(body, "app_id")));
    }

    @PostMapping("/AppPageSave")
    public Map<String, Object> appPageSave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.savePageConfig(body == null ? new LinkedHashMap<>() : body));
    }

    @PostMapping("/AppPageTest")
    public Map<String, Object> appPageTest(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.test(str(body, "app_id")));
    }

    @PostMapping("/AppPageSubmit")
    public Map<String, Object> appPageSubmit(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.submitReview(str(body, "app_id")));
    }

    @PostMapping("/AppPagePublish")
    public Map<String, Object> appPagePublish(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.publish(str(body, "app_id")));
    }

    @PostMapping("/AppPageRollback")
    public Map<String, Object> appPageRollback(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.rollback(str(body, "app_id")));
    }

    @PostMapping("/AppStatus")
    public Map<String, Object> appStatus(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.updateStatus(str(body, "app_id"), str(body, "status")));
    }

    /** 智慧应用定时配置：查询 */
    @PostMapping("/AppScheduleGet")
    public Map<String, Object> appScheduleGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appScheduleService.get(str(body, "app_id")));
    }

    /** 智慧应用定时配置：保存 */
    @PostMapping("/AppScheduleSave")
    public Map<String, Object> appScheduleSave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appScheduleService.save(body == null ? new LinkedHashMap<>() : body));
    }

    @PostMapping("/AppChangelogQuery")
    public Map<String, Object> appChangelog(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> appAssemblyService.changelogList(str(body, "app_id")));
    }

    @PostMapping("/AppAnalyze")
    public Map<String, Object> appAnalyze(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            Map<String, Object> params = new LinkedHashMap<>(body == null ? Map.of() : body);
            return appAssemblyService.analyze(str(body, "app_id"), params);
        });
    }

    // ==================== 智能洞察 ====================

    @PostMapping("/InsightTaskQuery")
    public Map<String, Object> insightQuery(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.insightList(str(body, "keyword"),
                str(body, "analysisType"), str(body, "datasetId")));
    }

    @PostMapping("/InsightTaskGet")
    public Map<String, Object> insightGet(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.insightGet(str(body, "task_id")));
    }

    @PostMapping("/InsightTaskSave")
    public Map<String, Object> insightSave(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.insightSave(body == null ? new LinkedHashMap<>() : body));
    }

    @PostMapping("/InsightTaskRun")
    public Map<String, Object> insightRun(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.insightRun(str(body, "task_id")));
    }

    @PostMapping("/InsightTaskDelete")
    public Map<String, Object> insightDelete(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> {
            insightDecisionService.insightDelete(str(body, "task_id"));
            return Map.of("task_id", str(body, "task_id"), "deleted", true);
        });
    }

    @PostMapping("/InsightAction")
    public Map<String, Object> insightAction(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.insightAction(body == null ? new LinkedHashMap<>() : body));
    }

    // ==================== 决策建议 ====================

    @PostMapping("/DecisionQuery")
    public Map<String, Object> decisionQuery(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.decisionList(str(body, "status")));
    }

    @PostMapping("/DecisionCreate")
    public Map<String, Object> decisionCreate(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.decisionCreate(body == null ? new LinkedHashMap<>() : body));
    }

    @PostMapping("/DecisionDispatch")
    public Map<String, Object> decisionDispatch(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.decisionDispatch(str(body, "decision_id")));
    }

    @PostMapping("/DecisionReview")
    public Map<String, Object> decisionReview(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.decisionReview(str(body, "decision_id"),
                body == null ? new LinkedHashMap<>() : body));
    }

    @PostMapping("/AlertQuery")
    public Map<String, Object> alertQuery() {
        return run(insightDecisionService::alerts);
    }

    @PostMapping("/AlertAck")
    public Map<String, Object> alertAck(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.alertAck(str(body, "id")));
    }

    @PostMapping("/AlertToDecision")
    public Map<String, Object> alertToDecision(@RequestBody(required = false) Map<String, Object> body) {
        return run(() -> insightDecisionService.alertToDecision(str(body, "id")));
    }

    // ==================== 通用 ====================

    private interface Action {
        Object run() throws Exception;
    }

    private Map<String, Object> run(Action action) {
        try {
            return ok(action.run());
        } catch (Exception e) {
            log.error("智慧应用中心接口执行失败", e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "ok");
        result.put("msg", "ok");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        String message = msg == null || msg.isBlank() ? "操作失败" : msg;
        result.put("code", 500);
        result.put("message", message);
        result.put("msg", message);
        result.put("data", null);
        return result;
    }

    private String str(Map<String, Object> body, String key) {
        if (body == null) {
            return "";
        }
        Object value = body.get(key);
        if (value == null) {
            value = body.get(toCamel(key));
        }
        return value == null ? "" : value.toString().trim();
    }

    private String toCamel(String key) {
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : key.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }
}
