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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

/**
 * Python 节点执行器：{@code python} 节点在平台服务所在机器上以<b>本地 Python 进程</b>方式执行脚本。
 *
 * <p><b>执行链路</b>：
 * 校验 Python 解释器 → 替换脚本占位符（{@code ${bizdate}} 等）→ 写临时 {@code .py} 文件
 * → 注入数据源等环境变量（如达梦 {@code DM_USER} / {@code DM_PASSWORD} / {@code DM_HOST}）
 * → {@code ProcessBuilder} 启动 Python 进程（stdout/stderr 合并，禁用 Python 输出缓冲）
 * → 独立读线程流式按平台字符集写节点日志 → 等待进程退出 → 退出码 0 成功，非 0 失败。
 */
@Service("DevPythonNodeExecutor")
public class PythonNodeExecutor implements DevNodeExecutor {

    private static final Logger logger = LoggerFactory.getLogger(PythonNodeExecutor.class);

    private static final int TAIL_LINES = 20;
    private static final long KILL_GRACE_SECONDS = 5L;
    private static final long READER_JOIN_SECONDS = 5L;

    private static final boolean WINDOWS =
            System.getProperty("os.name", "").toLowerCase().contains("win");

    /** Python 可执行文件路径（留空则优先检测 D:\Python311\python.exe 或从系统 PATH 查找） */
    @Value("${dev.python.executable:}")
    private String pythonExecutable;

    /** 临时脚本目录，留空使用系统临时目录 */
    @Value("${dev.python.work-dir:}")
    private String workDir;

    /** 控制台输出字符集（留空自动适配：Windows 默认为 native.encoding/GBK，Linux 默认 UTF-8） */
    @Value("${dev.python.charset:}")
    private String charset;

    /** 单次执行写入节点日志的内存上限（字符数，<=0 表示不限制） */
    @Value("${dev.python.max-log-chars:262144}")
    private int maxLogChars;

    /** 默认主库 JDBC URL，用于提取达梦主机和端口注入环境变量 */
    @Value("${hearken.database.default.url:jdbc:dm://172.18.1.121:30536/hkbdst_db}")
    private String defaultDbUrl;

    /** 默认主库账号，注入环境变量 DM_USER */
    @Value("${hearken.database.default.username:hkbdst_db}")
    private String defaultDbUser;

    /** 默认主库密码，注入环境变量 DM_PASSWORD */
    @Value("${hearken.database.default.password:Hk@2026#b!*Test}")
    private String defaultDbPassword;

    /** 内联输出最大行数 / 字节数（与 SQL 输出同一套口径） */
    @Value("${dev.flow.output-inline-max-rows:1000}")
    private int inlineMaxRows = 1000;

