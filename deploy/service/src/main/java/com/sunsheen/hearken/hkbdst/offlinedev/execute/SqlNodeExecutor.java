package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;
import com.sunsheen.hearken.hkbdst.offlinedev.DevSqlScripts;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevStagingTables.ColumnMeta;

import cn.hutool.json.JSONUtil;

/**
 * SQL 节点执行器：{@code hive / sparksql / hiveddl} 三类节点按 SQL 执行（设计 §5.4、§6）。
 *
 * <p>一期支持输出契约：
 * <ul>
 *   <li>{@code engine}：捕获最后一条结果集，按 {@code auto / inline / table} 处理（小结果内联落库，大结果自动在目标库物化 staging 表）；</li>
 *   <li>{@code external}：校验业务表存在性并登记为输出句柄（引擎不建表、不清理）；</li>
 *   <li>{@code none}：纯写入节点，不发布输出。</li>
 * </ul>
 */
@Service("DevSqlNodeExecutor")
public class SqlNodeExecutor implements DevNodeExecutor {

    private static final Logger logger = LoggerFactory.getLogger(SqlNodeExecutor.class);

    /** 内联最大行数（默认 1000） */
    @Value("${dev.flow.output-inline-max-rows:1000}")
    private int inlineMaxRows = 1000;

    /** 内联最大字节数（默认 1MB） */
    @Value("${dev.flow.output-inline-max-bytes:1048576}")
    private long inlineMaxBytes = 1024 * 1024;

    /** staging 表 schema（为空表示当前连接 schema） */
    @Value("${dev.flow.staging-schema:}")
    private String stagingSchema = "";

    @Autowired
    private DevTargetResolver targetResolver;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Override
    public boolean supports(String nodeType) {
        return DevNodeConstants.SQL_NODE_TYPES.contains(nodeType);
    }

