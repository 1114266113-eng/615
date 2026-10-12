package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.List;

import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

/**
 * 未部署执行运行时：{@code python / pyspark / shell} 三类节点本期明确失败（Q4，设计 §5.4）。
 *
 * <p>平台是「Spring Boot + 多数据源 JDBC」的 Web 应用，仓库里没有任何大数据运行时
 * （Spark / Hive / YARN / Livy 全无命中），也没有 {@code ProcessBuilder} / {@code Runtime.exec}
 * 这类本地进程执行代码——所以这三类节点在本期<b>不可能真的跑起来</b>。
 *
 * <p>做成一个「实现类」而不是抛异常，是为了让失败原因可读、可过滤：流程不会因为一个 Shell 节点
 * 使整个链路变成一团「未知错误」，运行结果面板上看到的是「当前平台未部署 Python / Spark / Shell
 * 执行运行时，节点未执行」（{@code error_code=RUNTIME_NOT_DEPLOYED}）。将来接入执行 Agent 时，
 * 把工厂里这三类的实现替成 {@code AgentNodeExecutor} 即可，DAG 骨架不动。
 */
@Service("DevUnsupportedNodeExecutor")
public class UnsupportedNodeExecutor implements DevNodeExecutor {

    /** 本期没有执行运行时的节点类型 */
    private static final List<String> UNSUPPORTED_TYPES = List.of(
            DevNodeConstants.PYTHON, DevNodeConstants.PYSPARK, DevNodeConstants.SHELL);

    @Override
    public boolean supports(String nodeType) {
        return UNSUPPORTED_TYPES.contains(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String nodeType = ctx.getTask().getNodeType();
        String message = "当前平台未部署 " + label(nodeType) + " 执行运行时，节点未执行";
        ctx.warn(message);
        ctx.info("节点类型：" + nodeType + "，脚本长度：" + length(ctx.getTask().getCodeContent()) + " 字符");
        return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
    }

    private String label(String nodeType) {
        if (DevNodeConstants.PYTHON.equals(nodeType)) {
            return "Python";
        }
        if (DevNodeConstants.PYSPARK.equals(nodeType)) {
            return "PySpark（Spark）";
        }
        if (DevNodeConstants.SHELL.equals(nodeType)) {
            return "Shell";
        }
        return nodeType;
    }

    private int length(String text) {
        return text == null ? 0 : text.length();
    }
}
