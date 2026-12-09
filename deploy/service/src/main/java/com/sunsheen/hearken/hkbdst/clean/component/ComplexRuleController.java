package com.sunsheen.hearken.hkbdst.clean.component;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.hearken.hkbdst.clean.service.ComplexRuleService;

/**
 * 复杂规则管理接口（数据清洗 / 复杂规则管理页面 + 画布构件库）。
 *
 * <p>POST /data/ComplexRuleUpload.json   上传/更新规则 jar（multipart）
 * <p>POST /data/ComplexRuleQuery.json    查询规则列表（画布构件库传 only_enabled=true）
 * <p>POST /data/ComplexRuleDelete.json   删除规则
 * <p>POST /data/ComplexRuleStatus.json   启用/停用规则
 * <p>GET  /data/ComplexRuleDownload.json 下载规则 jar
 */
@RestController
@RequestMapping("/data")
public class ComplexRuleController {

    private static final Logger log = LoggerFactory.getLogger(ComplexRuleController.class);

    @Autowired
    private ComplexRuleService complexRuleService;

    /** 上传/更新规则 jar */
    @PostMapping("/ComplexRuleUpload")
    public Map<String, Object> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "rule_name", required = false) String ruleName,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "scenes", required = false) String scenes,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "rule_id", required = false) String ruleId) {
        try {
            Map<String, Object> data = complexRuleService.upload(file, ruleName, description, scenes, category, ruleId);
            return ok(data, "规则上传成功");
        } catch (Exception e) {
            log.error("复杂规则上传失败", e);
            return fail(e.getMessage());
        }
    }

    /** 修改规则名称与说明（不重新上传 jar） */
    @PostMapping("/ComplexRuleUpdate")
    public Map<String, Object> updateMeta(@RequestBody Map<String, Object> body) {
        try {
            Map<String, Object> data = complexRuleService.updateMeta(
                    str(body.get("rule_id")),
                    str(body.get("rule_name")),
                    str(body.get("description")),
                    str(body.get("scenes")),
                    str(body.get("category")));
            return ok(data, "保存成功");
        } catch (Exception e) {
            log.error("复杂规则信息更新失败", e);
            return fail(e.getMessage());
        }
    }

    /** 查询规则列表 */
    @PostMapping("/ComplexRuleQuery")
    public Map<String, Object> query(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String keyword = body == null ? "" : str(body.get("keyword"));
            boolean onlyEnabled = body != null
                    && ("true".equalsIgnoreCase(str(body.get("only_enabled")))
                        || Boolean.TRUE.equals(body.get("only_enabled")));
            List<Map<String, Object>> rows = complexRuleService.list(keyword, onlyEnabled,
                    body == null ? "" : str(body.get("scene")));
            return ok(rows, "成功");
        } catch (Exception e) {
            log.error("查询复杂规则失败", e);
            return fail(e.getMessage());
        }
    }

    /** 删除规则 */
    @PostMapping("/ComplexRuleDelete")
    public Map<String, Object> delete(@RequestBody Map<String, Object> body) {
        try {
            complexRuleService.delete(str(body.get("rule_id")));
            return ok(null, "删除成功");
        } catch (Exception e) {
            log.error("删除复杂规则失败", e);
            return fail(e.getMessage());
        }
    }

    /** 启用/停用规则 */
    @PostMapping("/ComplexRuleStatus")
    public Map<String, Object> updateStatus(@RequestBody Map<String, Object> body) {
        try {
            complexRuleService.updateStatus(str(body.get("rule_id")), str(body.get("status")));
            return ok(null, "操作成功");
        } catch (Exception e) {
            log.error("更新复杂规则状态失败", e);
            return fail(e.getMessage());
        }
    }

    /** 下载规则 jar */
    @GetMapping("/ComplexRuleDownload")
    public ResponseEntity<?> download(@RequestParam("rule_id") String ruleId) {
        Map<String, Object> rule = complexRuleService.get(ruleId);
        if (rule == null) {
            return ResponseEntity.notFound().build();
        }
        File file = new File(str(rule.get("jar_path")));
        if (!file.isFile()) {
            return ResponseEntity.notFound().build();
        }
        try {
            String fileName = str(rule.get("jar_name"));
            if (fileName.isEmpty()) {
                fileName = file.getName();
            }
            String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(file.length())
                    .body(new ByteArrayResource(Files.readAllBytes(file.toPath())));
        } catch (Exception e) {
            log.error("下载复杂规则失败 ruleId={}", ruleId, e);
            return ResponseEntity.internalServerError().build();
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
}
