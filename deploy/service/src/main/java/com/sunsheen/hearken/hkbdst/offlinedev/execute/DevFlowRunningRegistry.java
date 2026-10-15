package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 流程运行中登记（进程内，模式与 {@code GatherRunningRegistry} 一致）：计数式（支持并发运行）+ 僵尸阈值。
 *
 * <p>它只做<b>同进程内的即时防抖</b>：重复点击运行、重跑与运行撞车、同一实例被两个线程捞起。
 * 重启即失忆，所以主防线是数据库里的「同一流程已有 waiting / running 实例」校验
 * （{@code FlowMonitor.selectRunningFlowRunByFlow}）与实例级 CAS（设计 §5.6）；僵尸实例由
 * {@code DevFlowStartupRecovery} 在启动时清理（§5.8 B5）。
 */
public final class DevFlowRunningRegistry {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowRunningRegistry.class);

    /** 僵尸标记阈值：超过该时长未释放视为异常残留，判定为未运行 */
    private static final long STALE_MILLIS = 3 * 60 * 60 * 1000L;

    private static final Map<String, Running> RUNNING = new ConcurrentHashMap<>();

    private DevFlowRunningRegistry() {
    }

    /** 登记一次运行开始（并发运行时计数累加，不阻塞） */
    public static void register(String flowId) {
        if (isBlank(flowId)) {
            return;
        }
        RUNNING.compute(flowId, (key, running) -> {
            Running current = running == null ? new Running() : running;
            if (current.count.get() <= 0) {
                current.firstStart = System.currentTimeMillis();
            }
            current.count.incrementAndGet();
            return current;
        });
    }

    /** 登记一次运行结束（计数归零则移除，避免无界增长） */
    public static void release(String flowId) {
        if (isBlank(flowId)) {
            return;
        }
        RUNNING.computeIfPresent(flowId, (key, running) -> running.count.decrementAndGet() <= 0 ? null : running);
    }

    /** 该流程是否正在运行；超过僵尸阈值则视为未运行并清理残留标记 */
    public static boolean isRunning(String flowId) {
        if (isBlank(flowId)) {
            return false;
        }
        Running running = RUNNING.get(flowId);
        if (running == null) {
            return false;
        }
        if (System.currentTimeMillis() - running.firstStart > STALE_MILLIS) {
            RUNNING.remove(flowId, running);
            logger.warn("流程运行中标记超过 {} 小时未释放，按残留标记清理：flow_id={}",
                    STALE_MILLIS / 3600000, flowId);
            return false;
        }
        return true;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 单流程的运行中计数与首次开始时间 */
    private static final class Running {
        private final AtomicInteger count = new AtomicInteger();
        private volatile long firstStart = System.currentTimeMillis();
    }
}
