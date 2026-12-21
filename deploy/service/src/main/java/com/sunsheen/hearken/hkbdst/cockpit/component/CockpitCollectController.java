package com.sunsheen.hearken.hkbdst.cockpit.component;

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

import com.sunsheen.hearken.hkbdst.cockpit.service.CcAccessService;
import com.sunsheen.hearken.hkbdst.cockpit.service.CcConfigService;
import com.sunsheen.hearken.hkbdst.cockpit.service.CcControlService;
import com.sunsheen.hearken.hkbdst.cockpit.service.CcParseService;

/**
 * 座舱数据采集 12 项功能统一接口。
 *
 * <p>F-2/F-3/F-7：数据源接入、分类、采集任务（/data/CcSource* / CcRule* / CcTask*）
 * <p>F-4/F-5/F-6：报文解析、音视频解析、文档 OCR（/data/CcTemplate* / CcParse* / CcMedia* / CcDoc*）
 * <p>F-8/F-9/F-10：场次标识、接口元数据、采集方案（/data/CcScene* / CcTag* / CcIface* / CcPlan*）
 * <p>F-11/F-12/F-13：会话控制、监控指标、告警续采（/data/CcSession* / CcEvent* / CcMetric* / CcAlarm* / CcResume*）
 */
@RestController
@RequestMapping("/data")
public class CockpitCollectController {

    private static final Logger log = LoggerFactory.getLogger(CockpitCollectController.class);

    @Autowired
    private CcConfigService configService;

    @Autowired
    private CcAccessService accessService;

    @Autowired
    private CcParseService parseService;

    @Autowired
    private CcControlService controlService;

    // ==================== F-8 场次与数据标识 ====================

    @PostMapping("/CcSceneList")
    public Map<String, Object> sceneList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.sceneList(str(body, "keyword"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    @PostMapping("/CcSceneSave")
    public Map<String, Object> sceneSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.saveScene(body == null ? Map.of() : body));
    }

