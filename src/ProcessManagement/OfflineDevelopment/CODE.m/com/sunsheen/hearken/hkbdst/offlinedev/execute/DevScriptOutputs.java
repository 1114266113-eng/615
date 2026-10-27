package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.ParsedReference;

import cn.hutool.json.JSON;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 脚本类节点（python / pyspark / shell）与引擎之间的数据契约（设计三期）：
 *
 * <ul>
 *   <li><b>输入</b>：引擎把上游输出清单写成临时 JSON，路径放 {@code DEV_INPUTS_FILE}，
 *       并额外注入 {@code DEV_IN_<别名>_TABLE} / {@code DEV_IN_<别名>_CONNECT} / {@code DEV_IN_<别名>_ROWS}；
 *       清单只含元数据（表名、连接 ID、列、行数），不含任何密码。</li>
 *   <li><b>输出</b>：引擎给出 {@code DEV_OUTPUT_FILE}，脚本按 provider 写入：
 *       {@code value} 写一个 JSON 对象（命名标量）、{@code inline} 写 JSON 数组、
 *       {@code file} 直接把产物写到该文件路径。value/inline 也兼容「stdout 最后一行 JSON」。</li>
 * </ul>
 */
public final class DevScriptOutputs {

    private static final Logger logger = LoggerFactory.getLogger(DevScriptOutputs.class);

    /** 输入清单文件名 */
    public static final String ENV_INPUTS_FILE = "DEV_INPUTS_FILE";
    /** 输出文件路径 */
    public static final String ENV_OUTPUT_FILE = "DEV_OUTPUT_FILE";
    /** 输出 provider（value / inline / file / none），方便脚本判断 */
    public static final String ENV_OUTPUT_PROVIDER = "DEV_OUTPUT_PROVIDER";
    /** 节点别名（日志/产物命名用） */
    public static final String ENV_NODE_ALIAS = "DEV_NODE_ALIAS";

    private DevScriptOutputs() {
    }

    /** 在临时目录创建一个本次执行专用的文件 */
    public static Path createFile(String workDir, String prefix, String suffix) throws IOException {
        String configured = workDir == null ? "" : workDir.trim();
        Path dir = configured.isEmpty()
                ? Paths.get(System.getProperty("java.io.tmpdir"), "bdst-dev-script")
                : Paths.get(configured);
        Files.createDirectories(dir);
        String safe = (prefix == null ? "node" : prefix).replaceAll("[^0-9A-Za-z_-]", "_");
        if (safe.length() > 40) {
            safe = safe.substring(0, 40);
        }
        return Files.createTempFile(dir, safe + "-", suffix);
    }

