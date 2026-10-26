package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.List;

import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

/**
 * 未部署执行运行时：{@code shell} 节点本期明确失败（Q4，设计 §5.4）。
 *
 * <p>平台是「Spring Boot + 多数据源 JDBC」的 Web 应用，本期未部署 Shell 执行 Agent。
 * {@code pyspark} 由 {@link SparkNodeExecutor} 承接；{@code python} 由 {@link PythonNodeExecutor} 承接。
 *
 * <p>做成一个「实现类」而不是抛异常，是为了让失败原因可读、可过滤：流程不会因为一个 Shell 节点
 * 使整个链路变成一团「未知错误」，运行结果面板上看到的是「当前平台未部署 Shell
 * 执行运行时，节点未执行」（{@code error_code=RUNTIME_NOT_DEPLOYED}）。
 */
@Service("DevUnsupportedNodeExecutor")
public class UnsupportedNodeExecutor implements DevNodeExecutor {

    /** 没有专门执行器的节点类型（Shell 已由 ShellNodeExecutor 承接，这里只做未知类型兜底） */
    private static final List<String> UNSUPPORTED_TYPES = List.of();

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
        if (DevNodeConstants.SHELL.equals(nodeType)) {
            return "Shell";
        }
        return nodeType;
    }

    private int length(String text) {
        return text == null ? 0 : text.length();
    }
}
