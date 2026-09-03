package com.sunsheen.hearken.hkbdst.cleaning.config;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台支持的清洗规则类型（9 种，覆盖三个维度）。 
 *
 * 本枚举承担三件事：
 * <ol>
 *   <li>类型注册表：JSON 中的 {@code type} 字符串 → 枚举；</li>
 *   <li>参数适配器：把规则 JSON 里的具名 {@code options} 转成引擎内部的位置参数数组
 *       （引擎沿用了 DataX 的 {@code paras[0]=columnIndex} 约定）；</li>
 *   <li>元数据来源：驱动 {@code /json/CleanRuleMeta.json}，供前端渲染规则配置表单。</li>
 * </ol>
 */
public enum RuleType {

    // ---------------- 条件过滤 ----------------
    FILTER("filter", Category.CONDITION_FILTER, "条件过滤",
            "按条件筛选数据行。mode=discard 表示命中条件的行丢弃；mode=keep 表示只保留命中的行。"),

    // ---------------- 格式标准化 ----------------
    PAD("pad", Category.FORMAT_STANDARD, "补齐截断",
            "把字段补齐到指定长度；超长一律从右侧截断。NULL 按空串处理。"),
    DATETIME_FORMAT("datetime_format", Category.FORMAT_STANDARD, "日期格式归一",
            "把多种日期格式统一成目标格式。NULL 原样返回。"),
    NUMBER_FORMAT("number_format", Category.FORMAT_STANDARD, "数值格式归一",
            "统一小数位、舍入模式与空值占位。输出为字符串。"),

    // ---------------- 字符串清洗 ----------------
    TRIM("trim", Category.STRING_CLEAN, "空白裁剪",
            "裁剪首尾空白，或去除内部所有空白。NULL 跳过。"),
    CASE("case", Category.STRING_CLEAN, "大小写归一",
            "统一转大写/小写/首字母大写。NULL 跳过。"),
    SUBSTR("substr", Category.STRING_CLEAN, "按位置截取",
            "从起始下标截取指定长度。起始下标越界则记为脏数据。NULL 跳过。"),
    REPLACE("replace", Category.STRING_CLEAN, "按位置替换",
            "按字符位置替换指定长度的内容（常用于脱敏）。越界则记为脏数据。NULL 跳过。"),
    REGEX_REPLACE("regex_replace", Category.STRING_CLEAN, "正则替换",
            "按正则表达式匹配并替换，支持 $1 分组引用。NULL 跳过。"),
    ;

    // ---------------- filter 专用取值域 ----------------

    /** 过滤模式：命中丢弃 / 命中保留 */
    private static final List<String> FILTER_MODES = Arrays.asList("discard", "keep");

    /** 支持null判定的运算符，不需要 value */
    private static final List<String> NULL_OPERATORS = Arrays.asList("is_null", "not_null");

    /** 全部合法运算符 */
    private static final List<String> OPERATORS = Arrays.asList(
            "is_null", "not_null", "eq", "ne", "gt", "gte", "lt", "lte",
            "like", "not_like", "regex", "in", "not_in");

    private final String code;
    private final Category category;
    private final String label;
    private final String memo;

    RuleType(String code, Category category, String label, String memo) {
        this.code = code;
        this.category = category;
        this.label = label;
        this.memo = memo;
    }

    public String getCode() {
        return code;
    }

    public Category getCategory() {
        return category;
    }

    public String getLabel() {
        return label;
    }

    public String getMemo() {
        return memo;
    }

    /**
     * 按 JSON 中的 {@code type} 字符串查找；找不到返回 null（由调用方决定报错文案）。
     */
    public static RuleType of(String code) {
        if (null == code) {
            return null;
        }
        String trimmed = code.trim().toLowerCase();
        for (RuleType each : values()) {
            if (each.code.equals(trimmed)) {
                return each;
            }
        }
        return null;
    }

    // ---------------- 参数适配：options → 位置参数数组 ----------------

