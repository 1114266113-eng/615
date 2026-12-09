package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 应用与页面配置：应用主数据、页面配置持久化、测试/审核/发布/回退/停用生命周期。
 */
@Service
public class AppAssemblyService {

    @Autowired
    private AppCenterRepository repo;

    @Autowired
    private DataFlowService dataFlowService;

    public List<Map<String, Object>> listApps(boolean portalOnly) {
        repo.ensureInitialized();
        String sql = "SELECT * FROM BDST_APP";
        if (portalOnly) {
            sql += " WHERE STATUS = '已发布'";
        }
        sql += " ORDER BY LAST_UPDATED_DATE DESC";
        return repo.jdbc().query(sql, (rs, i) -> AppCenterRepository.row(rs));
    }

    public Map<String, Object> getApp(String appId) {
        repo.ensureInitialized();
        List<Map<String, Object>> apps = repo.jdbc().query("SELECT * FROM BDST_APP WHERE APP_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), appId);
        if (apps.isEmpty()) {
            return null;
        }
        Map<String, Object> app = apps.get(0);
        app.put("pageConfig", getPageConfig(appId));
        return app;
    }

    /** 删除应用：同时清理页面配置、变更记录以及智慧应用中心菜单授权 */
    public Map<String, Object> deleteApp(String appId) {
        repo.ensureInitialized();
        if (appId == null || appId.isBlank()) {
            throw new IllegalArgumentException("app_id 不能为空");
        }
        if (appRow(appId) == null) {
            throw new IllegalArgumentException("应用不存在：" + appId);
        }
        JdbcTemplate jt = repo.jdbc();
        jt.update("DELETE FROM BDST_APP_PAGE_CONFIG WHERE APP_ID = ?", appId);
        jt.update("DELETE FROM BDST_APP_CHANGELOG WHERE APP_ID = ?", appId);
        jt.update("DELETE FROM BDST_APP WHERE APP_ID = ?", appId);
        // 配置台发布的页面会注册为菜单，删除应用时同步移除菜单与授权
        try {
            jt.update("DELETE FROM ts_role_resource WHERE resource_id = ?", appId);
            jt.update("DELETE FROM ts_user_resource WHERE resource_id = ?", appId);
            jt.update("DELETE FROM ts_resource WHERE id = ?", appId);
        } catch (Exception ignored) {
        }
        try {
            jt.update("DELETE FROM TS_USER_MENU_HIDDEN WHERE RESOURCE_ID = ?", appId);
        } catch (Exception ignored) {
        }
        return Map.of("app_id", appId, "deleted", true);
    }

    public Map<String, Object> getPageConfig(String appId) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query(
                "SELECT * FROM BDST_APP_PAGE_CONFIG WHERE APP_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), appId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        Map<String, Object> config = AppCenterRepository.parse(
                AppCenterRepository.str(row.get("config_json")));
        config.put("appId", appId);
        config.put("pageVersion", row.get("version"));
        config.put("pageStatus", row.get("status"));
        return config;
    }

