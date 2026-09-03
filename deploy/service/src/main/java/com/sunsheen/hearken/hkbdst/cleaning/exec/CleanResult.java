package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.model.Record;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 一次清洗任务的汇总结果。 
 *
 * 恒等式（与 DataX 统计口径一致）：
 * {@code totalIn = passedCount + filteredCount + failedCount}
 *
 * 注意：ETL 执行器在全量模式下不应使用 {@link #getPassed()} 累积结果（会撑爆内存），
 * 而应使用流式接口把通过的行直接消费掉；{@code passed} 仅在试跑预览等小数据量场景使用。
 */
public class CleanResult {

    private final List<Record> passed = new ArrayList<Record>();
    private final List<DirtyRecord> dirty = new ArrayList<DirtyRecord>();

    private long totalIn;
    private long filteredCount;
    private long failedCount;
    private long elapsedNanos;

    public void setTotalIn(long totalIn) {
        this.totalIn = totalIn;
    }

    public void setFilteredCount(long filteredCount) {
        this.filteredCount = filteredCount;
    }

    public void setFailedCount(long failedCount) {
        this.failedCount = failedCount;
    }

    public void setElapsedNanos(long elapsedNanos) {
        this.elapsedNanos = elapsedNanos;
    }

    public List<Record> getPassed() {
        return passed;
    }

    public List<DirtyRecord> getDirty() {
        return dirty;
    }

    public long getTotalIn() {
        return totalIn;
    }

    public long getPassedCount() {
        return passed.size();
    }

    public long getFilteredCount() {
        return filteredCount;
    }

    public long getFailedCount() {
        return failedCount;
    }

    public long getElapsedNanos() {
        return elapsedNanos;
    }

    public long getElapsedMillis() {
        return elapsedNanos / 1_000_000L;
    }

    public List<Record> unmodifiablePassed() {
        return Collections.unmodifiableList(passed);
    }

    /**
     * 人类可读摘要，风格对齐 DataX 的任务汇总日志。
     */
    public String summary() {
        return String.format(
                "清洗输入总数: %d%n清洗通过总数: %d%n清洗过滤总数: %d%n清洗脏数据总数: %d%n清洗总耗时(ms): %.3f",
                totalIn, getPassedCount(), filteredCount, failedCount, elapsedNanos / 1_000_000.0);
    }

    @Override
    public String toString() {
        return summary();
    }
}