    @Value("${dev.flow.output-inline-max-bytes:1048576}")
    private long inlineMaxBytes = 1024 * 1024;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Override
    public boolean supports(String nodeType) {
        return DevNodeConstants.PYTHON.equals(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String script = ctx.getTask().getCodeContent();
        if (script == null || script.trim().isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "节点未填写脚本，无法执行");
        }

        String executable = resolveExecutable();
        if (!isExecutableAvailable(executable)) {
            String message = "未检测到 Python 解释器[" + executable + "]。"
                    + "请检查本机是否已安装 Python 环境，或在 application.yml 中配置「dev.python.executable」为 python.exe 的绝对路径。";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        Path scriptFile;
        Path inputsFile = null;
        Path outputFile = null;
        try {
            scriptFile = writeScript(ctx, ctx.resolvePlaceholders(script));
            // 三期：上游输出清单 + 本节点输出文件（脚本按 provider 写入）
            inputsFile = DevScriptOutputs.createFile(workDir, safePrefix(ctx.getTask().getCatalogId()) + "-in", ".json");
            outputFile = DevScriptOutputs.createFile(workDir, safePrefix(ctx.getTask().getCatalogId()) + "-out", ".json");
        } catch (Exception e) {
            String message = "写入临时脚本/数据文件失败：" + rootMessage(e);
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        boolean keepOutputFile = DevNodeConstants.OUTPUT_PROVIDER_FILE
                .equalsIgnoreCase(ctx.getTask().getOutputProvider());
        try {
            return runPython(ctx, executable, scriptFile, script, inputsFile, outputFile);
        } catch (Throwable t) {
            String message = "Python 脚本执行异常：" + rootMessage(t);
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        } finally {
            deleteQuietly(scriptFile);
            DevScriptOutputs.deleteQuietly(inputsFile);
            if (!keepOutputFile) {
                DevScriptOutputs.deleteQuietly(outputFile);
            }
        }
    }

    private DevNodeResult runPython(DevNodeContext ctx, String executable, Path scriptFile, String script,
                                    Path inputsFile, Path outputFile) {
        List<String> command = new ArrayList<>();
        command.add(executable);
        command.add(scriptFile.toString());
        // 传入 bizDate 与 runBatch 参数供 sys.argv[1], sys.argv[2] 使用
        if (ctx.getBizDate() != null && !ctx.getBizDate().isEmpty()) {
            command.add(ctx.getBizDate());
        }
        if (ctx.getRunBatch() != null && !ctx.getRunBatch().isEmpty()) {
            command.add(ctx.getRunBatch());
        }

        int timeoutSeconds = ctx.getTask().timeoutSeconds();
        log(ctx, LEVEL_INFO, "执行方式：本地 Python 进程；脚本文件 " + scriptFile);
        log(ctx, LEVEL_INFO, "执行命令：" + oneLine(String.join(" ", command)));

        Process process;
        try {
            ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
            ensureEnvironment(pb.environment(), executable, ctx, script, inputsFile, outputFile);
            process = pb.start();
        } catch (IOException e) {
            String message = "无法启动 Python 进程[" + executable + "]：" + rootMessage(e);
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        Charset procCharset = resolveProcessCharset();
        StreamReader reader = new StreamReader(process, ctx, maxLogChars, procCharset);
        Thread readerThread = new Thread(reader, "dev-python-log-" + ctx.getTask().getTaskId());
        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished;
        try {
            finished = timeoutSeconds > 0
                    ? process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                    : awaitProcess(process);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            killTree(process);
            joinQuietly(readerThread);
            String message = "节点执行被中断（通常为流程层等待超时），已终止 Python 进程";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        }

        if (!finished) {
            killTree(process);
            joinQuietly(readerThread);
            String message = "Python 脚本执行超时（超时 " + ctx.getTask().getTimeoutValue() + " "
                    + ctx.getTask().getTimeoutUnit() + "），已终止进程";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        }

        joinQuietly(readerThread);
        int exitCode = process.exitValue();
        String truncatedNote = reader.isTruncated()
                ? "（子进程输出超过 " + maxLogChars + " 字符，节点日志已截断）"
                : "";
        if (exitCode == 0) {
            log(ctx, LEVEL_INFO, "Python 脚本执行成功：exit_code=0" + truncatedNote);
            List<DevNodeOutput> outputs;
            try {
                outputs = DevScriptOutputs.readOutputs(ctx, outputFile, reader.tailLines(),
                        inlineMaxRows, inlineMaxBytes);
            } catch (RuntimeException e) {
                log(ctx, LEVEL_ERROR, "读取脚本输出失败：" + e.getMessage());
                return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, e.getMessage());
            }
            for (DevNodeOutput output : outputs) {
                ctx.declareOutput(output);
                if (ctx.hasRunContext() && ctx.getExecutionToken() != null) {
                    try {
                        outputStore.insert(output);
                    } catch (RuntimeException e) {
                        log(ctx, LEVEL_WARN, "登记节点输出失败（不影响执行结果）：" + e.getMessage());
                    }
                }
            }
            return DevNodeResult.ok(0, 0, DevNodeResult.metrics(
                    "exit_code", exitCode,
                    "timeout_sec", timeoutSeconds,
                    "outputs", outputs.size(),
                    "command", String.join(" ", command)), ctx.getDeclaredOutputs());
        }

        String tail = reader.tailText();
        String message = "Python 进程退出码 " + exitCode + "，节点执行失败" + truncatedNote
                + (tail.isEmpty() ? "" : "：" + tail);
        log(ctx, LEVEL_ERROR, message);
        return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
    }

    /** 注入 Python 无缓冲环境、上游输入清单、输出文件以及达梦数据源连接变量 */
    private void ensureEnvironment(Map<String, String> env, String executable, DevNodeContext ctx,
                                   String script, Path inputsFile, Path outputFile) {
        // 禁用 Python 标准输出/错误缓冲，保证实时打印日志
        env.put("PYTHONUNBUFFERED", "1");
        DevScriptOutputs.injectInputs(ctx, script, env, inputsFile);
        DevScriptOutputs.injectOutput(ctx.getTask(), env, outputFile);

        // 注入达梦数据库连接变量（与 Python0950 脚本中的 os.environ.get 命名对应）
        parseAndInjectDmConfig(env);

        // 如果在 Windows 下且使用 D:\Python311，确保 PATH 中包含 dmssl 与 Python 根目录
        if (WINDOWS) {
            Path pythonDir = Paths.get(executable).getParent();
            if (pythonDir != null) {
                String oldPath = env.getOrDefault("Path", env.getOrDefault("PATH", ""));
                Path dmssl = pythonDir.resolve("Lib").resolve("site-packages").resolve("dmssl");
                StringBuilder sb = new StringBuilder();
                if (Files.isDirectory(dmssl)) {
                    sb.append(dmssl.toAbsolutePath()).append(File.pathSeparator);
                }
                sb.append(pythonDir.toAbsolutePath()).append(File.pathSeparator).append(oldPath);
                env.put("Path", sb.toString());
            }
        }
    }

    /** 从 JDBC URL 中提取 host、port、db 并注入 DM_* 环境变量 */
    private void parseAndInjectDmConfig(Map<String, String> env) {
        if (!env.containsKey("DM_USER") && defaultDbUser != null) {
            env.put("DM_USER", defaultDbUser);
        }
        if (!env.containsKey("DM_PASSWORD") && defaultDbPassword != null) {
            env.put("DM_PASSWORD", defaultDbPassword);
        }

        if (defaultDbUrl != null && !defaultDbUrl.trim().isEmpty()) {
            // 匹配 jdbc:dm://host:port/database 或 jdbc:dm://host:port
            Matcher m = Pattern.compile("jdbc:dm://([^:/]+)(?::(\\d+))?(?:/(.+))?").matcher(defaultDbUrl.trim());
            if (m.find()) {
                if (!env.containsKey("DM_HOST")) {
                    env.put("DM_HOST", m.group(1));
                }
                if (!env.containsKey("DM_PORT") && m.group(2) != null) {
                    env.put("DM_PORT", m.group(2));
                }
                if (!env.containsKey("DM_DB") && m.group(3) != null) {
                    env.put("DM_DB", m.group(3));
                }
            }
        }
        env.putIfAbsent("DM_HOST", "172.18.1.121");
        env.putIfAbsent("DM_PORT", "30536");
        env.putIfAbsent("DM_DB", "hkbdst_db");
    }

    private String resolveExecutable() {
        if (pythonExecutable != null && !pythonExecutable.trim().isEmpty()) {
            return pythonExecutable.trim();
        }
        // 自动探测常见的默认安装路径
        if (WINDOWS) {
            Path defaultWinPath = Paths.get("D:", "Python311", "python.exe");
            if (Files.isRegularFile(defaultWinPath)) {
                return defaultWinPath.toString();
            }
        }
        return "python";
    }

    private boolean isExecutableAvailable(String executable) {
        if (executable == null || executable.trim().isEmpty()) {
            return false;
        }
        String clean = executable.trim();
        if (clean.contains("/") || clean.contains("\\")) {
            Path path = Paths.get(clean);
            if (Files.isRegularFile(path)) {
                return true;
            }
            if (WINDOWS) {
                for (String ext : new String[]{".exe", ".cmd", ".bat"}) {
                    try {
                        if (Files.isRegularFile(Paths.get(clean + ext))) {
                            return true;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            return false;
        }

        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.trim().isEmpty()) {
            return false;
        }
        String[] extensions = WINDOWS ? new String[]{".exe", ".cmd", ".bat", ""} : new String[]{""};
        String[] dirs = pathEnv.split(Pattern.quote(File.pathSeparator));
        for (String dir : dirs) {
            if (dir == null || dir.trim().isEmpty()) {
                continue;
            }
            for (String ext : extensions) {
                try {
                    Path candidate = Paths.get(dir.trim(), clean + ext);
                    if (Files.isRegularFile(candidate)) {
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
                ? Paths.get(System.getProperty("java.io.tmpdir"), "bdst-dev-python")
                : Paths.get(configured);
        Files.createDirectories(dir);
        String prefix = safePrefix(ctx.getTask().getCatalogId());
        Path file = Files.createTempFile(dir, prefix + "-", ".py");
        Files.writeString(file, script, StandardCharsets.UTF_8);
        return file;
    }

    private String safePrefix(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "node";
        }
        String safe = text.replaceAll("[^0-9A-Za-z_-]", "_");
        return safe.length() > 40 ? safe.substring(0, 40) : safe;
    }

    private Charset resolveProcessCharset() {
        if (charset != null && !charset.trim().isEmpty()) {
            try {
                return Charset.forName(charset.trim());
            } catch (Exception e) {
                logger.warn("配置的 dev.python.charset[{}] 无效，将使用默认字符集", charset);
            }
        }
        if (WINDOWS) {
            String nativeEncoding = System.getProperty("native.encoding");
            if (nativeEncoding != null && !nativeEncoding.trim().isEmpty()) {
                try {
                    return Charset.forName(nativeEncoding.trim());
                } catch (Exception ignored) {
                }
            }
            try {
                return Charset.forName("GBK");
            } catch (Exception ignored) {
            }
        }
        return StandardCharsets.UTF_8;
    }

    private boolean awaitProcess(Process process) throws InterruptedException {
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
            logger.debug("Python 临时脚本删除失败：{}", file, e);
        }
    }

    private String oneLine(String text) {
        String value = text == null ? "" : text.replaceAll("\\s+", " ").trim();
        return value.length() > 1000 ? value.substring(0, 1000) + "..." : value;
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    private static final String LEVEL_INFO = "info";
    private static final String LEVEL_WARN = "warn";
    private static final String LEVEL_ERROR = "error";

    private static void log(DevNodeContext ctx, String level, String message) {
        synchronized (ctx) {
            if (LEVEL_WARN.equals(level)) {
                ctx.warn(message);
            } else if (LEVEL_ERROR.equals(level)) {
                ctx.error(message);
            } else {
                ctx.info(message);
            }
        }
    }

    private static final class StreamReader implements Runnable {
        private final Process process;
        private final DevNodeContext ctx;
        private final int maxChars;
        private final Charset charset;
        private final Deque<String> tail = new ArrayDeque<>();
        private volatile boolean truncated;
        private int loggedChars;

        private StreamReader(Process process, DevNodeContext ctx, int maxChars, Charset charset) {
            this.process = process;
            this.ctx = ctx;
            this.maxChars = maxChars;
            this.charset = charset != null ? charset : StandardCharsets.UTF_8;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), charset))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    remember(line);
                    if (maxChars > 0 && loggedChars >= maxChars) {
                        if (!truncated) {
                            truncated = true;
                            log(ctx, LEVEL_WARN, "子进程输出超过 " + maxChars
                                    + " 字符，后续输出不再写入节点日志（进程继续运行）");
                        }
                        continue;
                    }
                    loggedChars += line.length() + 1;
                    log(ctx, LEVEL_INFO, line);
                }
            } catch (IOException e) {
                logger.debug("Python 子进程输出读取结束：{}", e.getMessage());
            }
        }

        private void remember(String line) {
            tail.addLast(line);
            while (tail.size() > TAIL_LINES) {
                tail.removeFirst();
            }
        }

        private boolean isTruncated() {
            return truncated;
        }

        private String tailText() {
            return String.join("\n", tail);
        }

        private List<String> tailLines() {
            return new ArrayList<>(tail);
        }
    }
}