    @Override
    public DevNodeResult execute(DevNodeContext ctx) {
        String script = ctx.getTask().getCodeContent();
        if (script == null || script.trim().isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "节点未填写脚本，无法执行");
        }
        List<String> statements = DevSqlScripts.splitStatements(script);
        if (statements.isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "脚本里没有可执行的 SQL 语句");
        }

        DevTargetResolver.Target target;
        try {
            target = targetResolver.resolve(ctx.getTask().getTargetConnectId());
        } catch (RuntimeException e) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(e));
        }
        if (target.isFallbackDefault()) {
            ctx.warn("未指定目标库，使用系统主库[" + target.getConnectId() + "]");
        } else {
            ctx.info("执行目标库：" + target.getConnectId());
        }

        long readRows = 0;
        long writeRows = 0;
        int timeoutSeconds = ctx.getTask().timeoutSeconds();
        List<Map<String, Object>> previewRows = null;
        DevNodeOutput capturedOutput = null;

        String provider = DevValues.firstNonEmpty(ctx.getTask().getOutputProvider(),
                DevNodeConstants.OUTPUT_PROVIDER_ENGINE).toLowerCase();
        String mode = DevValues.firstNonEmpty(ctx.getTask().getOutputMode(), DevNodeConstants.OUTPUT_MODE_AUTO)
                .toLowerCase();
        int outputStatement = ctx.getTask().getOutputStatement() == null ? 0 : ctx.getTask().getOutputStatement();

        // provider 与 SQL 执行器的能力匹配（不匹配时不能默默跑完不产出）
        if (DevNodeConstants.OUTPUT_PROVIDER_VALUE.equals(provider)
                || DevNodeConstants.OUTPUT_PROVIDER_FILE.equals(provider)) {
            return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_CONTRACT,
                    "SQL 类节点不支持 output_provider=" + provider + "，请改用 engine / script / external / none");
        }

        // 二期 script：执行前先生成 staging 表名交给脚本（${out.<输出>.table}），并登记 creating；
        // 三期多输出：脚本里出现几个 ${out.<名>.table} 就生成几张表
        List<ScriptOutput> scriptOutputs = new ArrayList<>();
        if (DevNodeConstants.OUTPUT_PROVIDER_SCRIPT.equals(provider)) {
            Set<String> names = DevReferenceParser.extractOutputNames(script);
            if (names.isEmpty()) {
                return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_CONTRACT,
                        "output_provider=script，但脚本里没有使用 ${out.result.table} 声明输出表；"
                                + "请用该占位符拿到引擎生成的表名并自行 CTAS / INSERT 写入");
            }
            for (String name : names) {
                String table = DevStagingTables.qualifyTableName(stagingSchema,
                        DevStagingTables.stagingTableName(ctx.getFlowRunId(),
                                ctx.getNode() == null ? "" : ctx.getNode().getCatalogId(),
                                name, ctx.getExecutionToken(), ctx.getAttemptNo()));
                ctx.registerOutputTable(name, table);
                DevNodeOutput output = buildOutput(ctx, target.getConnectId(), DevNodeConstants.OUTPUT_KIND_TABLE,
                        DevNodeConstants.OUTPUT_PROVIDER_SCRIPT, table, 0, null, null, null);
                output.setOutputName(name);
                registerCreating(ctx, output);
                scriptOutputs.add(new ScriptOutput(name, table, output));
                ctx.info("已为脚本输出[" + name + "]分配 staging 表：" + table);
            }
        }

        try (Connection connection = target.getDataSource().getConnection()) {
            for (int index = 0; index < statements.size(); index++) {
                String sql = ctx.resolvePlaceholders(statements.get(index));
                ctx.info("[SQL " + (index + 1) + "/" + statements.size() + "] " + oneLine(sql));
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    if (timeoutSeconds > 0) {
                        statement.setQueryTimeout(timeoutSeconds);
                    }
                    boolean hasResultSet;
                    try {
                        hasResultSet = statement.execute();
                    } catch (SQLTimeoutException e) {
                        cancelQuietly(statement);
                        throw e;
                    }

                    if (hasResultSet) {
                        boolean capture = DevNodeConstants.OUTPUT_PROVIDER_ENGINE.equalsIgnoreCase(provider)
                                && (outputStatement <= 0 || outputStatement == index + 1);
                        if (capture) {
                            // output_statement=0（默认）时后一条结果集替换前一条；
                            // 显式指定语句序号时只捕获那一条
                            if (outputStatement <= 0 && capturedOutput != null) {
                                ctx.info("第 " + (index) + " 条语句产生的结果集不是最后一条，已丢弃");
                                if (capturedOutput.isTable() && capturedOutput.getTableName() != null) {
                                    DevStagingTables.dropStagingTable(connection, capturedOutput.getTableName());
                                    markOutputFailed(capturedOutput, "结果集被后续语句替换");
                                }
                                capturedOutput = null;
                            }
                            OutputCaptureResult captureResult = captureEngineOutput(statement, ctx, target, sql);
                            readRows += captureResult.rowCount;
                            previewRows = captureResult.previewRows;
                            capturedOutput = captureResult.output;
                        } else {
                            // 非选中语句 / 非 engine 输出：只做预览，不参与数据传递
                            List<Map<String, Object>> rows = extractPreviewRows(statement);
                            readRows += rows.size();
                            if (previewRows == null) {
                                previewRows = rows;
                            }
                            ctx.info("第 " + (index + 1) + " 条语句返回 " + rows.size() + " 行，不作为输出"
                                    + (DevNodeConstants.OUTPUT_PROVIDER_ENGINE.equalsIgnoreCase(provider)
                                            ? "（output_statement=" + outputStatement + "）" : ""));
                        }
                    } else {
                        int updated = statement.getUpdateCount();
                        writeRows += Math.max(updated, 0);
                        ctx.info("影响行数：" + Math.max(updated, 0));
                    }
                }
            }

            // 处理 external 输出契约
            if (DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL.equalsIgnoreCase(provider)) {
                String outputTable = ctx.getTask().getOutputTable();
                if (outputTable == null || outputTable.trim().isEmpty()) {
                    return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, "external 输出必须填写已写入的业务表名");
                }
                String cleanTable = outputTable.trim();
                DevReferenceParser.validateIdentifier(cleanTable);
                if (!DevStagingTables.exists(connection, cleanTable)) {
                    return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED, "external 业务表不存在：" + cleanTable);
                }
                long count = DevStagingTables.countRows(connection, cleanTable);
                List<ColumnMeta> extColumns = extractTableColumns(connection, cleanTable);
                validateSchema(ctx, extColumns, DevNodeConstants.DEFAULT_OUTPUT_NAME);
                capturedOutput = buildOutput(ctx, target.getConnectId(), DevNodeConstants.OUTPUT_KIND_TABLE,
                        DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL, cleanTable, count,
                        extColumns == null ? null : JSONUtil.toJsonStr(extColumns), null, null);
                capturedOutput.setManaged(DevNodeConstants.OUTPUT_MANAGED_EXTERNAL);
                ctx.info("已登记 external 业务表输出句柄：" + cleanTable + "（行数 " + (count >= 0 ? count : "未知") + "）");
            }

            // 二期 script：执行完校验每张表确实存在，再登记列结构与行数（失败不发布）
            if (DevNodeConstants.OUTPUT_PROVIDER_SCRIPT.equalsIgnoreCase(provider)) {
                for (ScriptOutput scriptOutput : scriptOutputs) {
                    if (!DevStagingTables.exists(connection, scriptOutput.table)) {
                        markAllFailed(scriptOutputs, "脚本未创建声明的输出表 " + scriptOutput.table);
                        return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED,
                                "output_provider=script，但脚本没有创建输出表 " + scriptOutput.table
                                        + "；请在脚本里使用 ${out." + scriptOutput.name + ".table} 建表并写入");
                    }
                    long count = DevStagingTables.countRows(connection, scriptOutput.table);
                    List<ColumnMeta> cols = extractTableColumns(connection, scriptOutput.table);
                    validateSchema(ctx, cols, scriptOutput.name);
                    scriptOutput.output.setRowCount(count);
                    scriptOutput.output.setColumnJson(cols == null ? null : JSONUtil.toJsonStr(cols));
                    if (count == 0 && DevNodeConstants.EMPTY_POLICY_FAIL.equalsIgnoreCase(ctx.getTask().getOutputEmptyPolicy())) {
                        markAllFailed(scriptOutputs, "输出[" + scriptOutput.name + "]没有数据（empty_policy=fail）");
                        return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_OUTPUT,
                                "输出[" + scriptOutput.name + "]没有查到数据");
                    }
                    ctx.declareOutput(scriptOutput.output);
                    ctx.info("脚本输出[" + scriptOutput.name + "]已校验：表 " + scriptOutput.table + "，共 " + count + " 行");
                }
            }

            // 检查显式声明 inline / table / 指定语句但未产生结果集的情况
            if (DevNodeConstants.OUTPUT_PROVIDER_ENGINE.equalsIgnoreCase(provider)) {
                if (capturedOutput == null) {
                    if (outputStatement > 0) {
                        return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED,
                                "output_statement=" + outputStatement + " 指定的语句没有产生查询结果集");
                    }
                    if (DevNodeConstants.OUTPUT_MODE_INLINE.equalsIgnoreCase(mode)
                            || DevNodeConstants.OUTPUT_MODE_TABLE.equalsIgnoreCase(mode)) {
                        return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_FAILED,
                                "节点配置了 " + mode + " 交付形态，但脚本未产生任何查询结果集，请改用 external / script 或 none 模式");
                    } else {
                        ctx.warn("本节点未产生查询结果集，本次不产出数据传递输出");
                    }
                } else if (capturedOutput.getRowCount() == 0) {
                    // 检查空结果策略
                    if (DevNodeConstants.EMPTY_POLICY_FAIL.equalsIgnoreCase(ctx.getTask().getOutputEmptyPolicy())) {
                        ctx.error("上游查询结果为 0 行，因配置了 empty_policy=fail，节点判定失败");
                        markOutputFailed(capturedOutput, "上游没有查到数据（empty_policy=fail）");
                        return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_OUTPUT, "上游没有查到数据");
                    }
                }
            }

        } catch (DevOutputSchema.SchemaMismatchException e) {
            ctx.error(e.getMessage());
            markAllFailed(scriptOutputs, e.getMessage());
            markOutputFailed(capturedOutput, e.getMessage());
            return DevNodeResult.fail(DevNodeConstants.ERR_OUTPUT_SCHEMA, e.getMessage());
        } catch (SQLTimeoutException e) {
            String message = "目标库[" + target.getConnectId() + "] 节点执行超时（超时 "
                    + ctx.getTask().getTimeoutValue() + " " + ctx.getTask().getTimeoutUnit() + "）：" + e.getMessage();
            ctx.error(message);
            markAllFailed(scriptOutputs, message);
            markOutputFailed(capturedOutput, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        } catch (Exception e) {
            String message = "目标库[" + target.getConnectId() + "]"
                    + (target.isFallbackDefault() ? "（未指定目标库，回落系统主库）" : "") + "：" + rootMessage(e);
            ctx.error("执行失败：" + message);
            markAllFailed(scriptOutputs, message);
            markOutputFailed(capturedOutput, message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        if (capturedOutput != null) {
            ctx.declareOutput(capturedOutput);
            // table / external / script 已在写表前或执行后登记，这里只补 engine 的内联输出
            if (ctx.hasRunContext()
                    && (capturedOutput.getOutputId() == null || capturedOutput.getOutputId().isEmpty())) {
                outputStore.insert(capturedOutput);
            }
        }

        ctx.info("执行完成：语句 " + statements.size() + " 条，读取行数 " + readRows + "，影响行数 " + writeRows);
        Map<String, Object> metrics = DevNodeResult.metrics(
                "target_connect_id", target.getConnectId(),
                "statements", statements.size(),
                "read_rows", readRows,
                "write_rows", writeRows,
                "timeout_sec", timeoutSeconds);
        if (previewRows != null) {
            metrics.put("data", previewRows);
        }
        return DevNodeResult.ok(readRows, writeRows, metrics, ctx.getDeclaredOutputs());
    }

    /**
     * 捕获并物化/内联 engine 结果集
     */
    private OutputCaptureResult captureEngineOutput(PreparedStatement statement, DevNodeContext ctx,
                                                   DevTargetResolver.Target target, String sql) throws Exception {
        OutputCaptureResult res = new OutputCaptureResult();
        String mode = DevValues.firstNonEmpty(ctx.getTask().getOutputMode(), DevNodeConstants.OUTPUT_MODE_AUTO).toLowerCase();

        try (ResultSet rs = statement.getResultSet()) {
            ResultSetMetaData metaData = rs.getMetaData();
            List<ColumnMeta> columns = DevStagingTables.extractColumns(metaData);
            String columnJson = JSONUtil.toJsonStr(columns);
            // 三期 output_schema：先校验列结构，不一致直接失败，不白白建表
            validateSchema(ctx, columns, DevNodeConstants.DEFAULT_OUTPUT_NAME);

            List<Map<String, Object>> bufferedRows = new ArrayList<>();
            long rowCount = 0;
            long estimatedBytes = 0;
            boolean exceedInline = false;

            // 如果显式指定 table 模式，直接建 staging 表批量写
            if (DevNodeConstants.OUTPUT_MODE_TABLE.equals(mode)) {
                String fullTable = createStagingTableInternal(target, ctx, columns);
                DevNodeOutput output = buildOutput(ctx, target.getConnectId(), DevNodeConstants.OUTPUT_KIND_TABLE,
                        DevNodeConstants.OUTPUT_PROVIDER_ENGINE, fullTable, 0, columnJson, null, sql);
                // 先登记 creating 再写数据：进程崩在写表中间时，表也有登记行可被清理任务回收
                registerCreating(ctx, output);
                try (Connection secondConn = target.getDataSource().getConnection()) {
                    rowCount = DevStagingTables.writeStagingTable(secondConn, fullTable, columns, null, rs);
                } catch (Exception e) {
                    markOutputFailed(output, "物化 staging 表失败：" + rootMessage(e));
                    throw e;
                }
                output.setRowCount(rowCount);
                ctx.info("结果集已物化为 staging 表：" + fullTable + "（共 " + rowCount + " 行）");
                res.rowCount = rowCount;
                res.output = output;
                res.previewRows = extractPreviewFromTable(target, fullTable, columns);
                return res;
            }

            // auto 或 inline 模式：先读进内存缓冲
            while (rs.next()) {
                rowCount++;
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    String colName = columns.get(i).getName();
                    Object val = rs.getObject(i + 1);
                    row.put(colName, val);
                    if (val != null) {
                        estimatedBytes += val.toString().length() * 2L;
                    }
                }
                bufferedRows.add(row);

                if (rowCount > inlineMaxRows || estimatedBytes > inlineMaxBytes) {
                    exceedInline = true;
                    break;
                }
            }

            if (exceedInline) {
                if (DevNodeConstants.OUTPUT_MODE_INLINE.equals(mode)) {
                    throw new RuntimeException("内联数据超限（行数超过 " + inlineMaxRows + " 或体积超过 "
                            + inlineMaxBytes + " 字节），请将交付形态改为 table（" + DevNodeConstants.ERR_OUTPUT_FAILED + "）");
                }
                // auto 模式自动转 staging 表
                ctx.info("结果集超过内联上限（" + inlineMaxRows + " 行 / " + (inlineMaxBytes / 1024)
                        + " KB），自动转为物化 staging 表");
                String fullTable = createStagingTableInternal(target, ctx, columns);
                DevNodeOutput output = buildOutput(ctx, target.getConnectId(), DevNodeConstants.OUTPUT_KIND_TABLE,
                        DevNodeConstants.OUTPUT_PROVIDER_ENGINE, fullTable, 0, columnJson, null, sql);
                registerCreating(ctx, output);
                try (Connection secondConn = target.getDataSource().getConnection()) {
                    rowCount = DevStagingTables.writeStagingTable(secondConn, fullTable, columns, bufferedRows, rs);
                } catch (Exception e) {
                    markOutputFailed(output, "物化 staging 表失败：" + rootMessage(e));
                    throw e;
                }
                output.setRowCount(rowCount);
                ctx.info("staging 表物化完成：" + fullTable + "（共 " + rowCount + " 行）");
                res.rowCount = rowCount;
                res.output = output;
                res.previewRows = bufferedRows.size() > 1000 ? bufferedRows.subList(0, 1000) : bufferedRows;
                return res;
            }

            // 结果集在内联上限内
            String inlineJson = JSONUtil.toJsonStr(bufferedRows);
            ctx.info("返回内联结果集 " + rowCount + " 行（体积 " + (inlineJson.length() / 1024) + " KB）");
            DevNodeOutput output = buildOutput(ctx, target.getConnectId(), DevNodeConstants.OUTPUT_KIND_INLINE,
                    DevNodeConstants.OUTPUT_PROVIDER_ENGINE, null, rowCount, columnJson, inlineJson, sql);
            res.rowCount = rowCount;
            res.output = output;
            res.previewRows = bufferedRows;
            return res;
        }
    }

    private String createStagingTableInternal(DevTargetResolver.Target target, DevNodeContext ctx,
                                             List<ColumnMeta> columns) throws SQLException {
        String stagingTable = DevStagingTables.stagingTableName(
                ctx.getFlowRunId(),
                ctx.getNode() == null ? "" : ctx.getNode().getCatalogId(),
                DevNodeConstants.DEFAULT_OUTPUT_NAME,
                ctx.getExecutionToken(),
                ctx.getAttemptNo());
        String fullTable = DevStagingTables.qualifyTableName(stagingSchema, stagingTable);
        try (Connection secondConn = target.getDataSource().getConnection()) {
            DevStagingTables.createStagingTable(secondConn, fullTable, columns);
        }
        return fullTable;
    }

    private DevNodeOutput buildOutput(DevNodeContext ctx, String connectId, String kind, String provider,
                                      String tableName, long rowCount, String columnJson, String inlineJson,
                                      String sourceSql) {
        DevNodeOutput output = new DevNodeOutput();
        output.setOutputName(DevNodeConstants.DEFAULT_OUTPUT_NAME);
        output.setOutputKind(kind);
        String realProvider = DevValues.firstNonEmpty(provider, DevNodeConstants.OUTPUT_PROVIDER_ENGINE);
        output.setProvider(realProvider);
        output.setManaged(DevNodeConstants.OUTPUT_PROVIDER_EXTERNAL.equalsIgnoreCase(realProvider)
                ? DevNodeConstants.OUTPUT_MANAGED_EXTERNAL : DevNodeConstants.OUTPUT_MANAGED_STAGING);
        output.setStatus(DevNodeConstants.OUTPUT_STATUS_CREATING);
        output.setConnectId(connectId);
        output.setTableName(tableName);
        output.setRowCount(rowCount);
        output.setColumnJson(columnJson);
        output.setInlineJson(inlineJson);
        output.setSourceSql(sourceSql);
        return output;
    }

    /**
     * 写表前把输出登记为 creating（引擎发布时才改成 active）。
     * 登记失败只告警：不能因为监控侧的问题阻断实际的数据搬运。
     */
    private void registerCreating(DevNodeContext ctx, DevNodeOutput output) {
        if (output == null || !ctx.hasRunContext()) {
            return;
        }
        try {
            ctx.fillOutputOrigin(output);
            outputStore.insert(output);
        } catch (Exception e) {
            ctx.warn("登记节点输出失败（不影响执行，发布时会重试）：" + rootMessage(e));
        }
    }

    /** 把本次已登记的输出置为 failed（登记之前就失败的输出无需处理） */
    private void markOutputFailed(DevNodeOutput output, String message) {
        if (output == null || output.getOutputId() == null || output.getOutputId().isEmpty()) {
            return;
        }
        try {
            String text = message == null ? "" : message;
            outputStore.markFailed(output.getOutputId(), text.length() <= 1000 ? text : text.substring(0, 1000));
        } catch (Exception ignored) {
            // 置失败失败不影响节点本身的失败结果
        }
    }

    private List<Map<String, Object>> extractPreviewFromTable(DevTargetResolver.Target target, String fullTable,
                                                             List<ColumnMeta> columns) {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = target.getDataSource().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM " + fullTable)) {
            ps.setMaxRows(1000);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new LinkedHashMap<>();
                    for (ColumnMeta col : columns) {
                        map.put(col.getName(), rs.getObject(col.getName()));
                    }
                    list.add(map);
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    /** 读一张表的列结构（不读数据）：用于 script / external 输出登记 */
    private List<ColumnMeta> extractTableColumns(Connection connection, String tableName) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM " + tableName + " WHERE 1 = 0")) {
            try (ResultSet rs = ps.executeQuery()) {
                return DevStagingTables.extractColumns(rs.getMetaData());
            }
        } catch (Exception e) {
            logger.warn("读取表[{}]列结构失败：{}", tableName, e.getMessage());
            return null;
        }
    }

    /** 三期 output_schema：列结构拿不到时只告警，不阻断（避免驱动兼容问题误伤正常执行） */
    private void validateSchema(DevNodeContext ctx, List<ColumnMeta> columns, String outputName) {
        String schema = ctx.getTask() == null ? "" : ctx.getTask().getOutputSchema();
        if (schema == null || schema.trim().isEmpty()) {
            return;
        }
        if (columns == null) {
            ctx.warn("输出[" + outputName + "]无法读取列结构，跳过 output_schema 校验");
            return;
        }
        DevOutputSchema.validate(schema, columns, outputName);
    }

    private void markAllFailed(List<ScriptOutput> outputs, String message) {
        if (outputs == null) {
            return;
        }
        for (ScriptOutput output : outputs) {
            markOutputFailed(output.output, message);
        }
    }

    private List<Map<String, Object>> extractPreviewRows(PreparedStatement statement) throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (ResultSet resultSet = statement.getResultSet()) {
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            while (resultSet.next() && rows.size() < 1000) {
                Map<String, Object> map = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String colName = metaData.getColumnLabel(i);
                    if (colName == null || colName.isEmpty()) {
                        colName = metaData.getColumnName(i);
                    }
                    map.put(colName, resultSet.getObject(i));
                }
                rows.add(map);
            }
        }
        return rows;
    }

    private void cancelQuietly(PreparedStatement statement) {
        try {
            statement.cancel();
        } catch (Exception ignored) {
        }
    }

    private String oneLine(String sql) {
        String text = sql.replaceAll("\\s+", " ").trim();
        return text.length() > 500 ? text.substring(0, 500) + "..." : text;
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    private static class OutputCaptureResult {
        long rowCount;
        DevNodeOutput output;
        List<Map<String, Object>> previewRows;
    }

    /** 二期 script provider：一个 ${out.<名>.table} 对应一张表 */
    private static class ScriptOutput {
        private final String name;
        private final String table;
        private final DevNodeOutput output;

        private ScriptOutput(String name, String table, DevNodeOutput output) {
            this.name = name;
            this.table = table;
            this.output = output;
        }
    }
}
