package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

/**
 * Shell 节点执行器（设计三期）：把脚本写成临时文件，用配置的 shell 解释器执行。
 *
 * <p>与 Python / PySpark 使用同一套数据契约（{@link DevScriptOutputs}）：
 * {@code DEV_INPUTS_FILE} 提供上游输出清单，{@code DEV_OUTPUT_FILE} 交给脚本写产物，
 * 按 {@code output_provider} 登记 value / inline / file 输出。
 *
 * <p>解释器默认 {@code bash}（Windows 下需已安装 Git Bash / WSL 并可从 PATH 找到）；
 * 可通过 {@code dev.shell.executable} 指定绝对路径。找不到解释器时明确失败
 * （{@code RUNTIME_NOT_DEPLOYED}），与平台其它脚本类节点口径一致。
 */
@Service("DevShellNodeExecutor")
public class ShellNodeExecutor implements DevNodeExecutor {

    private static final Logger logger = LoggerFactory.getLogger(ShellNodeExecutor.class);

    private static final int TAIL_LINES = 20;
    private static final long KILL_GRACE_SECONDS = 5L;
    private static final long READER_JOIN_SECONDS = 5L;

    private static final boolean WINDOWS =
            System.getProperty("os.name", "").toLowerCase().contains("win");

    @Value("${dev.shell.executable:}")
    private String shellExecutable;

    @Value("${dev.shell.work-dir:}")
    private String workDir;

    @Value("${dev.flow.output-inline-max-rows:1000}")
    private int inlineMaxRows = 1000;

