package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 智慧应用定时配置：保存到 BDST_APP_SCHEDULE，支持周期、cron、有效时段、并发策略、超时重试等参数。
 */
@Service
public class AppScheduleService {

    @Autowired
    private AppCenterRepository repo;

    /** 查询应用的定时配置，没有配置时返回 enabled=false 的默认值 */
    public Map<String, Object> get(String appId) {
        repo.ensureInitialized();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("app_id", appId);
        result.put("enabled", false);
        if (appId == null || appId.isBlank()) {
            return result;
        }
        List<Map<String, Object>> rows = repo.jdbc().queryForList(
                "SELECT * FROM BDST_APP_SCHEDULE WHERE APP_ID = ?", appId.trim());
        if (rows.isEmpty()) {
            return result;
        }
        Map<String, Object> row = rows.get(0);
        result.put("enabled", "1".equals(AppCenterRepository.str(row.get("ENABLED"))));
        result.put("task_name", AppCenterRepository.str(row.get("TASK_NAME")));
        result.put("cycle", AppCenterRepository.str(row.get("CYCLE")));
        result.put("cron", AppCenterRepository.str(row.get("CRON")));
        result.put("start_date", AppCenterRepository.str(row.get("START_DATE")));
        result.put("end_date", AppCenterRepository.str(row.get("END_DATE")));
        result.put("concurrency", AppCenterRepository.str(row.get("CONCURRENCY")));
        result.put("timeout_min", row.get("TIMEOUT_MIN") == null ? null : ((Number) row.get("TIMEOUT_MIN")).intValue());
        result.put("retry_count", row.get("RETRY_COUNT") == null ? null : ((Number) row.get("RETRY_COUNT")).intValue());
        result.put("notify_email", AppCenterRepository.str(row.get("NOTIFY_EMAIL")));
        result.put("remark", AppCenterRepository.str(row.get("REMARK")));
        return result;
    }

    /** 保存（或更新）应用的定时配置 */
    public Map<String, Object> save(Map<String, Object> body) {
        repo.ensureInitialized();
        String appId = str(body, "app_id");
        if (appId.isEmpty()) {
            throw new IllegalArgumentException("app_id 不能为空");
        }
        boolean enabled = body != null && Boolean.TRUE.equals(body.get("enabled"));
        String taskName = str(body, "taskName");
        String cycle = str(body, "cycle");
        String cron = str(body, "cron");
        String startDate = str(body, "startDate");
        String endDate = str(body, "endDate");
        String concurrency = str(body, "concurrency");
        String notifyEmail = str(body, "notifyEmail");
        String remark = str(body, "remark");
        Integer timeoutMin = intVal(body, "timeoutMin");
        Integer retryCount = intVal(body, "retryCount");

        JdbcTemplate jt = repo.jdbc();
        int updated = jt.update(
                "UPDATE BDST_APP_SCHEDULE SET TASK_NAME=?, ENABLED=?, CYCLE=?, CRON=?, START_DATE=?, END_DATE=?, "
                        + "CONCURRENCY=?, TIMEOUT_MIN=?, RETRY_COUNT=?, NOTIFY_EMAIL=?, REMARK=?, LAST_UPDATED_DATE=? "
                        + "WHERE APP_ID=?",
                taskName, enabled ? "1" : "0", cycle, cron, startDate, endDate, concurrency,
                timeoutMin, retryCount, notifyEmail, remark, AppCenterRepository.ts(), appId);
        if (updated == 0) {
            jt.update("INSERT INTO BDST_APP_SCHEDULE (APP_ID, TASK_NAME, ENABLED, CYCLE, CRON, START_DATE, "
                            + "END_DATE, CONCURRENCY, TIMEOUT_MIN, RETRY_COUNT, NOTIFY_EMAIL, REMARK, LAST_UPDATED_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    appId, taskName, enabled ? "1" : "0", cycle, cron, startDate, endDate, concurrency,
                    timeoutMin, retryCount, notifyEmail, remark, AppCenterRepository.ts());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("app_id", appId);
        result.put("enabled", enabled);
        return result;
    }

    private String str(Map<String, Object> body, String key) {
        if (body == null) {
            return "";
        }
        Object value = body.get(key);
        return value == null ? "" : value.toString().trim();
    }

    private Integer intVal(Map<String, Object> body, String key) {
        if (body == null) {
            return null;
        }
        Object value = body.get(key);
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
