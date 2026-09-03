package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningException;
import com.sunsheen.hearken.hkbdst.cleaning.RuleErrorCode;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;

import java.util.Collections;
import java.util.List;

/**
 * 规则执行管道 —— 引擎的核心。移植自 DataX 
 * {@code com.alibaba.datax.core.transport.transformer.TransformerExchanger#doTransformer}。
 *
 * 执行模型（与 DataX 一致，短路语义）：
 * <pre>
 *   record → 规则[0] → 规则[1] → 规则[2] → ... → 输出
 *              │          │
 *              └─ 返回 null 或抛异常时立即短路，后续规则不再执行
 * </pre>
 *
 * 三种出口：
 * <ul>
 *   <li>PASSED：全部规则返回非空 record；</li>
 *   <li>FILTERED：某规则返回 null，业务预期内丢弃，不算错误；</li>
 *   <li>FAILED：某规则抛异常，按该规则 {@link OnError} 策略处理。</li>
 * </ul>
 *
 * 相对 DataX 的改造：
 * <ul>
 *   <li>去掉 {@code ClassLoaderSwapper}（不加载外部 jar 规则）；</li>
 *   <li>去掉 columnIndex 越界的延迟校验 —— 本平台在构造引擎时已有 schema，越界在构造期即抛。</li>
 * </ul>
 */
public class RulePipeline {

    private final List<RuleExecution> executions;

    public RulePipeline(List<RuleExecution> executions) {
        this.executions = null == executions
                ? Collections.<RuleExecution>emptyList() : executions;
    }

    public List<RuleExecution> getExecutions() {
        return this.executions;
    }

    /**
     * 对单行记录执行整条规则链。
     */
    public Outcome process(Record record) {
        if (this.executions.isEmpty()) {
            return Outcome.passed(record);
        }

        Record result = record;
        for (RuleExecution exec : this.executions) {
            try {
                result = exec.getRule().evaluate(result, exec.getFinalParas());
            } catch (Exception e) {
                String message = String.format("rule(%s) has Exception(%s)", exec.getRuleName(), e.getMessage());
                OnError onError = exec.getOnError();
                if (OnError.FAIL == onError) {
                    throw (e instanceof CleaningException) ? (CleaningException) e
                            : CleaningException.as(RuleErrorCode.RULE_RUN_EXCEPTION, message, e);
                }
                if (OnError.DIRTY == onError) {
                    return Outcome.failed(exec.getRuleName(), message, e);
                }
                // OnError.SKIP：忽略本条规则的异常，保留当前值继续执行后续规则
            }

            if (null == result) {
                return Outcome.filtered(exec.getRuleName());
            }
        }
        return Outcome.passed(result);
    }

    /**
     * 单行执行结果。
     */
    public static class Outcome {

        public enum Status {
            /**
             * 通过
             */
            PASSED,
            /**
             * 被规则过滤（业务预期内丢弃）
             */
            FILTERED,
            /**
             * 执行失败（脏数据）
             */
            FAILED
        }

        private final Status status;
        private final Record record;
        private final String ruleName;
        private final String message;
        private final Throwable cause;

        private Outcome(Status status, Record record, String ruleName, String message, Throwable cause) {
            this.status = status;
            this.record = record;
            this.ruleName = ruleName;
            this.message = message;
            this.cause = cause;
        }

        public static Outcome passed(Record record) {
            return new Outcome(Status.PASSED, record, null, null, null);
        }

        public static Outcome filtered(String ruleName) {
            return new Outcome(Status.FILTERED, null, ruleName, null, null);
        }

        public static Outcome failed(String ruleName, String message, Throwable cause) {
            return new Outcome(Status.FAILED, null, ruleName, message, cause);
        }

        public Status getStatus() {
            return status;
        }

        public Record getRecord() {
            return record;
        }

        public String getRuleName() {
            return ruleName;
        }

        public String getMessage() {
            return message;
        }

        public Throwable getCause() {
            return cause;
        }
    }
}