    /**
     * 把规则定义里的具名 options 抽取成位置参数数组（不含 columnIndex）。
     *
     * @return 位置参数数组；引擎在执行前会把 columnIndex 前置为 paras[0]
     */
    public String[] extractParas(RuleDefinition def) {
        Map<String, Object> options = null == def.getOptions()
                ? Collections.<String, Object>emptyMap() : def.getOptions();

        // 兼容代码内构造的位置参数写法（options._paras）
        Object rawParas = options.get("_paras");
        if (rawParas instanceof List) {
            List<?> list = (List<?>) rawParas;
            String[] arr = new String[list.size()];
            for (int i = 0; i < list.size(); i++) {
                arr[i] = null == list.get(i) ? null : String.valueOf(list.get(i));
            }
            return arr;
        }

        switch (this) {
            case FILTER:
                return new String[]{filterMode(def), filterOperator(def), filterValue(def)};
            case PAD:
                return new String[]{str(options, "side", "l"), str(options, "length", "0"),
                        str(options, "char", " ")};
            case DATETIME_FORMAT:
                return new String[]{str(options, "target", ""), joinList(options, "sources", "|"),
                        str(options, "time_zone", "")};
            case NUMBER_FORMAT:
                return new String[]{str(options, "pattern", ""), str(options, "rounding", "HALF_UP"),
                        str(options, "null_placeholder", null)};
            case TRIM:
                return new String[]{str(options, "mode", "both"), str(options, "chars", null)};
            case CASE:
                return new String[]{str(options, "mode", "lower")};
            case SUBSTR:
                return new String[]{str(options, "start", "0"), str(options, "length", "0")};
            case REPLACE:
                return new String[]{str(options, "start", "0"), str(options, "length", "0"),
                        str(options, "text", "")};
            case REGEX_REPLACE:
                return new String[]{str(options, "regex", ""), str(options, "replacement", "")};
            default:
                throw CleaningException.as(RuleErrorCode.RULE_NOTFOUND_ERROR, "type=" + this.code);
        }
    }

    /**
     * 参数合法性校验，在构造引擎（保存/执行）阶段执行，让配置错误尽早暴露。
     */
    public void validate(RuleDefinition def) {
        String[] paras = extractParas(def);
        switch (this) {
            case FILTER:
                // mode / operator / value 已在 filterMode/filterOperator/filterValue 中校验
                break;
            case PAD:
                requireIn("side", paras[0], "l", "r");
                requireInt("length", paras[1]);
                break;
            case DATETIME_FORMAT:
                if (paras[0].isEmpty()) {
                    throw paramError(def, "options.target 不能为空");
                }
                break;
            case NUMBER_FORMAT:
                if (paras[0].isEmpty()) {
                    throw paramError(def, "options.pattern 不能为空");
                }
                break;
            case TRIM:
                requireIn("mode", paras[0], "both", "left", "right", "all");
                break;
            case CASE:
                requireIn("mode", paras[0], "upper", "lower", "capitalize");
                break;
            case SUBSTR:
                requireInt("start", paras[0]);
                requireInt("length", paras[1]);
                break;
            case REPLACE:
                requireInt("start", paras[0]);
                requireInt("length", paras[1]);
                break;
            case REGEX_REPLACE:
                if (paras[0].isEmpty()) {
                    throw paramError(def, "options.regex 不能为空");
                }
                try {
                    java.util.regex.Pattern.compile(paras[0]);
                } catch (Exception e) {
                    throw paramError(def, "options.regex 不是合法正则：" + e.getMessage());
                }
                break;
            default:
                break;
        }
    }

    // ---------------- filter 参数校验 ----------------

    private String filterMode(RuleDefinition def) {
        String mode = null == def.getMode() || def.getMode().trim().isEmpty()
                ? "discard" : def.getMode().trim().toLowerCase();
        if (!FILTER_MODES.contains(mode)) {
            throw paramError(def, "mode 不合法：" + def.getMode() + "，仅支持 discard/keep");
        }
        return mode;
    }

    private String filterOperator(RuleDefinition def) {
        String op = null == def.getOperator() ? null : def.getOperator().trim().toLowerCase();
        if (null == op || op.isEmpty()) {
            throw paramError(def, "operator 必填");
        }
        if (!OPERATORS.contains(op)) {
            throw paramError(def, "operator 不合法：" + def.getOperator() + "，仅支持 " + OPERATORS);
        }
        return op;
    }

