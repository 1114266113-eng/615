package com.sunsheen.hearken.hkbdst.cleaning.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 单条清洗规则的定义，即规则 JSON 中 {@code rules} 数组的一个元素。
 *
 * 本格式为平台自定义，不照搬 DataX。与 DataX 的主要差异：
 * <ul>
 *   <li>用 {@code column}（物理列名 = {@code metadata_code}）取代 {@code columnIndex} 位置下标；</li>
 *   <li>去掉 {@code dx_} 前缀、{@code parameter} 嵌套、{@code code}/{@code extraPackage}（Groovy）、{@code context}（去重）；</li>
 *   <li>规则参数由位置数组 {@code paras} 改为具名对象 {@code options}，便于 UI 渲染与校验。</li>
 * </ul>
 *
 * <pre>{@code
 * {
 *   "id": "r1",
 *   "category": "condition_filter",
 *   "type": "filter",
 *   "column": "patient_name",
 *   "mode": "discard",
 *   "operator": "is_null",
 *   "enabled": true,
 *   "on_error": "dirty",
 *   "memo": "剔除姓名为空"
 * }
 * }</pre>
 */
public class RuleDefinition {

    /**
     * 规则实例 ID，仅用于定位与日志，不参与执行。
     */
    private String id;

    /**
     * 业务分类：condition_filter / format_standard / string_clean。
     * 执行器按此分组排序（先过滤后加工），不依赖 JSON 中的配置顺序。
     */
    private String category;

    /**
     * 规则类型，取值见 {@link RuleType}。
     */
    private String type;

    /**
     * 目标列物理名（= {@code bdst_metadata.metadata_code}）。
     */
    private String column;

    /**
     * 仅 {@code filter}：discard（命中丢弃）/ keep（命中保留）。
     */
    private String mode;

    /**
     * 仅 {@code filter}：is_null / not_null / eq / ne / gt / gte / lt / lte /
     * like / not_like / regex / in / not_in。
     */
    private String operator;

    /**
     * 仅 {@code filter}：比较值（in / not_in 用英文逗号分隔多个值）。
     */
    private String value;

    /**
     * 其余规则的具名参数，由 {@link RuleType#extractParas(RuleDefinition)} 转成位置参数。
     */
    private Map<String, Object> options;

    /**
     * 是否启用（默认 true）。置 false 可在不删除配置的前提下停用规则。
     */
    private Boolean enabled;

    /**
     * 规则抛异常时的策略：dirty（默认，记脏数据并丢弃该行）/ skip（跳过本规则保留原值）/ fail（整个任务失败）。
     */
    @JsonProperty("on_error")
    private String onError;

    /**
     * 规则说明，便于 UI 展示与人工维护。
     */
    private String memo;

    public RuleDefinition() {
    }

    /**
     * 便捷构造：规则类型 + 列名 + 参数（用于代码内构造规则，如单元测试）。
     */
    public static RuleDefinition of(String type, String column, String... paras) {
        RuleDefinition def = new RuleDefinition();
        def.setType(type);
        def.setColumn(column);
        if (null != paras && paras.length > 0) {
            def.setParas(new ArrayList<String>(Arrays.asList(paras)));
        }
        return def;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Map<String, Object> getOptions() {
        return options;
    }

    public void setOptions(Map<String, Object> options) {
        this.options = options;
    }

    /**
     * 兼容位置参数写法：把数组塞进 options 的 {@code _paras} 键，供代码内构造使用。
     * UI 与常规配置请用标准 {@code options} 具名对象。
     */
    @JsonIgnore
    public void setParas(List<String> paras) {
        if (null == this.options) {
            this.options = new java.util.LinkedHashMap<String, Object>();
        }
        this.options.put("_paras", paras);
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public boolean isEnabled() {
        return null == enabled || enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getOnError() {
        return onError;
    }

    public void setOnError(String onError) {
        this.onError = onError;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo;
    }

    /**
     * 展示用标识：优先 id，其次 type@column。
     */
    public String displayKey() {
        if (null != id && !id.trim().isEmpty()) {
            return id;
        }
        return type + "@" + column;
    }

    @Override
    public String toString() {
        return "RuleDefinition{id='" + id + "', type='" + type + "', column='" + column
                + "', mode='" + mode + "', operator='" + operator + "', value='" + value
                + "', enabled=" + isEnabled() + ", onError='" + onError + "'}";
    }
}
