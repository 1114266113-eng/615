package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

import cn.hutool.core.date.DateUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 节点引用表达式解析器（设计 §5）：
 * 统一处理下游对上游节点输出的引用 {@code ${up.<别名>.<输出>.<选择器>}} 与转义 {@code $${...}}。
 */
public final class DevReferenceParser {

    private static final String ESCAPE_PLACEHOLDER = "__DEV_ESC_DOLLAR_CURLY__";

    /**
     * 匹配 ${up...} 引用：
     * 组1: 别名或节点ID
     * 组2: 输出名称（如 result）
     * 组3: 可选数组下标（如 [2]，可为 null）
     * 组4: 选择器（如 table / rows / columns 或具体列名）
     */
    private static final Pattern UP_REF_PATTERN = Pattern.compile(
            "\\$\\{up\\.([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)(?:\\[(\\d+)\\])?\\.([A-Za-z0-9_$.]+)\\}");

    /**
     * 匹配本节点输出引用 ${out.<输出>.<选择器>}（二期 script provider）：
     * 组1: 输出名；组2: 选择器（table / rows / columns）
     */
    private static final Pattern OUT_REF_PATTERN = Pattern.compile(
            "\\$\\{out\\.([A-Za-z0-9_]+)\\.(table|rows|columns)\\}");

    /**
     * 匹配不完整的非法引用，如 ${up.a.result}（没有选择器）
     */
    private static final Pattern INCOMPLETE_UP_REF_PATTERN = Pattern.compile(
            "\\$\\{up\\.([A-Za-z0-9_]+)(?:\\.([A-Za-z0-9_]+))?\\}");

