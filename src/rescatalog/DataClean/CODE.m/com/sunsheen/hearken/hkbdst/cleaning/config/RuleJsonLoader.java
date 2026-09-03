package com.sunsheen.hearken.hkbdst.cleaning.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.ColumnFormatConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 规则 JSON 加载器：把 {@code bdst_clean_task.rule_json} 解析成 {@link RulePackage}。 
 *
 * 只认平台自定义格式（{@code {version, global, rules}}），
 * 不兼容 DataX 原生 job JSON —— 本期不需要复用 DataX 资产，
 * 去掉兼容分支可以让校验更严格、报错更明确。
 *
 * 加载期完成四件事：
 * <ol>
 *   <li>解析根节点与 {@code global} 块；</li>
 *   <li>校验每条规则的 {@code type} 已注册、参数合法（{@link RuleType#validate}）；</li>
 *   <li>按 {@code category} 分组排序（条件过滤 → 格式标准化 → 字符串清洗），组内保持配置原序；</li>
 *   <li>过滤掉 {@code enabled=false} 的规则；若传了 schema，校验列名存在。</li>
 * </ol>
 *
 * 依赖说明：使用平台已有的 jackson-databind（随 hearken-service-bflow 传递引入），
 * 不引入新的第三方 JSON 库。
 */
public final class RuleJsonLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    static {
        // 规则 JSON 允许携带额外字段（如前端暂存态），忽略未知属性避免误报
        MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    private RuleJsonLoader() {
    }

    /**
     * 把构件入参里的规则配置统一规整成可入库的 JSON 字符串。
     *
     * 对外契约上 {@code rule_json} 是一个 JSON 对象，框架会反序列化成
     * {@code LinkedHashMap}；但落库字段 {@code bdst_clean_task.rule_json} 是 longtext，
     * 所以入库前必须转回字符串。
     *
     * 绝不能用 {@code String.valueOf(value)} 代替本方法 —— 对 Map 走
     * {@code toString()} 得到的是 {@code {version=1, rules=[{id=r1}]}} 这种
     * key 无引号的 Java 表示，不是合法 JSON，会被静默存坏并在下次执行时炸掉。
     *
     * @param value 入参值：{@code Map}（正常 JSON 对象）/ {@code String}（已是 JSON 文本，兼容）/ null
     * @return JSON 字符串；null 或 "null" 返回空串
     */
    public static String writeAsString(Object value) {
        if (null == value) {
            return "";
        }
        if (value instanceof CharSequence) {
            String text = value.toString().trim();
            return "null".equals(text) ? "" : text;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "规则配置无法序列化为 JSON：" + e.getOriginalMessage());
        }
    }

    /**
     * 把库里的 JSON 字符串还原成对象，供详情接口直接以 JSON 对象返回。
     *
     * 与 {@link #writeAsString(Object)} 配对，保证「存进去是对象、取出来还是对象」，
     * 前端不需要自己 JSON.parse。
     *
     * @param json 库中的 JSON 文本；空或非法时返回 null
     */
    public static Object parseToObject(String json) {
        if (null == json || json.trim().isEmpty()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, Object.class);
        } catch (JsonProcessingException e) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "库中的规则 JSON 无法解析：" + e.getOriginalMessage());
        }
    }

    /**
     * 加载规则（不校验列名，用于只需要结构合法性检查的场景）。
     */
    public static RulePackage load(String json) {
        return load(json, null);
    }

    /**
     * 加载规则并校验列名。
     *
     * @param json   规则 JSON
     * @param schema 源资料集列名清单；非 null 时校验每条规则的 column 必须存在
     */
    public static RulePackage load(String json, RecordSchema schema) {
        if (null == json || json.trim().isEmpty()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR, "规则 JSON 不能为空");
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "规则 JSON 解析失败：" + e.getMessage(), e);
        }
        if (null == root || !root.isObject()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR, "规则 JSON 根节点必须是对象");
        }

        RulePackage pkg = new RulePackage();
        JsonNode version = root.get("version");
        pkg.setVersion(null == version || version.isNull() ? 1 : version.asInt(1));
        pkg.setGlobal(bindGlobal(root.get("global")));

        JsonNode rulesNode = root.get("rules");
        if (null == rulesNode || rulesNode.isNull()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "规则 JSON 缺少 rules 数组");
        }
        if (!rulesNode.isArray()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "规则 JSON 的 rules 必须是数组");
        }

        List<RuleDefinition> all;
        try {
            all = MAPPER.convertValue(rulesNode, new TypeReference<List<RuleDefinition>>() {
            });
        } catch (Exception e) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "规则 JSON 绑定到 RuleDefinition 失败：" + e.getMessage(), e);
        }
        pkg.setTotalRuleCount(null == all ? 0 : all.size());
        pkg.setRules(postProcess(all, schema));
        return pkg;
    }

    /**
     * 解析 {@code global} 块 → {@link ColumnFormatConfig}。未配置返回 null（引擎用默认值）。
     */
    private static ColumnFormatConfig bindGlobal(JsonNode global) {
        if (null == global || global.isNull() || !global.isObject() || global.isEmpty()) {
            return null;
        }
        ColumnFormatConfig cfg = ColumnFormatConfig.defaults();
        text(global, "datetime_format").ifPresent(cfg::setDatetimeFormat);
        text(global, "date_format").ifPresent(cfg::setDateFormat);
        text(global, "time_format").ifPresent(cfg::setTimeFormat);
        text(global, "time_zone").ifPresent(cfg::setTimeZone);
        text(global, "encoding").ifPresent(cfg::setEncoding);

        JsonNode extra = global.get("extra_formats");
        if (null != extra && extra.isArray() && !extra.isEmpty()) {
            List<String> formats = new ArrayList<String>();
            for (JsonNode node : extra) {
                if (null != node && !node.isNull()) {
                    formats.add(node.asText());
                }
            }
            cfg.setExtraFormats(formats);
        }
        return cfg;
    }

    private static Optional<String> text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (null == value || value.isNull() || value.asText().trim().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(value.asText().trim());
    }

    private static List<RuleDefinition> postProcess(List<RuleDefinition> definitions, RecordSchema schema) {
        if (null == definitions || definitions.isEmpty()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR, "未配置任何清洗规则");
        }

        List<RuleDefinition> enabled = new ArrayList<RuleDefinition>(definitions.size());
        for (int i = 0; i < definitions.size(); i++) {
            RuleDefinition def = definitions.get(i);
            if (null == def) {
                continue;
            }
            if (null == def.getId() || def.getId().trim().isEmpty()) {
                def.setId("r" + (i + 1));
            }
            if (!def.isEnabled()) {
                continue;
            }
            // type 必须已注册
            String typeCode = def.getType();
            RuleType type = RuleType.of(typeCode);
            if (null == type) {
                throw CleaningException.as(RuleErrorCode.RULE_NOTFOUND_ERROR,
                        "规则[" + def.getId() + "]类型[" + typeCode + "]不支持，"
                                + "可用类型：" + supportedTypes());
            }
            // category 缺失时由 type 推导，保证分组排序总能生效
            if (null == def.getCategory() || def.getCategory().trim().isEmpty()) {
                def.setCategory(type.getCategory().getCode());
            }
            // 列名校验（保存即校验的关键一步）
            if (null != schema) {
                if (null == def.getColumn() || def.getColumn().trim().isEmpty()) {
                    throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                            "规则[" + def.getId() + "]缺少 column（物理列名）");
                }
                if (!schema.contains(def.getColumn().trim())) {
                    throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                            "规则[" + def.getId() + "]列名[" + def.getColumn() + "]不在源资料集字段中");
                }
                def.setColumn(def.getColumn().trim());
            }
            // 参数合法性校验
            type.validate(def);
            enabled.add(def);
        }

        if (enabled.isEmpty()) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "所有清洗规则均被停用（enabled=false），没有可执行的规则");
        }

        // 稳定排序：先按维度顺序（过滤 → 格式 → 字符串），组内保持配置原序
        enabled.sort(Comparator.comparingInt(RuleJsonLoader::categoryOrder));
        return enabled;
    }

    private static int categoryOrder(RuleDefinition def) {
        RuleType.Category category = RuleType.Category.of(def.getCategory());
        if (null != category) {
            return category.getOrder();
        }
        RuleType type = RuleType.of(def.getType());
        return null == type ? Integer.MAX_VALUE : type.getCategory().getOrder();
    }

    /**
     * 全部支持的规则类型编码，用于报错提示。
     */
    public static String supportedTypes() {
        StringBuilder sb = new StringBuilder();
        for (RuleType type : RuleType.values()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(type.getCode());
        }
        return sb.toString();
    }
}