    /**
     * 写上游输入清单并注入环境变量。
     *
     * @return 写入的条目数
     */
    public static int injectInputs(DevNodeContext ctx, String script, Map<String, String> env, Path inputsFile) {
        List<Map<String, Object>> manifest = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        DevOutputResolver resolver = ctx.getOutputResolver();
        if (resolver != null && ctx.canResolveReferences()) {
            for (ParsedReference ref : DevReferenceParser.extractReferences(script)) {
                DevNodeOutput output = resolver.findForReference(ctx, ref);
                if (output == null) {
                    continue;
                }
                String key = output.getNodeId() + "#" + output.getOutputName();
                if (!seen.add(key)) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                String alias = ref.getAliasOrId();
                item.put("alias", alias);
                item.put("node_id", output.getNodeId());
                item.put("output", output.getOutputName());
                item.put("kind", output.getOutputKind());
                item.put("provider", output.getProvider());
                item.put("table", output.getTableName());
                item.put("connect_id", output.getConnectId());
                item.put("row_count", output.getRowCount());
                item.put("columns", columnNames(output.getColumnJson()));
                manifest.add(item);

                String envPrefix = envKey(alias);
                if (envPrefix != null) {
                    env.put("DEV_IN_" + envPrefix + "_TABLE", output.getTableName() == null ? "" : output.getTableName());
                    env.put("DEV_IN_" + envPrefix + "_CONNECT", output.getConnectId() == null ? "" : output.getConnectId());
                    env.put("DEV_IN_" + envPrefix + "_ROWS", String.valueOf(output.getRowCount()));
                }
            }
        }
        String json = JSONUtil.toJsonPrettyStr(manifest);
        try {
            Files.writeString(inputsFile, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.warn("写入上游输入清单失败：{}（{}）", inputsFile, e.getMessage());
            return 0;
        }
        env.put(ENV_INPUTS_FILE, inputsFile.toAbsolutePath().toString());
        env.put("DEV_INPUTS_JSON", json);
        ctx.info(manifest.isEmpty()
                ? "本次脚本没有引用上游产出，输入清单为空：" + inputsFile
                : "已生成上游输入清单（" + manifest.size() + " 项）：" + inputsFile);
        return manifest.size();
    }

    /** 注入输出环境变量 */
    public static void injectOutput(DevTask task, Map<String, String> env, Path outputFile) {
        String provider = task == null ? DevNodeConstants.OUTPUT_PROVIDER_NONE
                : DevValues.firstNonEmpty(task.getOutputProvider(), DevNodeConstants.OUTPUT_PROVIDER_NONE);
        env.put(ENV_OUTPUT_FILE, outputFile.toAbsolutePath().toString());
        env.put(ENV_OUTPUT_PROVIDER, provider);
        env.put("DEV_OUTPUT_NAME", DevNodeConstants.DEFAULT_OUTPUT_NAME);
        if (task != null && task.getCatalogId() != null) {
            env.put(ENV_NODE_ALIAS, task.getCatalogId());
        }
    }

    /**
     * 按 output_provider 读取脚本产出。
     *
     * @param tailLines 子进程 stdout 的尾部若干行（value/inline 未写文件时兜底解析最后一行 JSON）
     */
    public static List<DevNodeOutput> readOutputs(DevNodeContext ctx, Path outputFile, List<String> tailLines,
                                                  int maxRows, long maxBytes) {
        DevTask task = ctx.getTask();
        String provider = task == null ? DevNodeConstants.OUTPUT_PROVIDER_NONE
                : DevValues.firstNonEmpty(task.getOutputProvider(), DevNodeConstants.OUTPUT_PROVIDER_NONE);
        List<DevNodeOutput> outputs = new ArrayList<>();
        if (DevNodeConstants.OUTPUT_PROVIDER_NONE.equalsIgnoreCase(provider)) {
            return outputs;
        }
        // 兼容历史数据：脚本类节点早先默认落 engine（那时执行器忽略 provider）。
        // 不把它当错误，只告警并按“不登记输出”处理，避免升级后所有 Python 节点突然失败。
        if (DevNodeConstants.OUTPUT_PROVIDER_ENGINE.equalsIgnoreCase(provider)
                || DevNodeConstants.OUTPUT_PROVIDER_SCRIPT.equalsIgnoreCase(provider)) {
            ctx.warn("节点类型[" + task.getNodeType() + "]不支持 output_provider=" + provider
                    + "，本次不登记数据输出；请改为 value / inline / file / external / none");
            return outputs;
        }
        // external：脚本自己写的业务表，只登记句柄（不校验存在性，与同步节点口径一致）
        if (DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL.equalsIgnoreCase(provider)) {
            String table = task.getOutputTable();
            if (table == null || table.trim().isEmpty()) {
                throw new RuntimeException("output_provider=external，但节点属性没有填写已写入的业务表名");
            }
            DevReferenceParser.validateIdentifier(table.trim());
            DevNodeOutput output = baseOutput(ctx);
            output.setOutputKind(DevNodeConstants.OUTPUT_KIND_TABLE);
            output.setProvider(DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL);
            output.setManaged(DevNodeConstants.OUTPUT_MANAGED_EXTERNAL);
            output.setConnectId(task.getTargetConnectId());
            output.setTableName(table.trim());
            output.setRowCount(-1);
            outputs.add(output);
            ctx.info("已登记 external 业务表输出句柄：" + table.trim());
            return outputs;
        }
        if (!DevNodeConstants.OUTPUT_PROVIDER_VALUE.equalsIgnoreCase(provider)
                && !DevNodeConstants.OUTPUT_PROVIDER_FILE.equalsIgnoreCase(provider)
                && !DevNodeConstants.OUTPUT_PROVIDER_INLINE.equalsIgnoreCase(provider)) {
            throw new RuntimeException("节点类型[" + task.getNodeType() + "]不支持 output_provider=" + provider
                    + "，请改用 value / inline / file / external / none（" + DevNodeConstants.ERR_OUTPUT_CONTRACT + "）");
        }

        // file 输出写的是任意产物（可能是二进制/非 JSON），不能按 JSON 解析，先单独处理
        if (DevNodeConstants.OUTPUT_PROVIDER_FILE.equalsIgnoreCase(provider)) {
            outputs.add(buildFile(ctx, outputFile));
            return outputs;
        }

        JSON json = readJson(outputFile, tailLines);
        if (DevNodeConstants.OUTPUT_PROVIDER_VALUE.equalsIgnoreCase(provider)) {
            Map<String, Object> row = toRow(json);
            if (row.isEmpty()) {
                throw new RuntimeException("output_provider=value，但脚本没有写出任何值"
                        + "（请把 JSON 对象写到 $" + ENV_OUTPUT_FILE + "，或让 stdout 最后一行输出 JSON）");
            }
            outputs.add(buildInlineRows(ctx, List.of(row), DevNodeConstants.OUTPUT_PROVIDER_VALUE));
            return outputs;
        }

        // inline（脚本类节点用 output_mode=inline 表示）
        List<Map<String, Object>> rows = new ArrayList<>();
        if (json != null) {
            if (json instanceof JSONArray) {
                JSONArray array = (JSONArray) json;
                long bytes = 0;
                for (Object element : array) {
                    Map<String, Object> row = element instanceof JSONObject
                            ? new LinkedHashMap<>((JSONObject) element)
                            : toRow(JSONUtil.parse(element));
                    rows.add(row);
                    bytes += JSONUtil.toJsonStr(row).getBytes(StandardCharsets.UTF_8).length;
                    if (rows.size() > maxRows || bytes > maxBytes) {
                        throw new RuntimeException("内联数据超限（超过 " + maxRows + " 行或 " + maxBytes
                                + " 字节），请改用 table 输出或交给 SQL/同步节点搬运");
                    }
                }
            } else {
                rows.add(toRow(json));
            }
        }
        if (rows.isEmpty()) {
            ctx.warn("output_provider=inline，但脚本没有写出数据（输出 0 行）");
        }
        outputs.add(buildInlineRows(ctx, rows, DevNodeConstants.OUTPUT_MODE_INLINE));
        return outputs;
    }

    /** inline / value 输出：对象数组，列取所有行键的并集（保持首次出现顺序） */
    private static DevNodeOutput buildInlineRows(DevNodeContext ctx, List<Map<String, Object>> rows,
                                                 String modeOrProvider) {
        Set<String> keys = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            keys.addAll(row.keySet());
        }
        List<DevStagingTables.ColumnMeta> columns = new ArrayList<>();
        for (String key : keys) {
            Object sample = null;
            for (Map<String, Object> row : rows) {
                if (row.get(key) != null) {
                    sample = row.get(key);
                    break;
                }
            }
            columns.add(new DevStagingTables.ColumnMeta(key, inferType(sample), inferJdbcType(sample)));
        }
        DevOutputSchema.validate(ctx.getTask() == null ? null : ctx.getTask().getOutputSchema(), columns,
                DevNodeConstants.DEFAULT_OUTPUT_NAME);
        DevNodeOutput output = baseOutput(ctx);
        output.setOutputKind(DevNodeConstants.OUTPUT_KIND_INLINE);
        String provider = ctx.getTask() == null ? modeOrProvider
                : DevValues.firstNonEmpty(ctx.getTask().getOutputProvider(), modeOrProvider);
        output.setProvider(provider);
        output.setRowCount(rows.size());
        output.setColumnJson(JSONUtil.toJsonStr(columns));
        output.setInlineJson(JSONUtil.toJsonStr(rows));
        return output;
    }

