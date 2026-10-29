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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevDataPort;
import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

import cn.hutool.json.JSONUtil;

/**
 * PySpark 节点执行器：{@code pyspark} 节点在平台服务所在机器上以<b>本地进程</b>方式调用
 * {@code spark-submit} 提交脚本（设计 §5.4 的可插拔执行器）。
 *
 * <p><b>为什么是本地进程</b>：平台本身是「Spring Boot + 多数据源 JDBC」的 Web 应用，不带大数据运行时，
 * 所以这里不复用任何现成栈，而是把脚本写成临时文件后交给机器上<b>已安装好的 Spark 客户端</b>提交。
 * 运行参数（可执行文件路径 / master / deploy-mode / conf / 额外参数）全部来自 {@code dev.pyspark.*} 配置，
 * 与 {@code SqlNodeExecutor} 走目标库数据源的口径不同：SQL 类节点是「把文本发给某个库」，这里是「起一个进程」。
 *
 * <p><b>执行链路</b>：校验可执行文件是否存在 → 替换脚本占位符（{@code ${bizdate}} 等）→ 写临时 {@code .py} → 拼 spark-submit 命令
 * → {@code ProcessBuilder} 起进程（stdout / stderr 合并）→ 独立读线程逐行按平台字符集（Windows 下自动适配本地编码避免乱码）写节点日志
 * → 按节点超时等待退出 → 退出码 0 成功，非 0 失败（错误信息带输出尾部若干行）。
 *
 * <p><b>三个必须注意的细节</b>：
 * <ul>
 *   <li><b>输出必须边读边排空</b>：子进程写满管道缓冲区就会卡死，所以用独立线程读，不能等进程结束后再读；</li>
 *   <li><b>日志内存上限</b>：Spark 日志量极大，而 {@code DevNodeContext} 的 StringBuilder 没有上限
 *       （{@code DevValues.cutLog} 只在落库时截断），本执行器自己按 {@code dev.pyspark.max-log-chars} 封顶，
 *       超出后继续排空但不再入日志；</li>
 *   <li><b>超时要杀进程树</b>：先 {@code destroy()}（SIGTERM）宽限几秒再 {@code destroyForcibly()}，
 *       并顺带清掉 {@code ProcessHandle.descendants()}，避免 client 模式下同进程的 driver / 子 JVM 残留。
 *       cluster 模式下 driver 在集群侧，这里只能停掉本地提交进程。</li>
 * </ul>
 *
 * <p><b>错误码口径</b>：找不到可执行文件 / 起不来 → {@code RUNTIME_NOT_DEPLOYED}（提示检查配置，
 * 保持「配置错」与「平台没装运行时」可分辨）；超时 → {@code TIMEOUT}；脚本非 0 退出 → {@code EXECUTE_FAILED}；
 * 空脚本 → {@code EMPTY_SCRIPT}。节点终态一律由骨架写，本类不碰状态、也不向外抛异常。
 */
@Service("DevSparkNodeExecutor")
public class SparkNodeExecutor implements DevNodeExecutor {

    private static final Logger logger = LoggerFactory.getLogger(SparkNodeExecutor.class);

    /** 错误信息里保留的子进程输出尾部行数 */
    private static final int TAIL_LINES = 20;

    /** 超时后等待进程退出（SIGTERM 宽限）的秒数，超时再强杀 */
    private static final long KILL_GRACE_SECONDS = 5L;

    /** 读取线程收尾等待上限（秒）：进程已销毁时管道会立即 EOF */
    private static final long READER_JOIN_SECONDS = 5L;

    /** 平台是否运行在 Windows（决定 spark-submit 的启动方式） */
    private static final boolean WINDOWS =
            System.getProperty("os.name", "").toLowerCase().contains("win");

    /** spark-submit 可执行文件（服务进程 PATH 常不含 Spark bin，建议配绝对路径） */
    @Value("${dev.pyspark.spark-submit:spark-submit}")
    private String sparkSubmit;

