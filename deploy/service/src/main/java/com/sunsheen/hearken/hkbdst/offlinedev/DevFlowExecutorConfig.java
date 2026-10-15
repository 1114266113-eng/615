package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 离线开发专用线程池（设计 §5.6）。
 *
 * <p>为什么不复用既有的 {@code taskExecutor}：它已经被 Excel 导入、数据采集占用，
 * 而一个离线开发流程会连占多个线程（流程线程 + 同层多个节点线程），混用会把导入任务饿死。
 *
 * <p>为什么要<b>两个</b>池（比设计 §5.6 多一个）：流程线程会阻塞等待同层节点的执行结果，
 * 如果节点任务提交到流程线程所在的同一个池，一旦池内线程都被流程占满，节点任务只能排队，
 * 流程线程却在等它们 —— 自我死锁。所以：
 * <ul>
 *   <li>{@code devFlowExecutor}：流程级（core 2 / max 8 / queue 100），拒绝策略 Abort，
 *       池满时实例直接置失败并提示，而不是让 HTTP 请求线程去跑整条流程；</li>
 *   <li>{@code devFlowNodeExecutor}：节点级（core 4 / max 16 / queue 200），拒绝策略 CallerRuns，
 *       池满时由流程线程自己执行该节点，最坏只是退化串行，不会丢任务也不会死锁。</li>
 * </ul>
 * 同层真正的并发度由 {@code dev.flow.max-parallel}（默认 4）的信号量控制——目标库连接数是硬约束，
 * 节点池开大只是为了让不同流程之间可以并行。
 */
@Configuration
public class DevFlowExecutorConfig {

    /** 流程级线程池：一次流程运行占一个线程 */
    @Bean("devFlowExecutor")
    public ThreadPoolTaskExecutor devFlowExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("dev-flow-executor-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        return executor;
    }

    /** 节点级线程池：同层节点并发执行用 */
    @Bean("devFlowNodeExecutor")
    public ThreadPoolTaskExecutor devFlowNodeExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("dev-flow-node-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
