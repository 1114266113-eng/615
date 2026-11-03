package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLTimeoutException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevHiveDdlProperties;
import com.sunsheen.hearken.hkbdst.offlinedev.DevSqlScripts;

/**
 * SQL 节点执行器：{@code hive / sparksql / hiveddl} 三类节点按 SQL 执行（设计 §5.4）。
 *
 * <p>执行链路：替换脚本占位符（{@code ${bizdate}} 等）→ 按 {@code bdst_dev_task.target_connect_id}
 * 取目标库数据源（为空回落系统主库并记 {@code [WARN]}）→ 按 {@code ;} 拆多条语句逐条执行 →
 * 记录影响行数 / 结果集行数。
 *
 * <p>「真跑 Hive / SparkSQL」依赖的是目标库里<b>已经配好</b>的连接（HiveServer2 / Spark Thrift JDBC），
 * 平台本身不带大数据运行时——本执行器做的就是把脚本文本按 SQL 发给那个库，与既有采集 / Excel 导入
 * 用同一套数据源解析口径。
 *
 * <p>超时：{@code Statement.setQueryTimeout(sec)}（JDBC 唯一能真正打断语句的手段），
 * 触发 {@link SQLTimeoutException} 后再 {@code statement.cancel()}（设计 §5.8 B1）。
 * 节点终态由骨架带 CAS 写入，本类不碰状态。
 */
@Service("DevSqlNodeExecutor")
public class SqlNodeExecutor implements DevNodeExecutor {

    /** 单个结果集预览最多行数：避免内存溢出与 result_json 超大 */
    private static final int MAX_SET_PREVIEW_ROWS = 1000;

    /** 最多保留预览的结果集个数 */
    private static final int MAX_RESULT_SETS = 10;

    /** 所有结果集累计总预览行数上限 */
    private static final int MAX_TOTAL_PREVIEW_ROWS = 5000;

    /** 结果集行数统计上限：避免一个全表 SELECT 把执行线程与日志拖死 */
    private static final long MAX_COUNT_ROWS = 1_000_000L;

    @Autowired
    private DevTargetResolver targetResolver;

    @Autowired
    private DevHiveDdlProperties hiveDdlProperties;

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
        // 切分口径与保存侧（HiveDDL 的「只允许写 SQL」校验）共用 DevSqlScripts，避免两边不一致
        List<String> statements = DevSqlScripts.splitStatements(script);
        if (statements.isEmpty()) {
            return DevNodeResult.fail(DevNodeConstants.ERR_EMPTY_SCRIPT, "脚本里没有可执行的 SQL 语句");
        }