    @PostMapping("/CcSceneDetail")
    public Map<String, Object> sceneDetail(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.sceneDetail(str(body, "scene_id")));
    }

    @PostMapping("/CcSceneDelete")
    public Map<String, Object> sceneDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            configService.deleteScene(str(body, "scene_id"));
            return null;
        });
    }

    @PostMapping("/CcSceneCopy")
    public Map<String, Object> sceneCopy(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.copyScene(body == null ? Map.of() : body));
    }

    @PostMapping("/CcSceneOptions")
    public Map<String, Object> sceneOptions(@RequestBody(required = false) Map<String, Object> body) {
        return call(configService::sceneOptions);
    }

    @PostMapping("/CcTagList")
    public Map<String, Object> tagList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.tagList(str(body, "keyword"), str(body, "category"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 200)));
    }

    @PostMapping("/CcTagSave")
    public Map<String, Object> tagSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.saveTag(body == null ? Map.of() : body));
    }

    @PostMapping("/CcTagDelete")
    public Map<String, Object> tagDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            configService.deleteTag(str(body, "tag_id"));
            return null;
        });
    }

    // ==================== F-9 接口元数据 ====================

    @PostMapping("/CcIfaceList")
    public Map<String, Object> ifaceList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.ifaceList(str(body, "keyword"), str(body, "channel_id"), str(body, "status"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 200)));
    }

    @PostMapping("/CcIfaceSave")
    public Map<String, Object> ifaceSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.saveIface(body == null ? Map.of() : body));
    }

    @PostMapping("/CcIfaceDelete")
    public Map<String, Object> ifaceDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            configService.deleteIface(str(body, "iface_id"));
            return null;
        });
    }

    @PostMapping("/CcIfaceImport")
    public Map<String, Object> ifaceImport(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            List<Map<String, Object>> rows = new ArrayList<>();
            Object raw = body == null ? null : body.get("rows");
            if (raw instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        map.forEach((key, value) -> row.put(String.valueOf(key), value));
                        rows.add(row);
                    }
                }
            }
            if (rows.isEmpty()) {
                throw new RuntimeException("导入内容为空");
            }
            return configService.importIfaces(rows, str(body, "mode"));
        });
    }

    // ==================== F-10 采集方案 ====================

    @PostMapping("/CcPlanList")
    public Map<String, Object> planList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.planList(str(body, "keyword"), str(body, "state")));
    }

    @PostMapping("/CcPlanSave")
    public Map<String, Object> planSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.savePlan(body == null ? Map.of() : body));
    }

    @PostMapping("/CcPlanDetail")
    public Map<String, Object> planDetail(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.planDetail(str(body, "plan_id")));
    }

    @PostMapping("/CcPlanDelete")
    public Map<String, Object> planDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            configService.deletePlan(str(body, "plan_id"));
            return null;
        });
    }

    @PostMapping("/CcPlanCheck")
    public Map<String, Object> planCheck(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.selfCheck(str(body, "plan_id")));
    }

    @PostMapping("/CcPlanPublish")
    public Map<String, Object> planPublish(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.publishPlan(str(body, "plan_id"), str(body, "authorizer")));
    }

    @PostMapping("/CcPlanWithdraw")
    public Map<String, Object> planWithdraw(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> configService.withdrawPlan(str(body, "plan_id")));
    }

    // ==================== F-2 数据源接入 ====================

    @PostMapping("/CcSourceList")
    public Map<String, Object> sourceList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceList(str(body, "keyword"), str(body, "protocol"), str(body, "state")));
    }

    @PostMapping("/CcSourceSave")
    public Map<String, Object> sourceSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceSave(body == null ? Map.of() : body));
    }

    @PostMapping("/CcSourceDelete")
    public Map<String, Object> sourceDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            accessService.sourceDelete(str(body, "channel_id"));
            return null;
        });
    }

    @PostMapping("/CcSourceProbe")
    public Map<String, Object> sourceProbe(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceProbe(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceVerify")
    public Map<String, Object> sourceVerify(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceVerify(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceEnable")
    public Map<String, Object> sourceEnable(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceEnable(str(body, "channel_id"), str(body, "authorizer")));
    }

    @PostMapping("/CcSourceDisable")
    public Map<String, Object> sourceDisable(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceDisable(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceIsolate")
    public Map<String, Object> sourceIsolate(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceIsolate(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceUnisolate")
    public Map<String, Object> sourceUnisolate(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceUnisolate(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceStart")
    public Map<String, Object> sourceStart(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceStart(str(body, "channel_id")));
    }

    @PostMapping("/CcSourceStop")
    public Map<String, Object> sourceStop(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.sourceStop(str(body, "channel_id")));
    }

    @PostMapping("/CcChannelOptions")
    public Map<String, Object> channelOptions(@RequestBody(required = false) Map<String, Object> body) {
        return call(accessService::channelOptions);
    }

    @PostMapping("/CcCheckpointList")
    public Map<String, Object> checkpointList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.checkpointList(str(body, "channel_id"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    // ==================== F-3 分类 ====================

    @PostMapping("/CcRuleList")
    public Map<String, Object> ruleList(@RequestBody(required = false) Map<String, Object> body) {
        return call(accessService::ruleList);
    }

    @PostMapping("/CcRuleSave")
    public Map<String, Object> ruleSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.ruleSave(body == null ? Map.of() : body));
    }

    @PostMapping("/CcRuleDelete")
    public Map<String, Object> ruleDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            accessService.ruleDelete(str(body, "rule_id"));
            return null;
        });
    }

    @PostMapping("/CcClassifySnapshot")
    public Map<String, Object> classifySnapshot(@RequestBody(required = false) Map<String, Object> body) {
        return call(accessService::classifySnapshot);
    }

    @PostMapping("/CcQueueStats")
    public Map<String, Object> queueStats(@RequestBody(required = false) Map<String, Object> body) {
        return call(accessService::queueStats);
    }

    // ==================== F-7 采集任务 ====================

    @PostMapping("/CcTaskList")
    public Map<String, Object> taskList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskList(str(body, "mode"), str(body, "state")));
    }

    @PostMapping("/CcTaskCreate")
    public Map<String, Object> taskCreate(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskCreate(body == null ? Map.of() : body));
    }

    @PostMapping("/CcTaskDetail")
    public Map<String, Object> taskDetail(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskDetail(str(body, "task_id")));
    }

    @PostMapping("/CcTaskStop")
    public Map<String, Object> taskStop(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskStop(str(body, "task_id")));
    }

    @PostMapping("/CcTaskPause")
    public Map<String, Object> taskPause(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskPause(str(body, "task_id")));
    }

    @PostMapping("/CcTaskResume")
    public Map<String, Object> taskResume(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> accessService.taskResume(str(body, "task_id")));
    }

    // ==================== F-4 报文解析 ====================

    @PostMapping("/CcTemplateList")
    public Map<String, Object> templateList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.templateList(str(body, "channel_id")));
    }

    @PostMapping("/CcTemplateSave")
    public Map<String, Object> templateSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.saveTemplate(body == null ? Map.of() : body));
    }

    @PostMapping("/CcTemplateDelete")
    public Map<String, Object> templateDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            parseService.deleteTemplate(str(body, "template_id"));
            return null;
        });
    }

    @PostMapping("/CcParseRun")
    public Map<String, Object> parseRun(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.parse(str(body, "channel_id"), str(body, "template_id"),
                intValue(body == null ? null : body.get("limit"), 50)));
    }

    @PostMapping("/CcParseResults")
    public Map<String, Object> parseResults(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.parseResultList(str(body, "channel_id"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 20)));
    }

    @PostMapping("/CcParseStats")
    public Map<String, Object> parseStats(@RequestBody(required = false) Map<String, Object> body) {
        return call(parseService::parseStats);
    }

    // ==================== F-5 / F-6 文件解析 ====================

    @PostMapping("/CcFileList")
    public Map<String, Object> fileList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.fileList(str(body, "category"), str(body, "status"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    @PostMapping("/CcFileDetail")
    public Map<String, Object> fileDetail(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.fileDetail(str(body, "file_id")));
    }

    @PostMapping("/CcMediaScan")
    public Map<String, Object> mediaScan(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.mediaScan(str(body, "dir_path")));
    }

    @PostMapping("/CcMediaProbe")
    public Map<String, Object> mediaProbe(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.mediaProbe(str(body, "file_id")));
    }

    @PostMapping("/CcDocScan")
    public Map<String, Object> docScan(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.docScan(str(body, "dir_path"), str(body, "category")));
    }

    @PostMapping("/CcDocParse")
    public Map<String, Object> docParse(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> parseService.docParse(str(body, "file_id"), str(body, "parse_mode")));
    }

    // ==================== F-11 会话与事件 ====================

    @PostMapping("/CcSessionList")
    public Map<String, Object> sessionList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionList(str(body, "state")));
    }

    @PostMapping("/CcSessionCreate")
    public Map<String, Object> sessionCreate(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionCreate(body == null ? Map.of() : body));
    }

    @PostMapping("/CcSessionDetail")
    public Map<String, Object> sessionDetail(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionDetail(str(body, "session_id")));
    }

    @PostMapping("/CcSessionStart")
    public Map<String, Object> sessionStart(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionStart(str(body, "session_id")));
    }

    @PostMapping("/CcSessionPause")
    public Map<String, Object> sessionPause(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionPause(str(body, "session_id")));
    }

    @PostMapping("/CcSessionResume")
    public Map<String, Object> sessionResume(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionResume(str(body, "session_id")));
    }

    @PostMapping("/CcSessionStop")
    public Map<String, Object> sessionStop(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionStop(str(body, "session_id")));
    }

    @PostMapping("/CcSessionComplete")
    public Map<String, Object> sessionComplete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.sessionComplete(str(body, "session_id")));
    }

    @PostMapping("/CcEventList")
    public Map<String, Object> eventList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.eventList(str(body, "session_id"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    @PostMapping("/CcEventAdd")
    public Map<String, Object> eventAdd(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.eventAdd(body == null ? Map.of() : body));
    }

    @PostMapping("/CcEventDelete")
    public Map<String, Object> eventDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            controlService.eventDelete(str(body, "event_id"));
            return null;
        });
    }

    // ==================== F-12 监控指标 ====================

    @PostMapping("/CcMetricList")
    public Map<String, Object> metricList(@RequestBody(required = false) Map<String, Object> body) {
        return call(controlService::metricList);
    }

    @PostMapping("/CcMetricSave")
    public Map<String, Object> metricSave(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.metricSave(body == null ? Map.of() : body));
    }

    @PostMapping("/CcMetricDelete")
    public Map<String, Object> metricDelete(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> {
            controlService.metricDelete(str(body, "metric_id"));
            return null;
        });
    }

    @PostMapping("/CcMetricPreview")
    public Map<String, Object> metricPreview(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.metricPreview(str(body, "metric_id")));
    }

    // ==================== F-13 告警与续采 ====================

    @PostMapping("/CcAlarmList")
    public Map<String, Object> alarmList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.alarmList(str(body, "level"), str(body, "status"),
                str(body, "channel_id"), str(body, "alarm_type"),
                intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    @PostMapping("/CcAlarmHandle")
    public Map<String, Object> alarmHandle(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.alarmHandle(body == null ? Map.of() : body));
    }

    @PostMapping("/CcResumeList")
    public Map<String, Object> resumeList(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.resumeList(intValue(body == null ? null : body.get("page"), 1),
                intValue(body == null ? null : body.get("size"), 50)));
    }

    @PostMapping("/CcResumeCreate")
    public Map<String, Object> resumeCreate(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.resumeCreateByBody(body == null ? Map.of() : body));
    }

    @PostMapping("/CcResumeExecute")
    public Map<String, Object> resumeExecute(@RequestBody(required = false) Map<String, Object> body) {
        return call(() -> controlService.resumeExecute(str(body, "resume_id")));
    }

    // ==================== 工具 ====================

    private interface Supplier {
        Object get() throws Exception;
    }

    private Map<String, Object> call(Supplier supplier) {
        try {
            return ok(supplier.get());
        } catch (Exception e) {
            log.warn("座舱数据采集接口执行失败：{}", e.getMessage());
            return fail(e.getMessage());
        }
    }

    private String str(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        return value == null ? "" : value.toString().trim();
    }

    private int intValue(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null || value.toString().trim().isEmpty() ? defaultValue
                    : (int) Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 1);
        result.put("status", 200);
        result.put("msg", "成功");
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
}