    /** 传给 spark-submit 的 --master，留空则不传 */
    @Value("${dev.pyspark.master:}")
    private String master;

    /** 传给 spark-submit 的 --deploy-mode（client / cluster），留空则不传 */
    @Value("${dev.pyspark.deploy-mode:}")
    private String deployMode;

    /** 追加的 --conf k=v，多个用英文逗号分隔 */
    @Value("${dev.pyspark.conf:}")
    private String conf;

    /** 额外命令行参数（如 --py-files / --jars），多个用英文逗号分隔，排在脚本路径之前 */
    @Value("${dev.pyspark.args:}")
    private String extraArgs;

    /** 临时脚本目录，留空用系统临时目录 */
    @Value("${dev.pyspark.work-dir:}")
    private String workDir;

    /** 控制台输出字符集（留空则 Windows 自动检测 native.encoding/GBK，Linux 默认 UTF-8） */
    @Value("${dev.pyspark.charset:}")
    private String charset;

    /** 单次执行写入节点日志的内存上限（字符数，<=0 表示不限制） */
    @Value("${dev.pyspark.max-log-chars:262144}")
    private int maxLogChars;

    @Autowired
    private DevDataPort dataPort;

    @Value("${hearken.database.default.url:}")
    private String defaultDbUrl;

    @Value("${hearken.database.default.username:}")
    private String defaultDbUser;

    @Value("${hearken.database.default.password:}")
    private String defaultDbPassword;

    @Value("${hearken.database.default.driver-class-name:}")
    private String defaultDbDriver;

    @Value("${hearken.database.hkbdstods.url:}")
    private String odsDbUrl;

    @Value("${hearken.database.hkbdstods.username:}")
    private String odsDbUser;

    @Value("${hearken.database.hkbdstods.password:}")
    private String odsDbPassword;

    @Value("${hearken.database.hkbdstods.driver-class-name:}")
    private String odsDbDriver;

