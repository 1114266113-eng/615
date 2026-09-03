package com.sunsheen.hearken.hkbdst.cleaning;

import com.sunsheen.hearken.hkbdst.cleaning.config.RecordSchema;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleDefinition;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleJsonLoader;
import com.sunsheen.hearken.hkbdst.cleaning.config.RulePackage;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleType;
import com.sunsheen.hearken.hkbdst.cleaning.exec.CleanResult;
import com.sunsheen.hearken.hkbdst.cleaning.exec.DirtyRecord;
import com.sunsheen.hearken.hkbdst.cleaning.exec.OnError;
import com.sunsheen.hearken.hkbdst.cleaning.exec.RecordConsumer;
import com.sunsheen.hearken.hkbdst.cleaning.exec.RuleExecution;
import com.sunsheen.hearken.hkbdst.cleaning.exec.RuleExecutionParas;
import com.sunsheen.hearken.hkbdst.cleaning.exec.RulePipeline;
import com.sunsheen.hearken.hkbdst.cleaning.model.ColumnCast;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.registry.RuleRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 清洗引擎门面（对应 DataX 中 {@code TransformerUtil} + {@code TransformerExchanger} 的组合）。
 *
 * 典型用法：
 * <pre>{@code
 * // 1. 源资料集的物理列名（按 metadata_code 排序，保证列序确定）
 * RecordSchema schema = new RecordSchema(Arrays.asList("patient_name", "total_fee", "visit_date"));
 *
 * // 2. 规则来自 bdst_clean_task.rule_json
 * CleaningEngine engine = CleaningEngine.fromJson(ruleJson, schema);
 *
 * // 3. 流式清洗（全量 ETL 用这个，避免结果堆积在内存）
 * CleanResult stat = engine.cleanStream(records, record -> writer.accept(record));
 * engine.reset();
 * }</pre>
 *
 * 生命周期：引擎自身无状态，构造后可在同一任务内反复执行；任务结束无需特殊释放
 * （本期裁掉了 DataX 的去重缓存，{@link #reset()} 仅为语义完整而保留）。
 *
 * 已知并发限制：全局日期格式（规则 JSON 的 {@code global} 块）沿用 DataX 的
 * {@link ColumnCast#bind} 静态绑定，在构造引擎时生效。若并发执行多个 global 配置不同的
 * 清洗任务，后构造的引擎会覆盖前者的全局格式。本期为手动触发的串行任务，无此问题；
 * 若未来引入并发调度，需把 global 配置改为沿调用链传递。
 */
public class CleaningEngine {

    /** 保护 ColumnCast 静态绑定的锁，保证多引擎串行构造时格式配置不撕裂 */
    private static final Object BIND_LOCK = new Object();

    private final RecordSchema schema;
    private final RulePackage rulePackage;
    private final List<RuleDefinition> definitions;
    private final List<RuleExecution> executions;
    private final RulePipeline pipeline;

    private CleaningEngine(RecordSchema schema, RulePackage pkg) {
        this.schema = schema;
        this.rulePackage = pkg;
        // 先绑定本任务的全局日期/时区/字符集配置，再装配规则链
        bindGlobal(pkg);
        this.definitions = Collections.unmodifiableList(new ArrayList<RuleDefinition>(pkg.getRules()));
        this.executions = buildExecutions(this.definitions, schema);
        this.pipeline = new RulePipeline(this.executions);
    }

    // ---------------- 构造入口 ----------------

    /**
     * 从规则 JSON 构建，并按 schema 校验列名、立即解析出列下标。
     *
     * @param ruleJson 规则 JSON（{@code bdst_clean_task.rule_json}）
     * @param schema   源资料集列名清单，不能为 null
     */
    public static CleaningEngine fromJson(String ruleJson, RecordSchema schema) {
        if (null == schema) {
            throw CleaningException.as(RuleErrorCode.RULE_CONFIGURATION_ERROR,
                    "构造引擎必须提供 RecordSchema（源资料集列名清单）");
        }
        RulePackage pkg = RuleJsonLoader.load(ruleJson, schema);
        return new CleaningEngine(schema, pkg);
    }

    /**
     * 从已解析的规则包构建（调用方已自行校验过列名时使用）。
     */
    public static CleaningEngine fromPackage(RulePackage pkg, RecordSchema schema) {
        return new CleaningEngine(schema, pkg);
    }

    // ---------------- 执行 ----------------

    /**
     * 批量清洗：返回通过的记录、脏数据明细与各项计数。
     * 仅适用于试跑预览等小数据量场景；全量 ETL 请用 {@link #cleanStream}。
     */
    public CleanResult clean(List<Record> records) {
        CleanResult result = new CleanResult();
        if (null == records || records.isEmpty()) {
            result.setElapsedNanos(0);
            return result;
        }

        long start = System.nanoTime();
        long filtered = 0;
        long failed = 0;
        for (Record record : records) {
            RulePipeline.Outcome outcome = this.pipeline.process(record);
            switch (outcome.getStatus()) {
                case PASSED:
                    result.getPassed().add(outcome.getRecord());
                    break;
                case FILTERED:
                    filtered++;
                    break;
                case FAILED:
                    failed++;
                    result.getDirty().add(new DirtyRecord(record, outcome.getRuleName(),
                            outcome.getMessage(), outcome.getCause()));
                    break;
                default:
                    break;
            }
        }
        result.setTotalIn(records.size());
        result.setFilteredCount(filtered);
        result.setFailedCount(failed);
        result.setElapsedNanos(System.nanoTime() - start);
        return result;
    }

    /**
     * 流式清洗：逐条处理并推送给 consumer，不累积结果，适合大数据量。
     */
    public CleanResult cleanStream(Iterable<Record> records, RecordConsumer consumer) {
        CleanResult result = new CleanResult();
        long start = System.nanoTime();
        long total = 0;
        long filtered = 0;
        long failed = 0;

        if (null != records) {
            for (Record record : records) {
                total++;
                RulePipeline.Outcome outcome = this.pipeline.process(record);
                switch (outcome.getStatus()) {
                    case PASSED:
                        if (null != consumer) {
                            consumer.accept(outcome.getRecord());
                        }
                        break;
                    case FILTERED:
                        filtered++;
                        break;
                    case FAILED:
                        failed++;
                        result.getDirty().add(new DirtyRecord(record, outcome.getRuleName(),
                                outcome.getMessage(), outcome.getCause()));
                        break;
                    default:
                        break;
                }
            }
        }
        result.setTotalIn(total);
        result.setFilteredCount(filtered);
        result.setFailedCount(failed);
        result.setElapsedNanos(System.nanoTime() - start);
        return result;
    }

    /**
     * 单条清洗并返回完整结果（含被过滤 / 脏数据的规则名与原因）。
     * ETL 执行器用它逐行处理，以便区分「过滤」与「脏数据」分别计数。
     */
    public RulePipeline.Outcome processOne(Record record) {
        return this.pipeline.process(record);
    }

    /**
     * 单条清洗：返回 null 表示该行被过滤或成为脏数据。
     */
    public Record cleanOne(Record record) {
        return this.pipeline.process(record).getRecord();
    }

    // ---------------- 状态与元信息 ----------------

    /**
     * 清空管道状态。本期规则全部无状态，此方法仅为语义完整与未来扩展保留。
     */
    public void reset() {
        // 无状态引擎，无需清理
    }

    public RecordSchema getSchema() {
        return this.schema;
    }

    public List<RuleDefinition> getDefinitions() {
        return this.definitions;
    }

    /**
     * 规则包中配置的规则总数（含被停用的）。
     */
    public int getRulePackageTotal() {
        return null == rulePackage ? definitions.size() : rulePackage.getTotalRuleCount();
    }

    /**
     * 实际参与执行的规则数（已剔除 enabled=false 的）。
     */
    public int getRuleEnabledCount() {
        return definitions.size();
    }

    public List<RuleExecution> getExecutions() {
        return Collections.unmodifiableList(this.executions);
    }

    public RulePipeline getPipeline() {
        return this.pipeline;
    }

    // ---------------- 构建执行链 ----------------

    /**
     * 把规则定义装配成可执行实例（对应 DataX {@code TransformerUtil#buildTransformerInfo}）。
     *
     * 改造点：DataX 在首行数据流入时才校验 columnIndex 越界（延迟校验）；
     * 本平台构造引擎时 schema 已知，因此在这里立即校验列名并解析下标，
     * 配置错误在任务启动前就暴露。
     */
    private static List<RuleExecution> buildExecutions(List<RuleDefinition> definitions,
                                                       RecordSchema schema) {
        List<RuleExecution> executions = new ArrayList<RuleExecution>(definitions.size());

        for (RuleDefinition definition : definitions) {
            RuleType type = RuleType.of(definition.getType());
            if (null == type) {
                throw CleaningException.as(RuleErrorCode.RULE_NOTFOUND_ERROR,
                        "规则[" + definition.displayKey() + "]类型不支持：" + definition.getType());
            }

            // 列名 → 下标（schema.indexOf 对不存在的列名抛异常，这里包装成带规则上下文的提示）
            int columnIndex;
            try {
                columnIndex = schema.indexOf(definition.getColumn());
            } catch (IllegalArgumentException e) {
                throw CleaningException.as(RuleErrorCode.RULE_ILLEGAL_PARAMETER,
                        "规则[" + definition.displayKey() + "] " + e.getMessage(), e);
            }

            RuleExecutionParas paras = new RuleExecutionParas();
            paras.setColumnIndex(columnIndex);
            paras.setParas(type.extractParas(definition));

            RuleExecution execution = new RuleExecution(
                    RuleRegistry.get(type.getCode()), paras, OnError.parse(definition.getOnError()));
            if (null == execution.getRule()) {
                throw CleaningException.as(RuleErrorCode.RULE_NOTFOUND_ERROR,
                        "规则类型[" + type.getCode() + "]未注册实现");
            }
            execution.genFinalParas();
            executions.add(execution);
        }
        return executions;
    }

    /**
     * 绑定规则包的全局格式配置；未配置 global 时绑定默认值。
     */
    static void bindGlobal(RulePackage pkg) {
        synchronized (BIND_LOCK) {
            ColumnCast.bind(pkg.getGlobal());
        }
    }
}