    private String filterValue(RuleDefinition def) {
        String op = null == def.getOperator() ? "" : def.getOperator().trim().toLowerCase();
        String value = def.getValue();
        if (NULL_OPERATORS.contains(op)) {
            // 判空运算符不需要 value
            return null == value ? "" : value.trim();
        }
        if (null == value || value.trim().isEmpty()) {
            throw paramError(def, "operator=" + op + " 时 value 必填");
        }
        return value.trim();
    }

    // ---------------- 元数据（供 /json/CleanRuleMeta.json 渲染表单） ----------------

    /**
     * 参数规格清单，供前端动态渲染规则配置表单。
     */
    public List<ParamSpec> paramSpecs() {
        List<ParamSpec> specs = new ArrayList<ParamSpec>();
        switch (this) {
            case FILTER:
                specs.add(ParamSpec.enumOf("mode", "过滤模式", "discard", "命中后丢弃或保留", "discard", "keep"));
                specs.add(ParamSpec.enumOf("operator", "运算符", "eq", "比较运算符",
                        OPERATORS.toArray(new String[0])));
                specs.add(new ParamSpec("value", "比较值", "text", false, "", null,
                        "is_null/not_null 无需填写；in/not_in 用英文逗号分隔多个值"));
                break;
            case PAD:
                specs.add(ParamSpec.enumOf("side", "补齐方向", "l", "l=左补齐 r=右补齐", "l", "r"));
                specs.add(new ParamSpec("length", "目标长度", "number", true, "0", null, "超长时从右侧截断"));
                specs.add(new ParamSpec("char", "补齐字符", "text", true, " ", null, "可多字符，循环填充"));
                break;
            case DATETIME_FORMAT:
                specs.add(new ParamSpec("target", "目标格式", "text", true, "yyyy-MM-dd HH:mm:ss", null,
                        "Java 日期格式"));
                specs.add(new ParamSpec("sources", "源格式列表", "array", false, "", null,
                        "按顺序尝试解析，如 yyyy/MM/dd 与 yyyyMMdd"));
                specs.add(new ParamSpec("time_zone", "时区", "text", false, "GMT+8", null, "留空则用全局配置"));
                break;
            case NUMBER_FORMAT:
                specs.add(new ParamSpec("pattern", "格式模式", "text", true, "#.00", null, "DecimalFormat 模式"));
                specs.add(ParamSpec.enumOf("rounding", "舍入模式", "HALF_UP", "RoundingMode",
                        "UP", "DOWN", "CEILING", "FLOOR", "HALF_UP", "HALF_DOWN", "HALF_EVEN"));
                specs.add(new ParamSpec("null_placeholder", "空值占位", "text", false, "", null,
                        "填写后 NULL 会被替换成该值；留空则 NULL 原样保留"));
                break;
            case TRIM:
                specs.add(ParamSpec.enumOf("mode", "裁剪模式", "both", "all=去除内部所有空白",
                        "both", "left", "right", "all"));
                specs.add(new ParamSpec("chars", "裁剪字符集", "text", false, "", null, "留空表示裁剪空白"));
                break;
            case CASE:
                specs.add(ParamSpec.enumOf("mode", "转换模式", "lower", "大小写归一方式",
                        "upper", "lower", "capitalize"));
                break;
            case SUBSTR:
                specs.add(new ParamSpec("start", "起始下标", "number", true, "0", null, "含；超过字符串长度则记为脏数据"));
                specs.add(new ParamSpec("length", "截取长度", "number", true, "0", null, "超出尾部则截到末尾"));
                break;
            case REPLACE:
                specs.add(new ParamSpec("start", "起始下标", "number", true, "0", null, "含；超过字符串长度则记为脏数据"));
                specs.add(new ParamSpec("length", "替换长度", "number", true, "0", null, "被替换掉的字符数"));
                specs.add(new ParamSpec("text", "替换串", "text", true, "****", null, "如脱敏用的 ****"));
                break;
            case REGEX_REPLACE:
                specs.add(new ParamSpec("regex", "正则表达式", "text", true, "", null, "Java 正则语法"));
                specs.add(new ParamSpec("replacement", "替换串", "text", false, "", null, "支持 $1 分组引用"));
                break;
            default:
                break;
        }
        return specs;
    }