        DevTargetResolver.Target target;
        try {
            String connectId = ctx.getTask().getTargetConnectId();
            // Hive / HiveDDL 节点的执行库固定在系统配置文件里（页面不选库）
            if (DevNodeConstants.FIXED_CONNECT_NODE_TYPES.contains(ctx.getTask().getNodeType())) {
                connectId = hiveDdlProperties.getConnectId();
            }
            target = targetResolver.resolve(connectId);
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
        List<Map<String, Object>> resultSets = new ArrayList<>();
        List<Map<String, Object>> lastResultSet = null;
        int totalPreviewRows = 0;
        int currentIndex = 0;

        try (Connection connection = target.getDataSource().getConnection()) {
            for (int index = 0; index < statements.size(); index++) {
                currentIndex = index;
                String rawSql = statements.get(index);
                String sql = ctx.resolvePlaceholders(rawSql);
                String displaySql = oneLine(sql);
                ctx.info("[SQL " + (index + 1) + "/" + statements.size() + "] " + displaySql);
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
                        int budgetLeft = Math.max(0, MAX_TOTAL_PREVIEW_ROWS - totalPreviewRows);
                        int maxRowsForThisSet = 0;
                        if (resultSets.size() >= MAX_RESULT_SETS) {
                            ctx.warn("[SQL " + (index + 1) + "/" + statements.size() + "] 结果集数量已达上限 "
                                    + MAX_RESULT_SETS + " 个，本结果集仅统计行数，省略行数据预览");
                        } else if (budgetLeft <= 0) {
                            ctx.warn("[SQL " + (index + 1) + "/" + statements.size() + "] 累计预览行数已达上限 "
                                    + MAX_TOTAL_PREVIEW_ROWS + " 行，本结果集仅统计行数，省略行数据预览");
                        } else {
                            maxRowsForThisSet = Math.min(MAX_SET_PREVIEW_ROWS, budgetLeft);
                        }

                        ExtractedResult extracted = extractRows(statement, ctx, index + 1, statements.size(), maxRowsForThisSet);
                        readRows += extracted.totalCount;
                        totalPreviewRows += extracted.rows.size();
                        lastResultSet = extracted.rows;

                        boolean truncated = extracted.totalCount > extracted.rows.size();

                        Map<String, Object> setMap = new LinkedHashMap<>();
                        setMap.put("index", index + 1);
                        setMap.put("sql", displaySql);
                        setMap.put("columns", extracted.columns);
                        setMap.put("rows", extracted.rows);
                        setMap.put("row_count", extracted.totalCount);
                        setMap.put("truncated", truncated);

                        resultSets.add(setMap);
                    } else {
                        int updated = statement.getUpdateCount();
                        writeRows += Math.max(updated, 0);
                        ctx.info("[SQL " + (index + 1) + "/" + statements.size() + "] 影响行数：" + Math.max(updated, 0));
                    }
                }
            }
        } catch (SQLTimeoutException e) {
            String message = "目标库[" + target.getConnectId() + "] 执行第 " + (currentIndex + 1) + "/" + statements.size()
                    + " 条语句超时（超时 " + ctx.getTask().getTimeoutValue() + " " + ctx.getTask().getTimeoutUnit() + "）：" + e.getMessage();
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        } catch (Exception e) {
            // 错误信息带上目标库：同一段 SQL 在不同库上的报错完全不同，不写清楚就难定位（尤其回落系统主库时）
            String message = "目标库[" + target.getConnectId() + "]"
                    + (target.isFallbackDefault() ? "（未指定目标库，回落系统主库）" : "")
                    + " 执行第 " + (currentIndex + 1) + "/" + statements.size() + " 条语句失败：" + rootMessage(e);
            ctx.error("执行失败：" + message);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, message);
        }

        ctx.info("执行完成：语句 " + statements.size() + " 条，读取行数 " + readRows + "，影响行数 " + writeRows);
        Map<String, Object> metrics = DevNodeResult.metrics(
                "target_connect_id", target.getConnectId(),
                "statements", statements.size(),
                "read_rows", readRows,
                "write_rows", writeRows,
                "timeout_sec", timeoutSeconds);
        if (!resultSets.isEmpty()) {
            metrics.put("result_sets", resultSets);
        }
        if (lastResultSet != null) {
            metrics.put("data", lastResultSet);
        }
        return DevNodeResult.ok(readRows, writeRows, metrics);
    }

    private static class ExtractedResult {
        final List<String> columns;
        final List<Map<String, Object>> rows;
        final long totalCount;

        ExtractedResult(List<String> columns, List<Map<String, Object>> rows, long totalCount) {
            this.columns = columns;
            this.rows = rows;
            this.totalCount = totalCount;
        }
    }

    /** 统计并提取结果集行数据与列元数据（按容量护栏截断预览行） */
    private ExtractedResult extractRows(PreparedStatement statement, DevNodeContext ctx,
                                        int sqlIndex, int totalStatements, int maxPreviewRows) throws Exception {
        List<String> columns = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        long totalCount = 0;
        try (ResultSet resultSet = statement.getResultSet()) {
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            for (int i = 1; i <= columnCount; i++) {
                String colName = metaData.getColumnLabel(i);
                if (colName == null || colName.isEmpty()) {
                    colName = metaData.getColumnName(i);
                }
                columns.add(colName);
            }

            while (resultSet.next()) {
                totalCount++;
                if (rows.size() < maxPreviewRows) {
                    Map<String, Object> map = new LinkedHashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        String colName = columns.get(i - 1);
                        map.put(colName, resultSet.getObject(i));
                    }
                    rows.add(map);
                }
                if (totalCount >= MAX_COUNT_ROWS) {
                    ctx.warn("[SQL " + sqlIndex + "/" + totalStatements + "] 结果集超过 " + MAX_COUNT_ROWS + " 行，行数统计提前截断");
                    break;
                }
            }
        }
        String previewHint = "";
        if (totalCount > rows.size()) {
            if (rows.isEmpty()) {
                previewHint = "（已省略数据预览）";
            } else {
                previewHint = "（已保留前 " + rows.size() + " 条供展示与下载）";
            }
        }
        ctx.info("[SQL " + sqlIndex + "/" + totalStatements + "] 返回结果集 " + totalCount + " 行" + previewHint);
        return new ExtractedResult(columns, rows, totalCount);
    }

    private void cancelQuietly(PreparedStatement statement) {
        try {
            statement.cancel();
        } catch (Exception ignored) {
            // cancel 失败不影响超时判定
        }
    }

    /** 日志里每条语句只留一行、限长，避免长脚本把日志刷爆 */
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
}