    @Value("${dev.flow.output-inline-max-bytes:1048576}")
    private long inlineMaxBytes = 1024 * 1024;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Override
    public boolean supports(String nodeType) {
        return DevNodeConstants.SHELL.equals(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String script = ctx.getTask().getCodeContent();
        if (script == null || script.trim().isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "节点未填写脚本，无法执行");
        }
        String executable = resolveExecutable();
        if (!isAvailable(executable)) {
            String message = "未检测到 Shell 解释器[" + executable + "]：请安装 bash，"
                    + "或在 application.yml 配置「dev.shell.executable」为解释器绝对路径";
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        Path scriptFile;
        Path inputsFile = null;
        Path outputFile = null;
        try {
            scriptFile = writeScript(ctx, ctx.resolvePlaceholders(script));
            inputsFile = DevScriptOutputs.createFile(workDir, prefix(ctx) + "-in", ".json");
            outputFile = DevScriptOutputs.createFile(workDir, prefix(ctx) + "-out", ".json");
        } catch (Exception e) {
            String message = "写入临时 Shell 脚本/数据文件失败：" + rootMessage(e);
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        boolean keepOutputFile = DevNodeConstants.OUTPUT_PROVIDER_FILE
                .equalsIgnoreCase(ctx.getTask().getOutputProvider());
        try {
            return run(ctx, executable, scriptFile, script, inputsFile, outputFile);
        } catch (Throwable t) {
            String message = "Shell 脚本执行异常：" + rootMessage(t);
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        } finally {
            deleteQuietly(scriptFile);
            DevScriptOutputs.deleteQuietly(inputsFile);
            if (!keepOutputFile) {
                DevScriptOutputs.deleteQuietly(outputFile);
            }
        }
    }

    private DevNodeResult run(DevNodeContext ctx, String executable, Path scriptFile, String script,
                              Path inputsFile, Path outputFile) {
        List<String> command = new ArrayList<>();
        command.add(executable);
        command.add(scriptFile.toString());
        if (ctx.getBizDate() != null && !ctx.getBizDate().isEmpty()) {
            command.add(ctx.getBizDate());
        }
        if (ctx.getRunBatch() != null && !ctx.getRunBatch().isEmpty()) {
            command.add(ctx.getRunBatch());
        }
        int timeoutSeconds = ctx.getTask().timeoutSeconds();
        ctx.info("执行方式：本地 Shell 进程；脚本文件 " + scriptFile);
        ctx.info("执行命令：" + String.join(" ", command));

        Process process;
        try {
            ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
            DevScriptOutputs.injectInputs(ctx, script, pb.environment(), inputsFile);
            DevScriptOutputs.injectOutput(ctx.getTask(), pb.environment(), outputFile);
            process = pb.start();
        } catch (IOException e) {
            String message = "无法启动 Shell 进程[" + executable + "]：" + rootMessage(e);
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        StreamReader reader = new StreamReader(process, ctx, resolveCharset());
        Thread readerThread = new Thread(reader, "dev-shell-log-" + ctx.getTask().getTaskId());
        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished;
        try {
            finished = timeoutSeconds > 0
                    ? process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                    : await(process);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            killTree(process);
            joinQuietly(readerThread);
            String message = "节点执行被中断（通常为流程层等待超时），已终止 Shell 进程";
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        }
        if (!finished) {
            killTree(process);
            joinQuietly(readerThread);
            String message = "Shell 脚本执行超时（超时 " + ctx.getTask().getTimeoutValue() + " "
                    + ctx.getTask().getTimeoutUnit() + "），已终止进程";
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        }

        joinQuietly(readerThread);
        int exitCode = process.exitValue();
        if (exitCode != 0) {
            String tail = reader.tailText();
            String message = "Shell 脚本退出码 " + exitCode + "，节点执行失败"
                    + (tail.isEmpty() ? "" : "：" + tail);
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }
        ctx.info("Shell 脚本执行成功：exit_code=0");

        List<DevNodeOutput> outputs;
        try {
            outputs = DevScriptOutputs.readOutputs(ctx, outputFile, reader.tailLines(),
                    inlineMaxRows, inlineMaxBytes);
        } catch (RuntimeException e) {
            ctx.error("读取脚本输出失败：" + e.getMessage());
            return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, e.getMessage());
        }
        for (DevNodeOutput output : outputs) {
            ctx.declareOutput(output);
            if (ctx.hasRunContext() && ctx.getExecutionToken() != null) {
                try {
                    outputStore.insert(output);
                } catch (RuntimeException e) {
                    ctx.warn("登记节点输出失败（不影响执行结果）：" + e.getMessage());
                }
            }
        }
        return DevNodeResult.ok(0, 0, DevNodeResult.metrics(
                "exit_code", exitCode,
                "timeout_sec", timeoutSeconds,
                "outputs", outputs.size(),
                "command", String.join(" ", command)), ctx.getDeclaredOutputs());
    }

    private String resolveExecutable() {
        if (shellExecutable != null && !shellExecutable.trim().isEmpty()) {
            return shellExecutable.trim();
        }
        if (WINDOWS) {
            for (String candidate : new String[] { "bash", "sh" }) {
                if (isAvailable(candidate)) {
                    return candidate;
                }
            }
            return "bash";
        }
        return Files.isRegularFile(Paths.get("/bin/bash")) ? "/bin/bash" : "sh";
    }

    private boolean isAvailable(String executable) {
        if (executable == null || executable.trim().isEmpty()) {
            return false;
        }
        String clean = executable.trim();
        if (clean.contains("/") || clean.contains("\\")) {
            return Files.isRegularFile(Paths.get(clean));
        }
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.trim().isEmpty()) {
            return false;
        }
        String[] extensions = WINDOWS ? new String[] { ".exe", ".cmd", ".bat", "" } : new String[] { "" };
        for (String dir : pathEnv.split(Pattern.quote(File.pathSeparator))) {
            if (dir == null || dir.trim().isEmpty()) {
                continue;
            }
            for (String ext : extensions) {
                try {
                    if (Files.isRegularFile(Paths.get(dir.trim(), clean + ext))) {
                        return true;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    private Path writeScript(DevNodeContext ctx, String script) throws IOException {
        String configured = workDir == null ? "" : workDir.trim();
        Path dir = configured.isEmpty()
                ? Paths.get(System.getProperty("java.io.tmpdir"), "bdst-dev-shell")
                : Paths.get(configured);
        Files.createDirectories(dir);
        Path file = Files.createTempFile(dir, prefix(ctx) + "-", ".sh");
        Files.writeString(file, script, StandardCharsets.UTF_8);
        return file;
    }

    private String prefix(DevNodeContext ctx) {
        String raw = ctx.getTask() == null ? "" : ctx.getTask().getCatalogId();
        String safe = raw == null ? "node" : raw.replaceAll("[^0-9A-Za-z_-]", "_");
        if (safe.isEmpty()) {
            safe = "node";
        }
        return safe.length() > 40 ? safe.substring(0, 40) : safe;
    }

    private Charset resolveCharset() {
        if (WINDOWS) {
            String nativeEncoding = System.getProperty("native.encoding");
            if (nativeEncoding != null) {
                try {
                    return Charset.forName(nativeEncoding);
                } catch (Exception ignored) {
                }
            }
        }
        return StandardCharsets.UTF_8;
    }

    private boolean await(Process process) throws InterruptedException {
        process.waitFor();
        return true;
    }

    private void killTree(Process process) {
        List<ProcessHandle> children = process.descendants().toList();
        process.destroy();
        children.forEach(ProcessHandle::destroy);
        try {
            if (!process.waitFor(KILL_GRACE_SECONDS, TimeUnit.SECONDS)) {
                children.forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            children.forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
        }
    }

    private void joinQuietly(Thread thread) {
        try {
            thread.join(TimeUnit.SECONDS.toMillis(READER_JOIN_SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            logger.debug("Shell 临时脚本删除失败：{}", file, e);
        }
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    /** 子进程输出读取：边读边写日志，尾部保留若干行供 JSON 兜底解析 */
    private static final class StreamReader implements Runnable {
        private final Process process;
        private final DevNodeContext ctx;
        private final Charset charset;
        private final Deque<String> tail = new ArrayDeque<>();

        private StreamReader(Process process, DevNodeContext ctx, Charset charset) {
            this.process = process;
            this.ctx = ctx;
            this.charset = charset == null ? StandardCharsets.UTF_8 : charset;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), charset))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    tail.addLast(line);
                    while (tail.size() > TAIL_LINES) {
                        tail.removeFirst();
                    }
                    synchronized (ctx) {
                        ctx.info(line);
                    }
                }
            } catch (IOException e) {
                logger.debug("Shell 子进程输出读取结束：{}", e.getMessage());
            }
        }

        private String tailText() {
            return String.join("\n", tail);
        }

        private List<String> tailLines() {
            return new ArrayList<>(tail);
        }
    }
}
