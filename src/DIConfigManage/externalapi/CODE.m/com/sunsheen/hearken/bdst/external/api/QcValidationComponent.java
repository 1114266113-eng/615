package com.sunsheen.hearken.bdst.external.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.gather.component.ElasticsearchStructuredGatherDataComponent;
import com.sunsheen.hearken.hkbdst.gather.component.Neo4jStructuredGatherDataComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据质量控制校验引擎（仅作用于结构化数据录入接口 StructuredDataPush.json）
 * 规则模型与前端"数据入库设置"对齐，采用"规则组"：
 *   - 一个规则组含多个字段，required(组合必填)/unique(组合判重)作用于整个字段组合
 *   - 组内字段通过 connector(and/or) 连接，每个字段可配置独立 regex
 * 规则组存于 bdst_qc_rule_group，字段级规则存于 bdst_qc_rule（rule_type='regex'）。
 * 校验流程：读取规则 -> 组合必填/字段正则（应用层）-> 组合判重（按目标库类型）-> 返回通过行与失败行。
 */
@Service("QcValidationComponent")
@Slf4j
public class QcValidationComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addConfigById;

    @Autowired
    @Qualifier("Neo4jStructuredGatherDataComponent")
    Neo4jStructuredGatherDataComponent neo4jGather;

    @Autowired
    @Qualifier("ElasticsearchStructuredGatherDataComponent")
    ElasticsearchStructuredGatherDataComponent esGather;

    /** 规则组内部模型 */
    private static class QcFieldRule {
        String fieldName;
        String connector; // and/or
        String regex;
        QcFieldRule(String fieldName, String connector, String regex) {
            this.fieldName = fieldName;
            this.connector = connector;
            this.regex = regex;
        }
    }

    private static class QcRuleGroup {
        String groupId;
        boolean required;
        boolean unique;
        List<QcFieldRule> fields = new ArrayList<>();
    }

    /** 校验结果 */
    public static class QcValidationResult {
        private List<Map<String, Object>> passRows;
        private List<Map<String, Object>> failRows;
        private Map<Integer, List<String>> failReasons;

        public QcValidationResult() {
            this.passRows = new ArrayList<>();
            this.failRows = new ArrayList<>();
            this.failReasons = new HashMap<>();
        }

        public List<Map<String, Object>> getPassRows() {
            return passRows;
        }

        public void setPassRows(List<Map<String, Object>> passRows) {
            this.passRows = passRows;
        }

        public List<Map<String, Object>> getFailRows() {
            return failRows;
        }

        public Map<Integer, List<String>> getFailReasons() {
            return failReasons;
        }
    }

    /**
     * 执行质量控制校验
     */
    public QcValidationResult validate(String rescatalogId, String targetConnectId, String tableCode,
                                       String targetType, List<Map<String, Object>> rows) {
        QcValidationResult result = new QcValidationResult();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        // 1. 读取规则组 + 字段规则
        List<QcRuleGroup> groups = loadRuleGroups(rescatalogId);
        if (groups == null || groups.isEmpty()) {
            result.getPassRows().addAll(rows);
            return result;
        }

        // 2. 逐行执行组合必填 + 字段正则（应用层校验）
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            List<String> reasons = new ArrayList<>();
            for (QcRuleGroup group : groups) {
                // 组合必填：组内所有字段非空
                if (group.required) {
                    for (QcFieldRule fr : group.fields) {
                        Object value = row.get(fr.fieldName);
                        if (value == null || value.toString().trim().isEmpty()) {
                            reasons.add("字段[" + fr.fieldName + "]必填");
                        }
                    }
                }
                // 字段正则：逐字段校验（and/or 逻辑简化为逐字段，全部匹配）
                for (QcFieldRule fr : group.fields) {
                    if (fr.regex == null || fr.regex.isEmpty()) {
                        continue;
                    }
                    Object value = row.get(fr.fieldName);
                    if (value == null || value.toString().trim().isEmpty()) {
                        continue; // 空值由必填规则决定；非必填字段为空跳过正则
                    }
                    if (!matchesRegex(fr.regex, value.toString())) {
                        reasons.add("字段[" + fr.fieldName + "]格式不正确");
                    }
                }
            }
            if (!reasons.isEmpty()) {
                result.getFailRows().add(row);
                result.getFailReasons().put(i, reasons);
            } else {
                result.getPassRows().add(row);
            }
        }

        // 3. 组合判重校验（按目标库类型）
        List<QcRuleGroup> uniqueGroups = new ArrayList<>();
        for (QcRuleGroup g : groups) {
            if (g.unique && !g.fields.isEmpty()) {
                uniqueGroups.add(g);
            }
        }
        if (!uniqueGroups.isEmpty()) {
            QcValidationResult dupResult = validateUnique(targetConnectId, tableCode, targetType,
                    uniqueGroups, result.getPassRows());
            result.setPassRows(dupResult.getPassRows());
            result.getFailRows().addAll(dupResult.getFailRows());
            for (Map.Entry<Integer, List<String>> entry : dupResult.getFailReasons().entrySet()) {
                result.getFailReasons().put(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    /**
     * 加载规则组模型（组表 + 字段规则表）
     */
    private List<QcRuleGroup> loadRuleGroups(String rescatalogId) {
        List<Map<String, Object>> groupRows = queryQcRuleGroups(rescatalogId);
        List<Map<String, Object>> ruleRows = queryQcRules(rescatalogId);
        if (groupRows == null || groupRows.isEmpty()) {
            // 无组记录但有字段规则（旧格式兼容）
            if (ruleRows == null || ruleRows.isEmpty()) {
                return new ArrayList<>();
            }
            return buildLegacyGroups(ruleRows);
        }
        Map<String, QcRuleGroup> groupMap = new HashMap<>();
        for (Map<String, Object> g : groupRows) {
            String gid = str(g.get("rule_group_id"));
            if (gid.isEmpty()) {
                continue;
            }
            QcRuleGroup group = new QcRuleGroup();
            group.groupId = gid;
            group.required = "1".equals(str(g.get("required")));
            group.unique = "1".equals(str(g.get("unique_flag")));
            groupMap.put(gid, group);
        }
        if (ruleRows != null) {
            for (Map<String, Object> rule : ruleRows) {
                String gid = str(rule.get("rule_group_id"));
                QcRuleGroup group = groupMap.get(gid);
                if (group == null) {
                    continue;
                }
                String fieldName = str(rule.get("field_name"));
                if (fieldName.isEmpty()) {
                    continue;
                }
                group.fields.add(new QcFieldRule(fieldName,
                        str(rule.get("connector")),
                        rule.get("rule_value") == null ? null : rule.get("rule_value").toString()));
            }
        }
        List<QcRuleGroup> result = new ArrayList<>();
        for (QcRuleGroup g : groupMap.values()) {
            if (!g.fields.isEmpty()) {
                result.add(g);
            }
        }
        return result;
    }

    /**
     * 旧格式兼容：无规则组记录时，按字段规则构建（每字段一个独立组）
     */
    private List<QcRuleGroup> buildLegacyGroups(List<Map<String, Object>> ruleRows) {
        List<QcRuleGroup> result = new ArrayList<>();
        for (Map<String, Object> rule : ruleRows) {
            String fieldName = str(rule.get("field_name"));
            if (fieldName.isEmpty()) {
                continue;
            }
            String ruleType = str(rule.get("rule_type"));
            QcRuleGroup group = new QcRuleGroup();
            group.groupId = ruleType + "_" + fieldName;
            group.required = "required".equals(ruleType);
            group.unique = "unique".equals(ruleType);
            QcFieldRule fr = new QcFieldRule(fieldName,
                    str(rule.get("connector")),
                    rule.get("rule_value") == null ? null : rule.get("rule_value").toString());
            group.fields.add(fr);
            result.add(group);
        }
        return result;
    }

    /**
     * 组合判重：对每个 unique 规则组，按组内字段集合在目标库查重。
     * 校验维度：批次内自重复 + 目标库历史数据重复。
     */
    private QcValidationResult validateUnique(String targetConnectId, String tableCode, String targetType,
                                              List<QcRuleGroup> uniqueGroups, List<Map<String, Object>> rows) {
        QcValidationResult result = new QcValidationResult();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        String lowerType = targetType == null ? "" : targetType.toLowerCase();
        // 批次内自重复检查
        List<Map<String, Object>> pendingRows = new ArrayList<>();
        List<Integer> pendingIndexes = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            String key = buildCombinedKey(row, uniqueGroups);
            if (key != null && !seenKeys.add(key)) {
                result.getFailRows().add(row);
                result.getFailReasons().put(i, List.of("字段组合在本次推送中重复"));
                continue;
            }
            pendingRows.add(row);
            pendingIndexes.add(i);
        }
        // 目标库历史重复
        if (isRelationalDb(lowerType)) {
            validateUniqueRelational(targetConnectId, tableCode, lowerType, uniqueGroups, pendingRows, pendingIndexes, result);
        } else if ("neo4j".equals(lowerType)) {
            validateUniqueNeo4j(targetConnectId, tableCode, uniqueGroups, pendingRows, pendingIndexes, result);
        } else if ("elasticsearch".equals(lowerType)) {
            validateUniqueEs(targetConnectId, tableCode, uniqueGroups, pendingRows, pendingIndexes, result);
        } else {
            for (Map<String, Object> row : pendingRows) {
                result.getPassRows().add(row);
            }
        }
        return result;
    }

    /**
     * 关系型数据库判重：对每个 unique 规则组执行 COUNT 查询
     */
    private void validateUniqueRelational(String targetConnectId, String tableCode, String databaseType,
                                          List<QcRuleGroup> uniqueGroups, List<Map<String, Object>> rows,
                                          List<Integer> indexes, QcValidationResult result) {
        try {
            addConfigById.run(targetConnectId);
        } catch (Exception e) {
            log.error("判重前注册数据源失败", e);
            for (Map<String, Object> row : rows) {
                result.getPassRows().add(row);
            }
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcRuleGroup group : uniqueGroups) {
                List<String> fields = new ArrayList<>();
                for (QcFieldRule fr : group.fields) {
                    fields.add(fr.fieldName);
                }
                try {
                    if (existsInRelational(targetConnectId, tableCode, databaseType, fields, row)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段组合[" + String.join(",", fields) + "]已在目标库中重复"));
                        duplicated = true;
                        break;
                    }
                } catch (Exception e) {
                    log.warn("判重查询失败: {}", e.getMessage());
                }
            }
            if (!duplicated) {
                result.getPassRows().add(row);
            }
        }
    }

    /**
     * Neo4j 判重
     */
    private void validateUniqueNeo4j(String targetConnectId, String label, List<QcRuleGroup> uniqueGroups,
                                     List<Map<String, Object>> rows, List<Integer> indexes, QcValidationResult result) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcRuleGroup group : uniqueGroups) {
                List<String> fields = new ArrayList<>();
                for (QcFieldRule fr : group.fields) {
                    fields.add(fr.fieldName);
                }
                try {
                    if (existsInNeo4j(targetConnectId, label, fields, row)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段组合[" + String.join(",", fields) + "]已在目标库中重复"));
                        duplicated = true;
                        break;
                    }
                } catch (Exception e) {
                    log.warn("Neo4j判重查询失败: {}", e.getMessage());
                }
            }
            if (!duplicated) {
                result.getPassRows().add(row);
            }
        }
    }

    /**
     * ES 判重
     */
    private void validateUniqueEs(String targetConnectId, String indexName, List<QcRuleGroup> uniqueGroups,
                                  List<Map<String, Object>> rows, List<Integer> indexes, QcValidationResult result) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcRuleGroup group : uniqueGroups) {
                List<String> fields = new ArrayList<>();
                for (QcFieldRule fr : group.fields) {
                    fields.add(fr.fieldName);
                }
                try {
                    if (existsInEs(targetConnectId, indexName, fields, row)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段组合[" + String.join(",", fields) + "]已在目标库中重复"));
                        duplicated = true;
                        break;
                    }
                } catch (Exception e) {
                    log.warn("ES判重查询失败: {}", e.getMessage());
                }
            }
            if (!duplicated) {
                result.getPassRows().add(row);
            }
        }
    }

    private boolean existsInRelational(String targetConnectId, String tableCode, String databaseType,
                                       List<String> uniqueFields, Map<String, Object> row) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS cnt FROM ")
                .append(quote(tableCode, databaseType));
        List<String> conds = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("persistenceUnit", targetConnectId);
        for (String field : uniqueFields) {
            Object value = row.get(field);
            conds.add(quote(field, databaseType) + " = :" + field);
            param.put(field, value);
        }
        sql.append(" WHERE ").append(String.join(" AND ", conds));
        param.put("sql", sql.toString());
        param.put("dataId", "selectTableColumns.sql");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return firstCount(list) > 0;
        }
        return false;
    }

    private boolean existsInNeo4j(String targetConnectId, String label, List<String> uniqueFields,
                                  Map<String, Object> row) throws Exception {
        // 复用 Neo4j 构件的 Driver 与参数化 Cypher 判重（不走 queryDataForList 数据源）
        long cnt = neo4jGather.countByFields(targetConnectId, label, uniqueFields, row);
        return cnt > 0;
    }

    private boolean existsInEs(String targetConnectId, String indexName, List<String> uniqueFields,
                               Map<String, Object> row) throws Exception {
        StringBuilder must = new StringBuilder();
        for (int i = 0; i < uniqueFields.size(); i++) {
            String field = uniqueFields.get(i);
            Object value = row.get(field);
            if (i > 0) {
                must.append(",");
            }
            // 用 match_phrase 做短语精确匹配，避免 text 字段 term 分词导致判重失效
            must.append("{\"match_phrase\":{\"").append(escapeJson(field)).append("\":")
                    .append(toJsonValue(value)).append("}}");
        }
        String dsl = "{\"query\":{\"bool\":{\"must\":[" + must + "]}},\"size\":1}";
        List<Map<String, Object>> list = esGather.queryByDsl(targetConnectId, indexName, dsl);
        return list != null && !list.isEmpty();
    }

    // ==================== 工具方法 ====================

    private String buildCombinedKey(Map<String, Object> row, List<QcRuleGroup> uniqueGroups) {
        StringBuilder sb = new StringBuilder();
        for (QcRuleGroup group : uniqueGroups) {
            sb.append("[");
            for (QcFieldRule fr : group.fields) {
                Object v = row.get(fr.fieldName);
                sb.append(fr.fieldName).append('=').append(v == null ? "<null>" : v).append(',');
            }
            sb.append("]");
        }
        return sb.toString();
    }

    private String buildCypherConditions(List<String> fields, Map<String, Object> row, String alias) {
        List<String> conds = new ArrayList<>();
        for (String f : fields) {
            Object v = row.get(f);
            String val = v == null ? "" : v.toString();
            conds.add(alias + "." + f + " = '" + escapeCypher(val) + "'");
        }
        return String.join(" AND ", conds);
    }

    private String safeLabel(String label) {
        return label == null ? "" : label.replaceAll("[^\\w\\u4e00-\\u9fa5]", "");
    }

    private boolean matchesRegex(String regex, String value) {
        try {
            return Pattern.compile(regex).matcher(value).matches();
        } catch (PatternSyntaxException e) {
            log.warn("正则表达式不合法: {}，跳过该校验", regex);
            return true;
        }
    }

    private List<Map<String, Object>> queryQcRuleGroups(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectQcRuleGroups");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    private List<Map<String, Object>> queryQcRules(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectQcRules");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    private String quote(String name, String databaseType) {
        if ("mysql".equals(databaseType)) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    private String escapeCypher(String v) {
        return v == null ? "" : v.replace("'", "\\'");
    }

    private String escapeJson(String v) {
        return v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String toJsonValue(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v.toString();
        }
        return "\"" + escapeJson(v.toString()) + "\"";
    }

    private int firstCount(List<Map<String, Object>> list) {
        for (Map<String, Object> row : list) {
            for (Object v : row.values()) {
                if (v instanceof Number) {
                    return ((Number) v).intValue();
                }
            }
        }
        return 0;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