    public Map<String, Object> savePageConfig(Map<String, Object> body) {
        repo.ensureInitialized();
        String appId = AppCenterRepository.str(body.get("app_id"));
        if (appId.isBlank()) {
            appId = AppCenterRepository.str(body.get("appId"));
        }
        if (appId.isBlank()) {
            throw new IllegalArgumentException("app_id 不能为空");
        }
        Object configObj = body.get("config");
        if (configObj == null) {
            configObj = body.get("page_config");
        }
        if (configObj == null) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("form", body.get("form"));
            fallback.put("steps", body.get("steps"));
            fallback.put("sources", body.get("sources"));
            fallback.put("result", body.get("result"));
            fallback.put("templateId", body.get("templateId"));
            configObj = fallback;
        }
        String configJson = configObj instanceof String ? (String) configObj : AppCenterRepository.json(configObj);
        JdbcTemplate jt = repo.jdbc();
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_APP_PAGE_CONFIG WHERE APP_ID = ?",
                Integer.class, appId);
        if (count != null && count > 0) {
            jt.update("UPDATE BDST_APP_PAGE_CONFIG SET CONFIG_JSON=?, STATUS='草稿', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                    configJson, AppCenterRepository.ts(), appId);
        } else {
            jt.update("INSERT INTO BDST_APP_PAGE_CONFIG (APP_ID, CONFIG_JSON, VERSION, STATUS, LAST_UPDATED_DATE) "
                    + "VALUES (?,?,?,?,?)", appId, configJson, "v1.0", "草稿", AppCenterRepository.ts());
        }
        jt.update("UPDATE BDST_APP SET STATUS='草稿', TEST_PASSED='0', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                AppCenterRepository.ts(), appId);
        // 配置台新建的页面可能还没有应用主数据：保存页面配置时同步创建应用，确保能在智慧应用中心展示
        ensureAppRow(jt, appId, body, configJson);
        changelog(appId, "v1.0", "保存草稿", "配置台", "页面配置保存", configJson);
        return getPageConfig(appId);
    }

    /** 页面配置保存时补齐应用主数据（应用不存在则创建，已存在则同步名称） */
    private void ensureAppRow(JdbcTemplate jt, String appId, Map<String, Object> body, String configJson) {
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_APP WHERE APP_ID = ?", Integer.class, appId);
        Map<String, Object> config = AppCenterRepository.parse(configJson);
        String appName = AppCenterRepository.str(body.get("app_name"));
        if (appName.isBlank()) {
            appName = AppCenterRepository.str(body.get("appName"));
        }
        if (appName.isBlank()) {
            appName = appId;
        }
        String datasetId = AppCenterRepository.str(config.get("datasetId"));
        if (datasetId.isBlank()) {
            datasetId = "ds_rd_proc_v1";
        }
        if (count != null && count > 0) {
            jt.update("UPDATE BDST_APP SET APP_NAME=?, LAST_UPDATED_DATE=? WHERE APP_ID=?",
                    appName, AppCenterRepository.ts(), appId);
            return;
        }
        jt.update("INSERT INTO BDST_APP (APP_ID, APP_NAME, CATEGORY, APP_TYPE, BIZ_DOMAIN, DATASET_ID, VERSION, "
                        + "STATUS, TEST_PASSED, OWNER, DESCRIPTION, VISITS, CREATION_DATE, LAST_UPDATED_DATE) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                appId, appName, "智慧应用", "dashboard", "研发过程管理域", datasetId, "v1.0",
                "草稿", "0", "配置台", "由应用与页面配置生成的智慧应用页面", 0L,
                AppCenterRepository.ts(), AppCenterRepository.ts());
    }

    public Map<String, Object> test(String appId) {
        repo.ensureInitialized();
        Map<String, Object> config = getPageConfig(appId);
        List<String> checks = new ArrayList<>();
        boolean ok = true;
        if (config == null) {
            checks.add("页面配置不存在");
            ok = false;
        } else {
            Map<String, Object> resultCfg = config.get("result") instanceof Map<?, ?> m
                    ? castMap(m) : new LinkedHashMap<>();
            Object slotsObj = resultCfg.get("slots");
            int slotCount = slotsObj instanceof List<?> list ? list.size() : 0;
            checks.add("结果页区块数量：" + slotCount);
            if (slotCount < 1) {
                checks.add("至少需要 1 个结果区块");
                ok = false;
            }
            Object stepsObj = config.get("steps");
            int stepCount = stepsObj instanceof List<?> list ? list.size() : 0;
            checks.add("引导步骤数量：" + stepCount);
            if (stepCount < 1) {
                checks.add("至少需要 1 个引导步骤");
                ok = false;
            }
            if (slotsObj instanceof List<?> list) {
                for (Object slotObj : list) {
                    if (!(slotObj instanceof Map<?, ?> slot)) {
                        continue;
                    }
                    String componentId = String.valueOf(slot.get("componentId"));
                    String flowId = String.valueOf(slot.get("flowId"));
                    List<Map<String, Object>> component = repo.jdbc().query(
                            "SELECT COUNT(*) AS C FROM BDST_WIDGET_COMPONENT WHERE ID = ? AND STATUS='20'",
                            (rs, i) -> AppCenterRepository.row(rs), componentId);
                    if (component.isEmpty() || ((Number) component.get(0).get("c")).intValue() == 0) {
                        checks.add("组件不存在或未启用：" + componentId);
                        ok = false;
                    }
                    List<Map<String, Object>> flow = repo.jdbc().query(
                            "SELECT COUNT(*) AS C FROM BDST_DATA_FLOW WHERE FLOW_ID = ? AND STATUS='已发布'",
                            (rs, i) -> AppCenterRepository.row(rs), flowId);
                    if (flow.isEmpty() || ((Number) flow.get(0).get("c")).intValue() == 0) {
                        checks.add("数据编排流程未发布：" + flowId);
                        ok = false;
                    }
                }
            }
        }
        repo.jdbc().update("UPDATE BDST_APP SET TEST_PASSED=? WHERE APP_ID=?", ok ? "1" : "0", appId);
        changelog(appId, currentVersion(appId), "运行测试", "配置台", String.join("；", checks), null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("passed", ok);
        out.put("checks", checks);
        out.put("testPassed", ok);
        return out;
    }

    public Map<String, Object> submitReview(String appId) {
        repo.ensureInitialized();
        Map<String, Object> app = appRow(appId);
        if (app == null) {
            throw new IllegalArgumentException("应用不存在：" + appId);
        }
        if (!"1".equals(AppCenterRepository.str(app.get("test_passed")))) {
            throw new IllegalStateException("请先通过运行测试");
        }
        repo.jdbc().update("UPDATE BDST_APP SET STATUS='审核中', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                AppCenterRepository.ts(), appId);
        repo.jdbc().update("UPDATE BDST_APP_PAGE_CONFIG SET STATUS='审核中', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                AppCenterRepository.ts(), appId);
        changelog(appId, currentVersion(appId), "提交审核", "配置台", "提交审核", null);
        return Map.of("app_id", appId, "status", "审核中");
    }

    public Map<String, Object> publish(String appId) {
        repo.ensureInitialized();
        String version = bumpVersion(currentVersion(appId));
        JdbcTemplate jt = repo.jdbc();
        jt.update("UPDATE BDST_APP SET STATUS='已发布', VERSION=?, TEST_PASSED='1', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                version, AppCenterRepository.ts(), appId);
        jt.update("UPDATE BDST_APP_PAGE_CONFIG SET STATUS='已发布', VERSION=?, LAST_UPDATED_DATE=? WHERE APP_ID=?",
                version, AppCenterRepository.ts(), appId);
        Map<String, Object> config = getPageConfig(appId);
        changelog(appId, version, "发布", "配置台", "发布上线", AppCenterRepository.json(config));
        // 配置台发布的页面 = 智慧应用中心左侧菜单新增一项
        if (appId.startsWith("app_pub_")) {
            Map<String, Object> app = appRow(appId);
            ensurePortalMenu(appId, app == null ? appId : AppCenterRepository.str(app.get("app_name")));
        }
        return Map.of("app_id", appId, "status", "已发布", "version", version);
    }

    /** 为配置台发布的页面注册智慧应用中心菜单项 */
    private void ensurePortalMenu(String appId, String appName) {
        try {
            JdbcTemplate jt = repo.jdbc();
            Integer count = jt.queryForObject("SELECT COUNT(*) FROM ts_resource WHERE id = ?", Integer.class, appId);
            if (count != null && count > 0) {
                // 重新发布时恢复菜单显示（此前可能被「停用应用」隐藏）
                jt.update("UPDATE ts_resource SET text=?, resource_name=?, component_path=?, is_hide='0' WHERE id=?",
                        appName, appId, "/BigDataAppCenter/DemoPublishedPage", appId);
            } else {
                Integer seq = jt.queryForObject(
                        "SELECT COALESCE(MAX(sequence),0) + 1 FROM ts_resource WHERE belongto = 'bdac_analysis'",
                        Integer.class);
                jt.update("INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, "
                                + "resource_type, sequence, iconcls, is_hide, is_link, text, grade) "
                                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                        appId, "/BigDataAppCenter/DemoPublishedPage", appId, "bdac_analysis", appId,
                        0, seq == null ? 10 : seq, "Grid", "0", "0", appName, 2);
            }
            // 角色授权：沿用智慧应用门户的授权范围
            List<String> roles = jt.queryForList(
                    "SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'bdac_app_portal'", String.class);
            for (String role : roles) {
                Integer exists = jt.queryForObject("SELECT COUNT(*) FROM ts_role_resource WHERE role_code = ? "
                        + "AND resource_id = ?", Integer.class, role, appId);
                if (exists != null && exists > 0) {
                    continue;
                }
                Integer id = jt.queryForObject("SELECT COALESCE(MAX(id),0) + 1 FROM ts_role_resource", Integer.class);
                jt.update("INSERT INTO ts_role_resource (id, role_code, resource_id) VALUES (?,?,?)", id, role, appId);
            }
            // 用户授权：沿用智慧应用门户的授权范围
            List<String> users = jt.queryForList(
                    "SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'bdac_app_portal'", String.class);
            for (String user : users) {
                Integer exists = jt.queryForObject("SELECT COUNT(*) FROM ts_user_resource WHERE user_id = ? "
                        + "AND resource_id = ?", Integer.class, user, appId);
                if (exists != null && exists > 0) {
                    continue;
                }
                Integer id = jt.queryForObject(
                        "SELECT COALESCE(MAX(user_resource_id),0) + 1 FROM ts_user_resource", Integer.class);
                jt.update("INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id) VALUES (?,?,?)",
                        id, user, appId);
            }
        } catch (Exception e) {
            // 菜单注册失败不影响页面发布
        }
    }

    public Map<String, Object> rollback(String appId) {
        repo.ensureInitialized();
        String version = dropVersion(currentVersion(appId));
        JdbcTemplate jt = repo.jdbc();
        jt.update("UPDATE BDST_APP SET VERSION=?, STATUS='已发布', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                version, AppCenterRepository.ts(), appId);
        jt.update("UPDATE BDST_APP_PAGE_CONFIG SET VERSION=?, STATUS='已发布', LAST_UPDATED_DATE=? WHERE APP_ID=?",
                version, AppCenterRepository.ts(), appId);
        changelog(appId, version, "版本回退", "配置台", "回退到 " + version, null);
        return Map.of("app_id", appId, "status", "已发布", "version", version);
    }

    public Map<String, Object> updateStatus(String appId, String status) {
        repo.ensureInitialized();
        JdbcTemplate jt = repo.jdbc();
        jt.update("UPDATE BDST_APP SET STATUS=?, LAST_UPDATED_DATE=? WHERE APP_ID=?",
                status, AppCenterRepository.ts(), appId);
        // 配置台发布的页面：停用后从智慧应用中心菜单隐藏，重新启用时恢复显示
        if (appId.startsWith("app_pub_")) {
            jt.update("UPDATE ts_resource SET is_hide=? WHERE id=?",
                    "已停用".equals(status) ? "1" : "0", appId);
        }
        changelog(appId, currentVersion(appId), status, "配置台", "应用状态变更为 " + status, null);
        return Map.of("app_id", appId, "status", status);
    }

    public Map<String, Object> analyze(String appId, Map<String, Object> params) {
        repo.ensureInitialized();
        Map<String, Object> config = getPageConfig(appId);
        if (config == null) {
            throw new IllegalArgumentException("应用页面配置不存在：" + appId);
        }
        Map<String, Object> resultCfg = config.get("result") instanceof Map<?, ?> m
                ? castMap(m) : new LinkedHashMap<>();
        Object slotsObj = resultCfg.get("slots");
        List<?> slots = slotsObj instanceof List<?> list ? list : List.of();
        Map<String, Object> outputs = new LinkedHashMap<>();
        for (Object slotObj : slots) {
            if (!(slotObj instanceof Map<?, ?> slot)) {
                continue;
            }
            String slotKey = AppCenterRepository.str(slot.get("slotKey"));
            String flowId = AppCenterRepository.str(slot.get("flowId"));
            if (flowId.isBlank()) {
                continue;
            }
            try {
                Map<String, Object> run = dataFlowService.execute(flowId, params);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("slotKey", slotKey);
                item.put("componentId", slot.get("componentId"));
                item.put("runId", run.get("run_id"));
                item.put("result", run.get("result"));
                outputs.put(slotKey, item);
            } catch (Exception e) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("slotKey", slotKey);
                item.put("componentId", slot.get("componentId"));
                item.put("error", e.getMessage());
                outputs.put(slotKey, item);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobNo", "JOB-" + System.currentTimeMillis());
        out.put("appId", appId);
        out.put("slotResults", outputs);
        out.put("finishedAt", AppCenterRepository.ts().toString());
        return out;
    }

    public List<Map<String, Object>> changelogList(String appId) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT ID, APP_ID, VERSION, ACTION_TEXT, OPERATOR, NOTE, CREATED_AT "
                        + "FROM BDST_APP_CHANGELOG WHERE APP_ID = ? ORDER BY CREATED_AT DESC",
                (rs, i) -> AppCenterRepository.row(rs), appId);
        rows.forEach(r -> r.put("action", r.get("action_text")));
        return rows;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    private Map<String, Object> appRow(String appId) {
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_APP WHERE APP_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), appId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private String currentVersion(String appId) {
        Map<String, Object> app = appRow(appId);
        return app == null ? "v1.0" : AppCenterRepository.str(app.get("version"));
    }

    private void changelog(String appId, String version, String action, String operator, String note, String snapshot) {
        try {
            repo.jdbc().update("INSERT INTO BDST_APP_CHANGELOG (ID, APP_ID, VERSION, ACTION_TEXT, OPERATOR, NOTE, "
                            + "SNAPSHOT_JSON, CREATED_AT) VALUES (?,?,?,?,?,?,?,?)",
                    "CHG-" + System.currentTimeMillis() + "-" + Math.abs(appId.hashCode() % 1000),
                    appId, version, action, operator, note, snapshot, AppCenterRepository.ts());
        } catch (Exception ignored) {
        }
    }

    private String bumpVersion(String version) {
        try {
            double value = Double.parseDouble(version.replace("v", ""));
            return String.format("v%.1f", Math.round((value + 0.1) * 10) / 10.0);
        } catch (Exception e) {
            return "v1.1";
        }
    }

    private String dropVersion(String version) {
        try {
            double value = Double.parseDouble(version.replace("v", ""));
            double next = Math.max(1.0, Math.round((value - 0.1) * 10) / 10.0);
            return String.format("v%.1f", next);
        } catch (Exception e) {
            return "v1.0";
        }
    }
}
