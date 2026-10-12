package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 节点执行器工厂：按 {@code node_type} 分派到具体执行器（设计 §5.4）。
 *
 * <p>支持列表由 Spring 注入（{@code List<DevNodeExecutor>}），所以「新增一种执行能力」
 * 只需要新增一个 {@code @Service} 实现类，工厂与调度骨架都不用改。
 * {@link UnsupportedNodeExecutor} 作为兜底始终排在最后，保证任何节点类型都有一个明确的执行结果。
 */
@Service("DevNodeExecutorFactory")
public class DevNodeExecutorFactory {

    private static final Logger logger = LoggerFactory.getLogger(DevNodeExecutorFactory.class);

    private final List<DevNodeExecutor> executors;
    private final UnsupportedNodeExecutor fallback;

    @Autowired
    public DevNodeExecutorFactory(List<DevNodeExecutor> executors, UnsupportedNodeExecutor fallback) {
        this.executors = executors;
        this.fallback = fallback;
    }

    /** 取节点类型对应的执行器（没有匹配实现时返回「未部署运行时」兜底实现） */
    public DevNodeExecutor of(String nodeType) {
        for (DevNodeExecutor executor : executors) {
            if (executor == fallback) {
                continue;
            }
            if (executor.supports(nodeType)) {
                return executor;
            }
        }
        if (!fallback.supports(nodeType)) {
            logger.debug("节点类型[{}]没有专门实现，按「未部署执行运行时」处理", nodeType);
        }
        return fallback;
    }
}
