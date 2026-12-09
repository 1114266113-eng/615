package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 分析结果组件库：组件注册表查询、契约详情、装配次数反查。
 */
@Service
public class ComponentCatalogService {

    @Autowired
    private AppCenterRepository repo;

    public List<Map<String, Object>> list(String keyword, String category, String domain, String chartType) {
        repo.ensureInitialized();
        StringBuilder sql = new StringBuilder("SELECT * FROM BDST_WIDGET_COMPONENT WHERE STATUS = '20'");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(ID) LIKE ? OR LOWER(NAME) LIKE ? OR LOWER(DESCRIPTION) LIKE ?)");
            String like = "%" + keyword.toLowerCase() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND CATEGORY = ?");
            args.add(category);
        }
        if (domain != null && !domain.isBlank()) {
            sql.append(" AND BIZ_DOMAIN = ?");
            args.add(domain);
        }
        sql.append(" ORDER BY SORT_NO");
        List<Map<String, Object>> rows = repo.jdbc().query(sql.toString(),
                (rs, i) -> AppCenterRepository.row(rs), args.toArray());
        Map<String, Integer> usage = usageCounts();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String id = AppCenterRepository.str(row.get("id"));
            if (chartType != null && !chartType.isBlank()) {
                List<?> charts = parseList(AppCenterRepository.str(row.get("chart_options_json")));
                if (!charts.contains(chartType)) {
                    continue;
                }
            }
            Map<String, Object> item = normalize(row);
            item.put("usage_count", usage.getOrDefault(id, 0));
            result.add(item);
        }
        return result;
    }

    public Map<String, Object> get(String id) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_WIDGET_COMPONENT WHERE ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), id);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> item = normalize(rows.get(0));
        item.put("usage_count", usageCounts().getOrDefault(id, 0));
        return item;
    }

    public Map<String, Object> dictionaries() {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_WIDGET_COMPONENT WHERE STATUS='20'",
                (rs, i) -> AppCenterRepository.row(rs));
        List<String> categories = new ArrayList<>();
        List<String> domains = new ArrayList<>();
        List<String> charts = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            addIfAbsent(categories, AppCenterRepository.str(row.get("category")));
            addIfAbsent(domains, AppCenterRepository.str(row.get("domain")));
            for (Object c : parseList(AppCenterRepository.str(row.get("chart_options_json")))) {
                addIfAbsent(charts, String.valueOf(c));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("categories", categories);
        out.put("domains", domains);
        out.put("chartTypes", charts);
        return out;
    }

    public Map<String, Object> usages(String id) {
        repo.ensureInitialized();
        List<Map<String, Object>> apps = repo.jdbc().query("SELECT APP_ID, APP_NAME, CONFIG_JSON FROM BDST_APP_PAGE_CONFIG",
                (rs, i) -> AppCenterRepository.row(rs));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> app : apps) {
            Map<String, Object> config = AppCenterRepository.parse(AppCenterRepository.str(app.get("config_json")));
            Map<String, Object> resultCfg = config.get("result") instanceof Map<?, ?> m
                    ? castMap(m) : new LinkedHashMap<>();
            Object slots = resultCfg.get("slots");
            if (!(slots instanceof List<?> slotList)) {
                continue;
            }
            for (Object slotObj : slotList) {
                if (!(slotObj instanceof Map<?, ?> slot)) {
                    continue;
                }
                if (id.equals(String.valueOf(slot.get("componentId")))) {
                    Map<String, Object> usage = new LinkedHashMap<>();
                    usage.put("app_id", app.get("app_id"));
                    usage.put("app_name", app.get("app_name"));
                    usage.put("slot_key", slot.get("slotKey"));
                    usage.put("slot_label", slot.get("slotLabel"));
                    list.add(usage);
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("component_id", id);
        out.put("count", list.size());
        out.put("usages", list);
        return out;
    }

    private Map<String, Integer> usageCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        List<Map<String, Object>> apps = repo.jdbc().query("SELECT CONFIG_JSON FROM BDST_APP_PAGE_CONFIG",
                (rs, i) -> AppCenterRepository.row(rs));
        for (Map<String, Object> app : apps) {
            Map<String, Object> config = AppCenterRepository.parse(AppCenterRepository.str(app.get("config_json")));
            Map<String, Object> resultCfg = config.get("result") instanceof Map<?, ?> m
                    ? castMap(m) : new LinkedHashMap<>();
            Object slots = resultCfg.get("slots");
            if (!(slots instanceof List<?> slotList)) {
                continue;
            }
            for (Object slotObj : slotList) {
                if (slotObj instanceof Map<?, ?> slot) {
                    String cid = String.valueOf(slot.get("componentId"));
                    counts.merge(cid, 1, Integer::sum);
                }
            }
        }
        return counts;
    }

    private Map<String, Object> normalize(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", row.get("id"));
        item.put("name", row.get("name"));
        item.put("category", row.get("category"));
        item.put("domain", row.get("biz_domain"));
        item.put("defaultDatasetId", row.get("default_dataset_id"));
        item.put("defaultMetadata", parseList(AppCenterRepository.str(row.get("default_metadata_json"))));
        item.put("requiredFields", parseList(AppCenterRepository.str(row.get("required_fields_json"))));
        item.put("chartOptions", parseList(AppCenterRepository.str(row.get("chart_options_json"))));
        item.put("defaultChartType", row.get("default_chart_type"));
        item.put("renderMode", row.get("render_mode"));
        item.put("apiPath", row.get("api_path"));
        item.put("desc", row.get("description"));
        item.put("status", row.get("status"));
        return item;
    }

    private List<?> parseList(String json) {
        try {
            return AppCenterRepository.MAPPER.readValue(json == null ? "[]" : json, List.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    private void addIfAbsent(List<String> list, String value) {
        if (value != null && !value.isBlank() && !list.contains(value)) {
            list.add(value);
        }
    }
}