    /**
     * 元数据接口使用的结构：{@code code / label / category / memo / params}。
     */
    public Map<String, Object> toMeta() {
        Map<String, Object> meta = new LinkedHashMap<String, Object>();
        meta.put("code", this.code);
        meta.put("label", this.label);
        meta.put("category", this.category.getCode());
        meta.put("category_label", this.category.getLabel());
        meta.put("memo", this.memo);
        List<Map<String, Object>> params = new ArrayList<Map<String, Object>>();
        for (ParamSpec spec : paramSpecs()) {
            params.add(spec.toMap());
        }
        meta.put("params", params);
        return meta;
    }

    // ---------------- 内部工具 ----------------

    private static String str(Map<String, Object> options, String key, String defaultValue) {
        Object v = options.get(key);
        if (null == v) {
            return defaultValue;
        }
        String s = String.valueOf(v);
        return s.isEmpty() ? defaultValue : s;
    }

    /**
     * 列表型参数（如 datetime_format 的 sources）转成 '|' 分隔的字符串。
     */
    private static String joinList(Map<String, Object> options, String key, String separator) {
        Object v = options.get(key);
        if (null == v) {
            return "";
        }
        if (v instanceof List) {
            StringBuilder sb = new StringBuilder();
            for (Object item : (List<?>) v) {
                if (null == item) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(separator);
                }
                sb.append(String.valueOf(item).trim());
            }
            return sb.toString();
        }
        return String.valueOf(v);
    }

    private static void requireIn(String name, String value, String... allowed) {
        for (String a : allowed) {
            if (a.equals(value)) {
                return;
            }
        }
        throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                String.format("参数 %s 取值[%s]不合法，仅支持 %s", name, value, Arrays.asList(allowed)));
    }

    private static void requireInt(String name, String value) {
        try {
            Integer.parseInt(value);
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                    String.format("参数 %s 取值[%s]不是合法整数", name, value));
        }
    }

    private CleaningException paramError(RuleDefinition def, String message) {
        return CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                "规则[" + def.displayKey() + "] " + message);
    }

    // ---------------- 嵌套类型 ----------------

    /**
     * 规则维度的业务分类，同时决定执行顺序（序号越小越先执行）。
     */
    public enum Category {
        CONDITION_FILTER("condition_filter", "条件过滤", 1),
        FORMAT_STANDARD("format_standard", "格式标准化", 2),
        STRING_CLEAN("string_clean", "字符串清洗", 3),
        ;

        private final String code;
        private final String label;
        private final int order;

        Category(String code, String label, int order) {
            this.code = code;
            this.label = label;
            this.order = order;
        }

        public String getCode() {
            return code;
        }

        public String getLabel() {
            return label;
        }

        public int getOrder() {
            return order;
        }

        public static Category of(String code) {
            if (null == code) {
                return null;
            }
            String trimmed = code.trim().toLowerCase();
            for (Category each : values()) {
                if (each.code.equals(trimmed)) {
                    return each;
                }
            }
            return null;
        }
    }

    /**
     * 规则参数的元数据描述，供前端渲染表单。
     */
    public static class ParamSpec {

        private final String name;
        private final String label;
        private final String type;
        private final boolean required;
        private final String defaultValue;
        private final String[] enumValues;
        private final String memo;

        public ParamSpec(String name, String label, String type, boolean required,
                         String defaultValue, String[] enumValues, String memo) {
            this.name = name;
            this.label = label;
            this.type = type;
            this.required = required;
            this.defaultValue = defaultValue;
            this.enumValues = enumValues;
            this.memo = memo;
        }

        public static ParamSpec enumOf(String name, String label, String defaultValue,
                                       String memo, String... values) {
            return new ParamSpec(name, label, "enum", true, defaultValue, values, memo);
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("name", name);
            map.put("label", label);
            map.put("type", type);
            map.put("required", required);
            map.put("default", defaultValue);
            map.put("memo", memo);
            if (null != enumValues) {
                map.put("enum_values", Arrays.asList(enumValues));
            }
            return map;
        }
    }
}