    @Override
    public boolean supports(String nodeType) {
        return DevNodeConstants.PYSPARK.equals(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String script = ctx.getTask().getCodeContent();
        if (script == null || script.trim().isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "节点未填写脚本，无法执行");
        }

        String executable = executable();
        if (!isExecutableAvailable(executable)) {
            String message = "未检测到 spark-submit 可执行程序[" + executable + "]。"
                    + "当前运行环境未安装 Apache Spark 或未将其配置到系统 PATH 环境变量中。"
                    + "请在 application.yml 中配置「dev.pyspark.spark-submit」为本机 Spark 客户端可执行文件的绝对路径"
                    + "（例如 Windows: D:\\spark\\bin\\spark-submit.cmd，Linux: /opt/spark/bin/spark-submit），"
                    + "并确保本机已部署 Spark 运行时。";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        Path scriptFile;
        try {
            scriptFile = writeScript(ctx, ctx.resolvePlaceholders(script));
        } catch (Exception e) {
            String message = "写入临时脚本失败：" + rootMessage(e);
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        try {
            return runSparkSubmit(ctx, scriptFile);
        } catch (Throwable t) {
            // 兜一层：接口约定执行器不向外抛异常，否则骨架只能写成通用「执行异常」而丢掉细节
            String message = "spark-submit 执行异常：" + rootMessage(t);
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        } finally {
            deleteQuietly(scriptFile);
        }
    }

    /**
     * 校验 spark-submit 可执行文件是否存在或在系统 PATH 中可用。
     * 避免在 Windows 下经 cmd.exe /c 启动后才由 cmd 报「不是内部或外部命令」，
     * 导致无法命中 RUNTIME_NOT_DEPLOYED 且在 Windows 控制台下产生乱码。
     */
    private boolean isExecutableAvailable(String executable) {
        if (executable == null || executable.trim().isEmpty()) {
            return false;
        }
        String clean = executable.trim();
        // 包含路径分隔符：按文件路径检查
        if (clean.contains("/") || clean.contains("\\")) {
            Path path = Paths.get(clean);
            if (Files.isRegularFile(path)) {
                return true;
            }
            if (WINDOWS) {
                // Windows 尝试加上 .cmd / .bat / .exe 后缀检查
                for (String ext : new String[]{".cmd", ".bat", ".exe"}) {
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

        // 裸命令：在 PATH 环境变量中查找
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.trim().isEmpty()) {
            return false;
        }
        String[] extensions = WINDOWS
                ? new String[]{".cmd", ".bat", ".exe", ""}
                : new String[]{""};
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

    /** 把（已替换占位符的）脚本写成临时文件：文件名唯一，避免同层并发节点互相覆盖 */
    private Path writeScript(DevNodeContext ctx, String script) throws IOException {
        String configured = workDir == null ? "" : workDir.trim();
        Path dir = configured.isEmpty()
                ? Paths.get(System.getProperty("java.io.tmpdir"), "bdst-dev-pyspark")
                : Paths.get(configured);
        Files.createDirectories(dir);
        String prefix = safePrefix(ctx.getTask().getCatalogId());
        Path file = Files.createTempFile(dir, prefix + "-", ".py");
        Files.writeString(file, script, StandardCharsets.UTF_8);
        return file;
    }

    /** 临时文件前缀只保留安全字符（catalog_id 可能是 UUID 或含分隔符的字符串） */
    private String safePrefix(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "node";
        }
        String safe = text.replaceAll("[^0-9A-Za-z_-]", "_");
        return safe.length() > 40 ? safe.substring(0, 40) : safe;
    }

    /** 起进程、读输出、等退出、判结果 */
    private DevNodeResult runSparkSubmit(DevNodeContext ctx, Path scriptFile) {
        List<String> command = buildCommand(ctx, scriptFile);
        int timeoutSeconds = ctx.getTask().timeoutSeconds();
        log(ctx, LEVEL_INFO, "执行方式：本地 spark-submit 进程；脚本文件 " + scriptFile);
        log(ctx, LEVEL_INFO, "执行命令：" + oneLine(String.join(" ", command)));

        Process process;
        Set<String> sensitiveWords = new LinkedHashSet<>();
        try {
            ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
            ensureEnvironment(pb.environment(), ctx, sensitiveWords);
            process = pb.start();
        } catch (IOException e) {
            String message = "无法启动 spark-submit[" + executable() + "]：" + rootMessage(e)
                    + "。请检查「dev.pyspark.spark-submit」是否指向本机已安装的 Spark 客户端："
                    + "Linux 填 $SPARK_HOME/bin/spark-submit 绝对路径；"
                    + "Windows 填 %SPARK_HOME%\\bin\\spark-submit.cmd（平台会自动经 cmd.exe 中转）";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        Charset procCharset = resolveProcessCharset();
        StreamReader reader = new StreamReader(process, ctx, maxLogChars, procCharset, sensitiveWords);
        Thread readerThread = new Thread(reader, "dev-pyspark-log-" + ctx.getTask().getTaskId());
        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished;
        try {
            finished = timeoutSeconds > 0
                    ? process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                    : awaitProcess(process);
        } catch (InterruptedException e) {
            // 流程层内等待超时会对本线程 cancel(true)：收尾杀进程后按超时返回
            Thread.currentThread().interrupt();
            killTree(process);
            joinQuietly(readerThread);
            String message = "节点执行被中断（通常为流程层等待超时），已终止 spark-submit 进程";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        }

        if (!finished) {
            killTree(process);
            joinQuietly(readerThread);
            String message = "spark-submit 执行超时（超时 " + ctx.getTask().getTimeoutValue() + " "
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
            log(ctx, LEVEL_INFO, "spark-submit 执行成功：exit_code=0" + truncatedNote);
            return DevNodeResult.ok(0, 0, DevNodeResult.metrics(
                    "exit_code", exitCode,
                    "timeout_sec", timeoutSeconds,
                    "command", String.join(" ", command)));
        }

        String tail = reader.tailText();
        // 识别 Windows / Linux 找不到命令的报错，归类为 RUNTIME_NOT_DEPLOYED 并给出友好提示
        if (isCommandNotFound(tail, exitCode)) {
            String message = "未检测到可用的 spark-submit 运行时（" + executable() + "）：" + tail
                    + "。请检查「dev.pyspark.spark-submit」配置并确保本机已安装 Spark 客户端。";
            log(ctx, LEVEL_ERROR, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_RUNTIME_NOT_DEPLOYED, message);
        }

        String message = "spark-submit 退出码 " + exitCode + "，节点执行失败" + truncatedNote
                + (tail.isEmpty() ? "" : "：" + tail);
        log(ctx, LEVEL_ERROR, message);
        return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
    }

    private boolean isCommandNotFound(String output, int exitCode) {
        if (output == null || output.isEmpty()) {
            return false;
        }
        String lower = output.toLowerCase();
        return lower.contains("不是内部或外部命令")
                || lower.contains("is not recognized as an internal or external command")
                || lower.contains("command not found")
                || lower.contains("no such file or directory")
                || (WINDOWS && (exitCode == 1 || exitCode == 9009) && lower.contains("spark-submit"));
    }

    private Charset resolveProcessCharset() {
        if (charset != null && !charset.trim().isEmpty()) {
            try {
                return Charset.forName(charset.trim());
            } catch (Exception e) {
                logger.warn("配置的 dev.pyspark.charset[{}] 无效，将使用默认字符集", charset);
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
            String sunJnu = System.getProperty("sun.jnu.encoding");
            if (sunJnu != null && !sunJnu.trim().isEmpty()) {
                try {
                    return Charset.forName(sunJnu.trim());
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

    /** 拼接 spark-submit 命令行：可执行文件 → 可选参数 → 额外参数 → 脚本路径 */
    private List<String> buildCommand(DevNodeContext ctx, Path scriptFile) {
        List<String> command = new ArrayList<>();
        appendExecutable(command);
        addIfPresent(command, "--master", master);
        addIfPresent(command, "--deploy-mode", deployMode);
        String nodeName = ctx.getNode() == null ? "" : ctx.getNode().getNodeName();
        if (nodeName != null && !nodeName.trim().isEmpty()) {
            command.add("--name");
            command.add(nodeName.trim());
        }
        for (String item : splitList(conf)) {
            command.add("--conf");
            command.add(item);
        }
        command.addAll(splitList(extraArgs));
        command.add(scriptFile.toString());
        return command;
    }

    /**
     * 追加可执行文件。Windows 上 Spark 给的是 {@code spark-submit.cmd} 批处理脚本：JDK 直接执行
     * {@code .cmd} 本身是可行的，但<b>裸命令名</b>（{@code spark-submit}）在 Windows 上只会被
     * CreateProcess 当成 {@code .exe} 去解析，找不到就报 {@code CreateProcess error=2}
     * （即常见的「系统找不到指定的文件」）。经 {@code cmd.exe /c} 中转后交给 cmd 按 PATHEXT 解析，
     * 「填绝对路径」与「填 PATH 上的裸名」两种配法都能启动，避免这种误报。
     * Linux 上 spark-submit 是可执行脚本，直接执行即可（Java 会自行按 PATH 查找）。
     */
    private void appendExecutable(List<String> command) {
        String executable = executable();
        if (WINDOWS && !executable.toLowerCase().endsWith(".exe")) {
            command.add("cmd.exe");
            command.add("/c");
        }
        command.add(executable);
    }

    private String executable() {
        String configured = sparkSubmit == null ? "" : sparkSubmit.trim();
        return configured.isEmpty() ? "spark-submit" : configured;
    }

    private void addIfPresent(List<String> command, String option, String value) {
        if (value != null && !value.trim().isEmpty()) {
            command.add(option);
            command.add(value.trim());
        }
    }

    /** 逗号分隔配置项拆成参数列表（顺序保持配置顺序） */
    private List<String> splitList(String raw) {
        List<String> items = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return items;
        }
        for (String item : raw.split(",")) {
            String text = item.trim();
            if (!text.isEmpty()) {
                items.add(text);
            }
        }
        return items;
    }

    /** 不限时等待（节点未配超时）：层内仍有 Future.get 兜底上限 */
    private boolean awaitProcess(Process process) throws InterruptedException {
        process.waitFor();
        return true;
    }

    /**
     * 终止进程树：先 SIGTERM 让 driver 走正常收尾，宽限期内没退再强杀，
     * 并顺带清掉子进程（client 模式下 spark-submit 与 driver 同进程，子进程可能仍有残留）。
     */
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
            logger.debug("PySpark 临时脚本删除失败：{}", file, e);
        }
    }

    /** 日志里命令只留一行、限长，避免长参数把日志刷爆 */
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

    /**
     * 为子进程环境注入必要的环境变量（SPARK_HOME / PYSPARK_PYTHON / PATH），以及所选的数据连接信息（DEV_CONNECTIONS）。
     */
    private void ensureEnvironment(Map<String, String> env, DevNodeContext ctx, Set<String> sensitiveWords) {
        ensureEnvironment(env);
        injectDatabaseConnections(env, ctx, sensitiveWords);
        collectDefaultPasswords(sensitiveWords);
    }

    private void collectDefaultPasswords(Set<String> sensitiveWords) {
        if (defaultDbPassword != null && !defaultDbPassword.trim().isEmpty()) {
            sensitiveWords.add(defaultDbPassword.trim());
        }
        if (odsDbPassword != null && !odsDbPassword.trim().isEmpty()) {
            sensitiveWords.add(odsDbPassword.trim());
        }
    }

    /**
     * 根据节点配置的 target_connect_id（支持多个逗号分隔）解析数据源配置，
     * 组装为 JSON 格式注入环境变量 DEV_CONNECTIONS，同时平铺注入 DEV_CONN_<ID>_*。
     */
    private void injectDatabaseConnections(Map<String, String> env, DevNodeContext ctx, Set<String> sensitiveWords) {
        if (ctx == null || ctx.getTask() == null) {
            return;
        }
        String targetConnectIds = ctx.getTask().getTargetConnectId();
        if (targetConnectIds == null || targetConnectIds.trim().isEmpty()) {
            return;
        }

        Map<String, Map<String, String>> connections = new LinkedHashMap<>();
        String[] ids = targetConnectIds.split(",");
        for (String idRaw : ids) {
            String id = idRaw == null ? "" : idRaw.trim();
            if (id.isEmpty()) {
                continue;
            }

            Map<String, String> item = resolveConnection(id);
            if (item != null && !item.isEmpty()) {
                // 仅以连接名作为字典的 Key（若无连接名则回退使用 id）
                String connectName = item.get("connect_name");
                String key = (connectName != null && !connectName.trim().isEmpty()) ? connectName.trim() : id;
                connections.put(key, item);
                String pwd = item.get("password");
                if (pwd != null && !pwd.trim().isEmpty()) {
                    sensitiveWords.add(pwd.trim());
                }
            } else {
                log(ctx, LEVEL_WARN, "未找到数据连接[" + id + "]的配置信息，跳过注入");
            }
        }

        if (!connections.isEmpty()) {
            String jsonStr = JSONUtil.toJsonStr(connections);
            env.put("DEV_CONNECTIONS", jsonStr);

            // 同时平铺注入各连接的环境变量（方便脚本按单变量直接读取）
            for (Map.Entry<String, Map<String, String>> entry : connections.entrySet()) {
                String safeKey = entry.getKey().toUpperCase(Locale.ROOT).replaceAll("[^0-9A-Z_]", "_");
                Map<String, String> c = entry.getValue();
                env.put("DEV_CONN_" + safeKey + "_URL", c.getOrDefault("url", ""));
                env.put("DEV_CONN_" + safeKey + "_USER", c.getOrDefault("user", ""));
                env.put("DEV_CONN_" + safeKey + "_PASSWORD", c.getOrDefault("password", ""));
                env.put("DEV_CONN_" + safeKey + "_DRIVER", c.getOrDefault("driver", ""));
            }

            log(ctx, LEVEL_INFO, "已注入数据连接配置（DEV_CONNECTIONS）：" + connections.keySet());
        }
    }

    /**
     * 解析单个数据连接配置。优先查系统表 db_config_connect，次查系统配置项 default / ods。
     */
    private Map<String, String> resolveConnection(String id) {
        // 1. 尝试从 db_config_connect 查动态连接（优先按 connect_id 查，查不到则兼容按 connect_name 查）
        try {
            if (dataPort != null) {
                Map<String, Object> config = dataPort.selectOne("Connention.getConfigById", Collections.singletonMap("connect_id", id));
                if (config != null && !config.isEmpty()) {
                    return toConnectionItem(config);
                }
                List<Map<String, Object>> byName = dataPort.selectListById("DbConnect.selectConnect", "connect_name", id);
                for (Map<String, Object> row : byName) {
                    if (id.equalsIgnoreCase(DevValues.str(row.get("connect_name")))) {
                        return toConnectionItem(row);
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("查询数据连接[{}]异常: {}", id, e.getMessage());
        }

        // 2. 尝试匹配系统主库 default
        if ("default".equalsIgnoreCase(id) && defaultDbUrl != null && !defaultDbUrl.trim().isEmpty()) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("connect_name", "default");
            item.put("url", defaultDbUrl.trim());
            item.put("user", defaultDbUser == null ? "" : defaultDbUser.trim());
            item.put("password", defaultDbPassword == null ? "" : defaultDbPassword.trim());
            item.put("driver", defaultDbDriver == null ? "" : defaultDbDriver.trim());
            return item;
        }

        // 3. 尝试匹配系统 ODS 库
        if (("ods".equalsIgnoreCase(id) || "hkbdstods".equalsIgnoreCase(id)) && odsDbUrl != null && !odsDbUrl.trim().isEmpty()) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("connect_name", "ods");
            item.put("url", odsDbUrl.trim());
            item.put("user", odsDbUser == null ? "" : odsDbUser.trim());
            item.put("password", odsDbPassword == null ? "" : odsDbPassword.trim());
            item.put("driver", odsDbDriver == null ? "" : odsDbDriver.trim());
            return item;
        }

        return null;
    }

    private Map<String, String> toConnectionItem(Map<String, Object> config) {
        String rawUrlConfig = DevValues.str(config.get("url_config"));
        String ip = DevValues.str(config.get("db_server_ip"));
        String port = DevValues.str(config.get("db_server_port"));
        String schema = DevValues.str(config.get("db_schema"));

        String url;
        if (!ip.isEmpty() && !port.isEmpty()) {
            url = rawUrlConfig + ip + ":" + port + (schema.isEmpty() ? "" : "/" + schema);
        } else {
            url = rawUrlConfig;
        }
        String dbType = DevValues.str(config.get("database_type"));
        if ("mysql".equalsIgnoreCase(dbType) && !url.contains("useUnicode")) {
            url = url + (url.contains("?") ? "&" : "?") + "useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
        }

        String user = DevValues.str(config.get("db_username"));
        String password = DevValues.str(config.get("db_password"));
        String driver = DevValues.str(config.get("driverClassName"));
        if (driver.isEmpty()) {
            driver = DevValues.str(config.get("database_driver"));
        }

        String connectName = DevValues.str(config.get("connect_name"));
        Map<String, String> item = new LinkedHashMap<>();
        if (!connectName.isEmpty()) {
            item.put("connect_name", connectName);
        }
        item.put("url", url);
        item.put("user", user);
        item.put("password", password);
        item.put("driver", driver);
        return item;
    }

    /**
     * 为子进程环境注入必要的环境变量（SPARK_HOME / PYSPARK_PYTHON / PATH），
     * 避免在 Windows 或外部服务环境下，因父进程未重载系统环境变量而导致启动失败。
     */
    private void ensureEnvironment(Map<String, String> env) {
        String executable = executable();
        if (executable.toLowerCase().contains("pyspark")) {
            // 如果配置的路径位于 pyspark 安装目录下（例如 site-packages/pyspark/bin/spark-submit.cmd）
            Path execPath = Paths.get(executable);
            Path parent = execPath.getParent();
            while (parent != null) {
                if ("pyspark".equalsIgnoreCase(parent.getFileName().toString()) && Files.isDirectory(parent.resolve("jars"))) {
                    env.put("SPARK_HOME", parent.toAbsolutePath().toString());
                    break;
                }
                parent = parent.getParent();
            }
        }
        if (!env.containsKey("SPARK_HOME") || env.get("SPARK_HOME").trim().isEmpty()) {
            Path defaultPysparkHome = Paths.get("D:", "Python311", "Lib", "site-packages", "pyspark");
            if (Files.isDirectory(defaultPysparkHome)) {
                env.put("SPARK_HOME", defaultPysparkHome.toString());
            }
        }
        if (!env.containsKey("PYSPARK_PYTHON") || env.get("PYSPARK_PYTHON").trim().isEmpty()) {
            Path defaultPython = Paths.get("D:", "Python311", "python.exe");
            if (Files.isRegularFile(defaultPython)) {
                env.put("PYSPARK_PYTHON", defaultPython.toString());
            }
        }
    }

    // ==================== 日志级别 / 加锁写入 ====================

    private static final String LEVEL_INFO = "info";
    private static final String LEVEL_WARN = "warn";
    private static final String LEVEL_ERROR = "error";

    /**
     * 统一日志入口：读取线程与执行线程会并存（读线程持续写、执行线程在等待与收尾时写），
     * 而 {@code DevNodeContext} 内部是普通 StringBuilder，加锁避免并发写坏日志。
     */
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

    // ==================== 子进程输出读取 ====================

    /**
     * 子进程输出读取线程：逐行写节点日志（受 {@code maxLogChars} 限制），
     * 同时用定长队列保留尾部若干行，供失败时拼错误信息。
     *
     * <p>必须独立成线程：只读不排空会让子进程写满管道缓冲区后卡死。
     * 日志上限之外的输出继续读取但不再写日志，保证进程不被阻塞。
     */
    private static final class StreamReader implements Runnable {

        private final Process process;
        private final DevNodeContext ctx;
        private final int maxChars;
        private final Charset charset;
        private final Set<String> sensitiveWords;
        private final Deque<String> tail = new ArrayDeque<>();
        private volatile boolean truncated;
        private int loggedChars;

        private StreamReader(Process process, DevNodeContext ctx, int maxChars, Charset charset, Set<String> sensitiveWords) {
            this.process = process;
            this.ctx = ctx;
            this.maxChars = maxChars;
            this.charset = charset != null ? charset : StandardCharsets.UTF_8;
            this.sensitiveWords = sensitiveWords;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), charset))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String maskedLine = DevValues.maskLog(line, sensitiveWords);
                    remember(maskedLine);
                    if (maxChars > 0 && loggedChars >= maxChars) {
                        if (!truncated) {
                            truncated = true;
                            log(ctx, LEVEL_WARN, "子进程输出超过 " + maxChars
                                    + " 字符，后续输出不再写入节点日志（进程继续运行）");
                        }
                        continue;
                    }
                    loggedChars += maskedLine.length() + 1;
                    log(ctx, LEVEL_INFO, maskedLine);
                }
            } catch (IOException e) {
                // 进程被终止时管道关闭属正常收尾，不视为执行失败
                logger.debug("PySpark 子进程输出读取结束：{}", e.getMessage());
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

        /** 输出尾部（换行拼接，供 error_msg 使用） */
        private String tailText() {
            return String.join("\n", tail);
        }
    }
}