    /** file 输出：只登记文件路径与大小，SQL 下游不能直接读，需要时由脚本或同步节点落表 */
    private static DevNodeOutput buildFile(DevNodeContext ctx, Path outputFile) {
        if (outputFile == null || !Files.isRegularFile(outputFile)) {
            throw new RuntimeException("output_provider=file，但脚本没有生成产物文件："
                    + (outputFile == null ? "(未分配路径)" : outputFile.toAbsolutePath()));
        }
        long bytes;
        try {
            bytes = Files.size(outputFile);
        } catch (IOException e) {
            bytes = -1;
        }
        if (bytes <= 0) {
            throw new RuntimeException("output_provider=file，但产物文件为空：" + outputFile.toAbsolutePath());
        }
        List<DevStagingTables.ColumnMeta> columns = new ArrayList<>();
        columns.add(new DevStagingTables.ColumnMeta(DevNodeConstants.OUTPUT_FILE_KEY, "VARCHAR", Types.VARCHAR, 1024, 0));
        columns.add(new DevStagingTables.ColumnMeta("bytes", "BIGINT", Types.BIGINT, 19, 0));
        DevOutputSchema.validate(ctx.getTask() == null ? null : ctx.getTask().getOutputSchema(), columns,
                DevNodeConstants.DEFAULT_OUTPUT_NAME);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put(DevNodeConstants.OUTPUT_FILE_KEY, outputFile.toAbsolutePath().toString());
        row.put("bytes", bytes);
        DevNodeOutput output = baseOutput(ctx);
        output.setOutputKind(DevNodeConstants.OUTPUT_KIND_INLINE);
        output.setProvider(DevNodeConstants.OUTPUT_PROVIDER_FILE);
        output.setRowCount(1);
        output.setColumnJson(JSONUtil.toJsonStr(columns));
        output.setInlineJson(JSONUtil.toJsonStr(List.of(row)));
        ctx.info("已登记文件输出：" + outputFile.toAbsolutePath() + "（" + bytes + " 字节）");
        return output;
    }

