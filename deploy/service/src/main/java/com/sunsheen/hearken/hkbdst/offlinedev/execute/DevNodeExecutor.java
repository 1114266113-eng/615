package com.sunsheen.hearken.hkbdst.offlinedev.execute;

/**
 * 节点执行器：一种 {@code node_type} 一个实现，新增执行能力 = 新增一个实现类。
 *
 * <p>这是「DAG 调度骨架」与「节点怎么真正跑」之间的唯一接口（设计 §5.1、§5.4）：
 * 骨架负责拓扑序、并发、重试、超时、状态流转与日志，执行器只负责「这一类节点怎么跑」。
 * 例如本期 {@code python / shell} 落「未部署执行运行时」失败（{@code pyspark} 由
 * {@code SparkNodeExecutor} 走本地 spark-submit 执行），将来接入执行 Agent 时
 * 只需把工厂里剩下这几类的实现类换成 {@code AgentNodeExecutor}，骨架一行不用改。
 *
 * <p>约定：实现类不要自己写 {@code bdst_dev_node_run} 的状态、也不要把异常抛出去，
 * 失败一律通过 {@link DevNodeResult#fail(String, String)} 返回（骨架负责隔离异常与落库）。
 */
public interface DevNodeExecutor {

    /** 是否支持该节点类型 */
    boolean supports(String nodeType);

    /** 执行一个节点 */
    DevNodeResult execute(DevNodeContext ctx);
}
