package com.sunsheen.hearken.hkbdst.cleaning.config;

import com.sunsheen.hearken.hkbdst.cleaning.model.ColumnFormatConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 一条清洗任务的完整规则包，即 {@code bdst_clean_task.rule_json} 的反序列化结果。
 *
 * <pre>{@code
 * {
 *   "version": 1,
 *   "global": { "datetime_format": "...", "time_zone": "GMT+8", "extra_formats": [...] },
 *   "rules": [ {...}, {...} ]
 * }
 * }</pre>
 */
public class RulePackage {

    private int version = 1;
    private ColumnFormatConfig global;
    private List<RuleDefinition> rules;

    /**
     * 配置中的规则总数（含被停用的），用于保存接口回显「生效数 / 停用数」。
     */
    private int totalRuleCount;

    public RulePackage() {
        this.rules = new ArrayList<RuleDefinition>();
    }

    public RulePackage(List<RuleDefinition> rules) {
        this.rules = null == rules ? new ArrayList<RuleDefinition>() : rules;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    /**
     * 全局格式配置（可选）。为 null 时引擎使用默认值。
     */
    public ColumnFormatConfig getGlobal() {
        return global;
    }

    public void setGlobal(ColumnFormatConfig global) {
        this.global = global;
    }

    public List<RuleDefinition> getRules() {
        return rules;
    }

    public void setRules(List<RuleDefinition> rules) {
        this.rules = null == rules ? new ArrayList<RuleDefinition>() : rules;
    }

    public int ruleCount() {
        return null == rules ? 0 : rules.size();
    }

    public int getTotalRuleCount() {
        return totalRuleCount;
    }

    public void setTotalRuleCount(int totalRuleCount) {
        this.totalRuleCount = totalRuleCount;
    }

    /**
     * 被停用（enabled=false）而跳过执行的规则数。
     */
    public int disabledRuleCount() {
        return Math.max(0, totalRuleCount - ruleCount());
    }

    public List<RuleDefinition> unmodifiableRules() {
        return Collections.unmodifiableList(rules);
    }
}