    /** 标识符安全规则：字母/数字/下划线/点 */
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_$.]*$");

    /** 别名格式规则 */
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]{0,63}$");

    /** 保留别名关键字 */
    private static final Set<String> RESERVED_ALIASES = Set.of(
            "bizdate", "bizDate", "run_batch", "runBatch", "out", "up", "start", "end");

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private DevReferenceParser() {
    }

    /**
     * 结构化引用对象
     */
    public static class ParsedReference {
        private final String raw;
        private final String aliasOrId;
        private final String outputName;
        private final Integer rowIndex;
        private final String selector;

        public ParsedReference(String raw, String aliasOrId, String outputName, Integer rowIndex, String selector) {
            this.raw = raw;
            this.aliasOrId = aliasOrId;
            this.outputName = outputName == null || outputName.isEmpty() ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName;
            this.rowIndex = rowIndex;
            this.selector = selector;
        }

        public String getRaw() {
            return raw;
        }

        public String getAliasOrId() {
            return aliasOrId;
        }

        public String getOutputName() {
            return outputName;
        }

        public Integer getRowIndex() {
            return rowIndex;
        }

        public String getSelector() {
            return selector;
        }

        public boolean isTableSelector() {
            return "table".equalsIgnoreCase(selector);
        }

        public boolean isRowsSelector() {
            return "rows".equalsIgnoreCase(selector);
        }

        public boolean isColumnsSelector() {
            return "columns".equalsIgnoreCase(selector);
        }

        /** ${up.a.result.sql}：把上游原始查询当作子查询内联（三期） */
        public boolean isSqlSelector() {
            return "sql".equalsIgnoreCase(selector);
        }

        @Override
        public String toString() {
            return raw;
        }
    }

    /**
     * 校验别名是否合法且非保留字
     */
    public static void validateAlias(String alias) {
        if (alias == null || alias.trim().isEmpty()) {
            throw new RuntimeException("节点别名不能为空");
        }
        if (!ALIAS_PATTERN.matcher(alias).matches()) {
            throw new RuntimeException("节点别名[" + alias + "]不合法：仅允许以字母或下划线开头，包含字母、数字、下划线，长度最多 64 位");
        }
        if (RESERVED_ALIASES.contains(alias)) {
            throw new RuntimeException("节点别名[" + alias + "]是保留字，不能用作别名");
        }
    }

    /**
     * 校验数据库标识符（表名、列名等）
     */
    public static void validateIdentifier(String identifier) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new RuntimeException("标识符不能为空");
        }
        if (!IDENTIFIER_PATTERN.matcher(identifier).matches()) {
            throw new RuntimeException("标识符[" + identifier + "]不合法：只允许字母、数字、下划线与点");
        }
    }

    /**
     * 扫描脚本并解析出所有合法的 ${up...} 引用；若存在未写完整选择器的非法引用（如 ${up.a.result}）则抛异常
     */
    public static List<ParsedReference> extractReferences(String text) {
        List<ParsedReference> list = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return list;
        }

        // 先把 $${...} 转义掉，避免把字面量当引用扫描
        String sanitized = text.replace("$${", ESCAPE_PLACEHOLDER);

        // 检查是否存在不完整的非法引用
        Matcher incompleteMatcher = INCOMPLETE_UP_REF_PATTERN.matcher(sanitized);
        while (incompleteMatcher.find()) {
            String full = incompleteMatcher.group(0);
            // 如果完整的正则匹配不到它，说明这是一个缺少选择器的非法引用
            if (!UP_REF_PATTERN.matcher(full).find()) {
                throw new RuntimeException("数据引用表达式不完整：" + full + "，至少需要指定 .table、.rows、.columns 或具体列名");
            }
        }

        Matcher matcher = UP_REF_PATTERN.matcher(sanitized);
        while (matcher.find()) {
            String raw = matcher.group(0);
            String alias = matcher.group(1);
            String outputName = matcher.group(2);
            String indexStr = matcher.group(3);
            String selector = matcher.group(4);
            Integer rowIndex = indexStr == null ? null : Integer.parseInt(indexStr);
            list.add(new ParsedReference(raw, alias, outputName, rowIndex, selector));
        }
        return list;
    }

    /**
     * 提取脚本声明的本节点输出名（{@code ${out.<名>.table}} 等），去重并保持出现顺序。
     * 二期 script provider 用它决定要生成哪些 staging 表（支持一个节点多张表）。
     */
    public static Set<String> extractOutputNames(String text) {
        Set<String> names = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) {
            return names;
        }
        Matcher matcher = OUT_REF_PATTERN.matcher(text.replace("$${", ESCAPE_PLACEHOLDER));
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    /** 是否包含未被 $${ 转义的 ${up...} 引用 */
    public static boolean containsUpReference(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return text.replace("$${", ESCAPE_PLACEHOLDER).contains("${up.");
    }

    /**
     * 从脚本或同步规格中提取全部上游别名/ID（去重，保持出现顺序）
     */
    public static Set<String> extractUpstreamNodes(String scriptOrSpec) {
        Set<String> nodes = new LinkedHashSet<>();
        if (scriptOrSpec == null || scriptOrSpec.trim().isEmpty()) {
            return nodes;
        }

        // 1. 扫描脚本里的 ${up...}
        for (ParsedReference ref : extractReferences(scriptOrSpec)) {
            nodes.add(ref.getAliasOrId());
        }

        // 2. 如果是 JSON 格式同步规格，检查 source.type=upstream
        if (scriptOrSpec.trim().startsWith("{")) {
            try {
                JSONObject obj = JSONUtil.parseObj(scriptOrSpec);
                JSONObject source = obj.getJSONObject("source");
                if (source != null && "upstream".equalsIgnoreCase(source.getStr("type"))) {
                    String node = DevValues.str(source.getStr("node"));
                    if (!node.isEmpty()) {
                        nodes.add(node);
                    }
                }
            } catch (Exception ignored) {
                // 非合法 JSON 则忽略
            }
        }

        return nodes;
    }

    /**
     * 替换脚本中的引用表达式
     * 顺序：
     * 1) $${ 转义占位
     * 2) 占位符替换 ${bizdate} / ${run_batch}
     * 3) ${up...} 按 resolver 解析替换
     * 4) 还原 $${ 到字面量 ${
     */
    public static String resolvePlaceholders(String script, String bizDate, String runBatch,
                                            Function<ParsedReference, String> resolver) {
        return resolvePlaceholders(script, bizDate, runBatch, resolver, null);
    }

    /**
     * 替换脚本中的引用表达式（含本节点输出 {@code ${out...}}）
     * 顺序：$${ 转义 → ${bizdate}/${run_batch} → ${up...} → ${out...} → 还原
     */
    public static String resolvePlaceholders(String script, String bizDate, String runBatch,
                                            Function<ParsedReference, String> resolver,
                                            Function<String, String> outResolver) {
        if (script == null || script.isEmpty()) {
            return "";
        }

        // 1. 转义 $${...}
        String text = script.replace("$${", ESCAPE_PLACEHOLDER);

        // 2. 替换内建占位符
        String bd = bizDate == null ? "" : bizDate;
        String rb = runBatch == null ? "" : runBatch;
        text = text.replace("${bizdate}", bd)
                   .replace("${bizDate}", bd)
                   .replace("${run_batch}", rb)
                   .replace("${runBatch}", rb);

        // 3. 替换 ${up...} 引用
        if (resolver != null && text.contains("${up.")) {
            Matcher matcher = UP_REF_PATTERN.matcher(text);
            StringBuffer sb = new StringBuffer();
            while (matcher.find()) {
                String raw = matcher.group(0);
                String alias = matcher.group(1);
                String outputName = matcher.group(2);
                String indexStr = matcher.group(3);
                String selector = matcher.group(4);
                Integer rowIndex = indexStr == null ? null : Integer.parseInt(indexStr);

                ParsedReference ref = new ParsedReference(raw, alias, outputName, rowIndex, selector);
                String replacement = resolver.apply(ref);
                if (replacement == null) {
                    replacement = "";
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            text = sb.toString();
        }

        // 3b. 替换 ${out...} 本节点输出引用（二期 script provider）
        if (outResolver != null && text.contains("${out.")) {
            Matcher outMatcher = OUT_REF_PATTERN.matcher(text);
            StringBuffer outSb = new StringBuffer();
            while (outMatcher.find()) {
                String replacement = outResolver.apply(outMatcher.group(1) + "." + outMatcher.group(2));
                outMatcher.appendReplacement(outSb, Matcher.quoteReplacement(replacement == null ? "" : replacement));
            }
            outMatcher.appendTail(outSb);
            text = outSb.toString();
        }

        // 4. 还原字面量 ${
        return text.replace(ESCAPE_PLACEHOLDER, "${");
    }

    /**
     * 将上游原始值转换为可安全拼入 SQL 的文本（设计 §5.3）：
     * - 单引号转义为 ''
     * - 不添加外层引号（外层引号由脚本编写者自行在 SQL 中决定）
     * - 数字/BigDecimal 使用 toPlainString()
     * - 日期按标准格式转换
     * - 布尔值按 1/0
     * - null 转换为 "NULL"
     */
    public static String formatSqlValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).toPlainString();
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? "1" : "0";
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(DATETIME_FMT);
        }
        if (value instanceof LocalDate) {
            return ((LocalDate) value).format(DATE_FMT);
        }
        if (value instanceof Date) {
            return DateUtil.formatDateTime((Date) value);
        }
        String str = value.toString();
        return str.replace("'", "''");
    }
}