    private static DevNodeOutput baseOutput(DevNodeContext ctx) {
        DevNodeOutput output = new DevNodeOutput();
        output.setOutputName(DevNodeConstants.DEFAULT_OUTPUT_NAME);
        output.setManaged(DevNodeConstants.OUTPUT_MANAGED_STAGING);
        output.setStatus(DevNodeConstants.OUTPUT_STATUS_CREATING);
        output.setConnectId(null);
        output.setCreationDate(LocalDateTime.now());
        return output;
    }

    /** 读取 JSON：优先输出文件，其次 stdout 尾部最后一个 JSON 行 */
    private static JSON readJson(Path outputFile, List<String> tailLines) {
        if (outputFile != null && Files.isRegularFile(outputFile)) {
            try {
                String text = Files.readString(outputFile, StandardCharsets.UTF_8).trim();
                if (!text.isEmpty()) {
                    return JSONUtil.parse(text);
                }
            } catch (Exception e) {
                throw new RuntimeException("解析脚本输出文件失败：" + e.getMessage());
            }
        }
        if (tailLines != null) {
            for (int i = tailLines.size() - 1; i >= 0; i--) {
                String line = tailLines.get(i) == null ? "" : tailLines.get(i).trim();
                if (line.startsWith("{") || line.startsWith("[")) {
                    try {
                        return JSONUtil.parse(line);
                    } catch (Exception ignored) {
                        // 继续往前找
                    }
                }
            }
        }
        return null;
    }

    private static Map<String, Object> toRow(JSON json) {
        Map<String, Object> row = new LinkedHashMap<>();
        if (json == null) {
            return row;
        }
        if (json instanceof JSONObject) {
            JSONObject obj = (JSONObject) json;
            for (String key : obj.keySet()) {
                row.put(key, obj.get(key));
            }
            return row;
        }
        row.put("value", json);
        return row;
    }

    private static List<String> columnNames(String columnJson) {
        List<String> names = new ArrayList<>();
        if (columnJson == null || columnJson.trim().isEmpty()) {
            return names;
        }
        try {
            JSONArray array = JSONUtil.parseArray(columnJson);
            for (Object element : array) {
                if (element instanceof JSONObject) {
                    String name = ((JSONObject) element).getStr("name");
                    if (name != null && !name.isEmpty()) {
                        names.add(name);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return names;
    }

    /** 别名 → 环境变量片段：大写、非法字符换下划线、数字开头补 N_ */
    private static String envKey(String alias) {
        if (alias == null || alias.trim().isEmpty()) {
            return null;
        }
        String key = alias.trim().toUpperCase(Locale.ROOT).replaceAll("[^0-9A-Z_]", "_");
        if (key.isEmpty()) {
            return null;
        }
        if (Character.isDigit(key.charAt(0))) {
            key = "N_" + key;
        }
        return key;
    }

    private static String inferType(Object value) {
        if (value instanceof Number) {
            return "NUMBER";
        }
        if (value instanceof Boolean) {
            return "BOOLEAN";
        }
        return "VARCHAR";
    }

    private static int inferJdbcType(Object value) {
        if (value instanceof Integer || value instanceof Long || value instanceof Short) {
            return Types.BIGINT;
        }
        if (value instanceof Number) {
            return Types.DECIMAL;
        }
        if (value instanceof Boolean) {
            return Types.BOOLEAN;
        }
        return Types.VARCHAR;
    }

    public static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            logger.debug("临时文件删除失败：{}", file, e);
        }
    }
}
