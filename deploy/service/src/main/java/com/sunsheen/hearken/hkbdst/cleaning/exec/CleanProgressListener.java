package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.component.CleanTaskExecutorComponent.CleanStats;

/**
 * 清洗进度回调。由执行器在执行过程中驱动，由运行器实现（节流落库 + 取消判定）。
 *
 * 存在的意义是解耦：执行器只负责跑规则链，不认识实例表、不认识 HTTP 请求；
 * 运行器负责落库与停止控制，不认识规则引擎。二者只通过这个契约通信，便于各自单独测试。
 *
 * 调用时序：
 * <pre>
 *   onStart(sourceTable, targetTable, estimateTotal)   // 连接就绪、开始读源表之前
 *     → onProgress(...)  每处理完一页
 *     → isStopRequested()  每页边界询问一次
 *     → ...
 *   执行结束（成功 / 失败 / 被停止），由运行器读取返回的 {@link CleanStats} 收尾
 * </pre>
 */
public interface CleanProgressListener {

    /**
     * 什么都不做的空实现。同步执行（不关心进度、不可停止）时使用，
     * 让执行器内部无需到处判空。
     */
    CleanProgressListener NO_OP = new CleanProgressListener() {
        @Override
        public void onStart(String sourceTable, String targetTable, long estimateTotal) {
            // no-op
        }

        @Override
        public void onProgress(long processed, long passed, long filtered, long failed) {
            // no-op
        }

        @Override
        public boolean isStopRequested() {
            return false;
        }
    };

    /**
     * 开始执行：连接已就绪、目标表校验已通过、即将开始读源表。
     *
     * @param sourceTable   源物理表名
     * @param targetTable   目标物理表名
     * @param estimateTotal 估算总行数（来自 {@code information_schema.TABLES.TABLE_ROWS}，
     *                      作为进度百分比的分母；0 表示取不到，此时只展示已处理行数）
     */
    void onStart(String sourceTable, String targetTable, long estimateTotal);

    /**
     * 每处理完一页上报一次。
     *
     * @param processed 已处理行数（源端已读行数 = passed + filtered + failed）
     * @param passed    通过并写入目标库的行数
     * @param filtered  被条件过滤丢弃的行数
     * @param failed    脏数据行数
     */
    void onProgress(long processed, long passed, long filtered, long failed);

    /**
     * 是否已请求停止。执行器在每页循环边界调用；返回 true 时执行器
     * 会先 flush 掉已累积的批次（保证已处理行不丢），然后优雅退出。
     */
    boolean isStopRequested();
}
