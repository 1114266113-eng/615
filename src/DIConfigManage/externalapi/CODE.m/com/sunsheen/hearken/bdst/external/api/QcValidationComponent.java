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
 * 规则模型为「字段级」，与前端"数据入库设置"对齐：
 *   - 每条字段规则自带 required(必填) / unique(单字段判重) / regex(正则)
 *   - 无 connector，字段的所有规则同时满足（AND）才通过
 * 规则存于 bdst_qc_rule（规则组表 bdst_qc_rule_group 已废弃）。
 * 校验流程：读取字段规则 -> 字段必填/正则（应用层）-> 单字段判重（按目标库类型）-> 返回通过行与失败行。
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

    /** 字段级规则模型 */
    private static class QcFieldRule {
        String fieldName;
        boolean required; // 字段级必填
        boolean unique;   // 字段级判重（单字段唯一）
        String regex;

        QcFieldRule(String fieldName, boolean required, boolean unique, String regex) {
            this.fieldName = fieldName;
            this.required = required;
            this.unique = unique;
            this.regex = regex;
        }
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
        // 1. 读取字段级规则
        List<QcFieldRule> fieldRules = loadFieldRules(rescatalogId);
        if (fieldRules.isEmpty()) {
            result.getPassRows().addAll(rows);
            return result;
        }

        // 2. 逐行执行字段必填 + 字段正则（应用层校验，全部 AND：所有规则都要满足）
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            List<String> reasons = new ArrayList<>();
            for (QcFieldRule fr : fieldRules) {
                Object value = row.get(fr.fieldName);
                // 字段级必填
                if (fr.required) {
                    if (value == null || value.toString().trim().isEmpty()) {
                        reasons.add("字段[" + fr.fieldName + "]必填");
                    }
                }
                // 字段正则：空值由必填规则决定；非必填字段为空跳过正则
                if (fr.regex != null && !fr.regex.isEmpty()) {
                    if (value == null || value.toString().trim().isEmpty()) {
                        continue;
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

        // 3. 单字段判重校验（按目标库类型）
        List<QcFieldRule> uniqueFields = new ArrayList<>();
        for (QcFieldRule fr : fieldRules) {
            if (fr.unique) {
                uniqueFields.add(fr);
            }
        }
        if (!uniqueFields.isEmpty()) {
            QcValidationResult dupResult = validateUnique(targetConnectId, tableCode, targetType,
                    uniqueFields, result.getPassRows());
            result.setPassRows(dupResult.getPassRows());
            result.getFailRows().addAll(dupResult.getFailRows());
            for (Map.Entry<Integer, List<String>> entry : dupResult.getFailReasons().entrySet()) {
                result.getFailReasons().put(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    /**
     * 加载字段级规则模型（仅字段规则表，规则组已废弃）
     */
    private List<QcFieldRule> loadFieldRules(String rescatalogId) {
        List<QcFieldRule> result = new ArrayList<>();
        List<Map<String, Object>> ruleRows = queryQcRules(rescatalogId);
        if (ruleRows == null) {
            return result;
        }
        for (Map<String, Object> rule : ruleRows) {
            String fieldName = str(rule.get("field_name"));
            if (fieldName.isEmpty()) {
                continue;
            }
            boolean required = "1".equals(str(rule.get("required")));
            boolean unique = "1".equals(str(rule.get("unique_flag")));
            String regex = rule.get("rule_value") == null ? null : rule.get("rule_value").toString();
            result.add(new QcFieldRule(fieldName, required, unique, regex));
        }
        return result;
    }

    /**
     * 单字段判重：对每个标记 unique 的字段，在目标库单独查重。
     * 校验维度：批次内自重复 + 目标库历史数据重复。
     */
    private QcValidationResult validateUnique(String targetConnectId, String tableCode, String targetType,
                                              List<QcFieldRule> uniqueFields, List<Map<String, Object>> rows) {
        QcValidationResult result = new QcValidationResult();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        String lowerType = targetType == null ? "" : targetType.toLowerCase();
        // 批次内自重复检查（逐单字段）。key 集合为本次调用局部持有，避免并发串扰
        Set<String> batchSeenKeys = new HashSet<>();
        List<Map<String, Object>> pendingRows = new ArrayList<>();
        List<Integer> pendingIndexes = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean dup = false;
            for (QcFieldRule fr : uniqueFields) {
                Object value = row.get(fr.fieldName);
                if (value == null || value.toString().trim().isEmpty()) {
                    continue;
                }
                String key = fr.fieldName + "=" + value;
                if (!batchSeenKeys.add(key)) {
                    result.getFailRows().add(row);
                    result.getFailReasons().put(i, List.of("字段[" + fr.fieldName + "]在本次推送中重复"));
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                pendingRows.add(row);
                pendingIndexes.add(i);
            }
        }
        // 目标库历史重复
        if (isRelationalDb(lowerType)) {
            validateUniqueRelational(targetConnectId, tableCode, lowerType, uniqueFields, pendingRows, pendingIndexes, result);
        } else if ("neo4j".equals(lowerType)) {
            validateUniqueNeo4j(targetConnectId, tableCode, uniqueFields, pendingRows, pendingIndexes, result);
        } else if ("elasticsearch".equals(lowerType)) {
            validateUniqueEs(targetConnectId, tableCode, uniqueFields, pendingRows, pendingIndexes, result);
        } else {
            result.getPassRows().addAll(pendingRows);
        }
        return result;
    }

    /**
     * 关系型数据库单字段判重：对每个 unique 字段执行 COUNT 查询
     */
    private void validateUniqueRelational(String targetConnectId, String tableCode, String databaseType,
                                          List<QcFieldRule> uniqueFields, List<Map<String, Object>> rows,
                                          List<Integer> indexes, QcValidationResult result) {
        try {
            addConfigById.run(targetConnectId);
        } catch (Exception e) {
            log.error("判重前注册数据源失败", e);
            result.getPassRows().addAll(rows);
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcFieldRule fr : uniqueFields) {
                Object value = row.get(fr.fieldName);
                if (value == null || value.toString().trim().isEmpty()) {
                    continue;
                }
                try {
                    if (existsInRelational(targetConnectId, tableCode, databaseType, fr.fieldName, value)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段[" + fr.fieldName + "]已在目标库中重复"));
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
     * Neo4j 单字段判重
     */
    private void validateUniqueNeo4j(String targetConnectId, String label, List<QcFieldRule> uniqueFields,
                                     List<Map<String, Object>> rows, List<Integer> indexes, QcValidationResult result) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcFieldRule fr : uniqueFields) {
                Object value = row.get(fr.fieldName);
                if (value == null || value.toString().trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> single = new ArrayList<>();
                    single.add(fr.fieldName);
                    if (existsInNeo4j(targetConnectId, label, single, row)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段[" + fr.fieldName + "]已在目标库中重复"));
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
     * ES 单字段判重
     */
    private void validateUniqueEs(String targetConnectId, String indexName, List<QcFieldRule> uniqueFields,
                                  List<Map<String, Object>> rows, List<Integer> indexes, QcValidationResult result) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            boolean duplicated = false;
            for (QcFieldRule fr : uniqueFields) {
                Object value = row.get(fr.fieldName);
                if (value == null || value.toString().trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> single = new ArrayList<>();
                    single.add(fr.fieldName);
                    if (existsInEs(targetConnectId, indexName, single, row)) {
                        result.getFailRows().add(row);
                        result.getFailReasons().put(indexes.get(i), List.of("字段[" + fr.fieldName + "]已在目标库中重复"));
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
                                       String field, Object value) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS cnt FROM ")
                .append(quote(tableCode, databaseType));
        Map<String, Object> param = new HashMap<>();
        param.put("persistenceUnit", targetConnectId);
        sql.append(" WHERE ").append(quote(field, databaseType)).append(" = :").append(field);
        param.put(field, value);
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

    private boolean matchesRegex(String regex, String value) {
        try {
            return Pattern.compile(regex).matcher(value).matches();
        } catch (PatternSyntaxException e) {
            log.warn("正则表达式不合法: {}，跳过该校验", regex);
            return true;
        }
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
