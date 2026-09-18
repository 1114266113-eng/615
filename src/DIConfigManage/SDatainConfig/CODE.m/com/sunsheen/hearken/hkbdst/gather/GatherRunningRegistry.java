package com.sunsheen.hearken.hkbdst.gather;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.extern.slf4j.Slf4j;

/** 采集任务运行中登记：供定时触发判断是否跳过；计数式（支持并发运行），仅进程内有效 */
@Slf4j
public final class GatherRunningRegistry {

    /** 僵尸标记阈值：超过该时长未释放视为异常残留，判定为未运行 */
    private static final long STALE_MILLIS = 3 * 60 * 60 * 1000L;

    private static final Map<String, Running> RUNNING = new ConcurrentHashMap<>();

    private GatherRunningRegistry() {
    }

    /** 登记一次运行开始（并发运行时计数累加，不阻塞） */
    public static void register(String inDbConfigId) {
        if (isBlank(inDbConfigId)) {
            return;
        }
        RUNNING.compute(inDbConfigId, (key, running) -> {
            Running current = running == null ? new Running() : running;
            if (current.count.get() <= 0) {
                current.firstStart = System.currentTimeMillis();
            }
            current.count.incrementAndGet();
            return current;
        });
    }

    /** 登记一次运行结束（计数归零则移除，避免无界增长） */
    public static void release(String inDbConfigId) {
        if (isBlank(inDbConfigId)) {
            return;
        }
        RUNNING.computeIfPresent(inDbConfigId, (key, running) -> {
            if (running.count.decrementAndGet() <= 0) {
                return null;
            }
            return running;
        });
    }

    /** 该任务是否正在采集；超过僵尸阈值则视为未运行并清理残留标记 */
    public static boolean isRunning(String inDbConfigId) {
        if (isBlank(inDbConfigId)) {
            return false;
        }
        Running running = RUNNING.get(inDbConfigId);
        if (running == null) {
            return false;
        }
        if (System.currentTimeMillis() - running.firstStart > STALE_MILLIS) {
            RUNNING.remove(inDbConfigId, running);
            log.warn("采集运行中标记超过 {} 小时未释放，按残留标记清理：in_db_config_id={}", STALE_MILLIS / 3600000, inDbConfigId);
            return false;
        }
        return true;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 单任务的运行中计数与首次开始时间 */
    private static final class Running {
        private final AtomicInteger count = new AtomicInteger();
        private volatile long firstStart = System.currentTimeMillis();
    }
}
