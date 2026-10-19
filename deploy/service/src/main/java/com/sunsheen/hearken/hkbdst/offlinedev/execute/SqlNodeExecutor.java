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

    /** 结果集行数统计上限：避免一个全表 SELECT 把执行线程与日志拖死 */
    private static final long MAX_COUNT_ROWS = 1_000_000L;

    @Autowired
    private DevTargetResolver targetResolver;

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
        List<String> statements = splitStatements(script);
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
        List<Map<String, Object>> lastResultSet = null;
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
                        List<Map<String, Object>> rows = extractRows(statement, ctx);
                        readRows += rows.size();
                        lastResultSet = rows;
                    } else {
                        int updated = statement.getUpdateCount();
                        writeRows += Math.max(updated, 0);
                        ctx.info("影响行数：" + Math.max(updated, 0));
                    }
                }
            }
        } catch (SQLTimeoutException e) {
            String message = "目标库[" + target.getConnectId() + "] 节点执行超时（超时 "
                    + ctx.getTask().getTimeoutValue() + " " + ctx.getTask().getTimeoutUnit() + "）：" + e.getMessage();
            ctx.error(message);
            return DevNodeResult.fail(DevNodeConstants.ERR_TIMEOUT, message);
        } catch (Exception e) {
            // 错误信息带上目标库：同一段 SQL 在不同库上的报错完全不同，不写清楚就难定位（尤其回落系统主库时）
            String message = "目标库[" + target.getConnectId() + "]"
                    + (target.isFallbackDefault() ? "（未指定目标库，回落系统主库）" : "") + "：" + rootMessage(e);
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
        if (lastResultSet != null) {
            metrics.put("data", lastResultSet);
        }
        return DevNodeResult.ok(readRows, writeRows, metrics);
    }

    /** 统计并提取结果集行数据（最多保留 1000 行用于前端展示与导出，避免内存溢出） */
    private List<Map<String, Object>> extractRows(PreparedStatement statement, DevNodeContext ctx) throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        long totalCount = 0;
        try (ResultSet resultSet = statement.getResultSet()) {
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            while (resultSet.next()) {
                totalCount++;
                if (rows.size() < 1000) {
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
                if (totalCount >= MAX_COUNT_ROWS) {
                    ctx.warn("结果集超过 " + MAX_COUNT_ROWS + " 行，行数统计提前截断");
                    break;
                }
            }
        }
        ctx.info("返回结果集 " + totalCount + " 行" + (totalCount > 1000 ? "（已保留前 1000 条供展示与下载）" : ""));
        return rows;
    }

    private void cancelQuietly(PreparedStatement statement) {
        try {
            statement.cancel();
        } catch (Exception ignored) {
            // cancel 失败不影响超时判定
        }
    }

    /**
     * 脚本拆语句：按 {@code ;} 拆，忽略字符串字面量里的分号与 {@code --} / {@code ...} 注释。
     *
     * <p>不追求完整 SQL 解析（那要引第三方方言库），只覆盖脚本编辑器里会出现的情形：
     * 单引号 / 双引号字符串、行注释、块注释。
     */
    private List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : '\0';
            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    current.append('\n');
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (!inSingleQuote && !inDoubleQuote && c == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }
            if (!inSingleQuote && !inDoubleQuote && c == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                current.append(c);
                continue;
            }
            if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                current.append(c);
                continue;
            }
            if (c == ';' && !inSingleQuote && !inDoubleQuote) {
                addStatement(statements, current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        addStatement(statements, current.toString());
        return statements;
    }

    private void addStatement(List<String> statements, String sql) {
        String text = sql == null ? "" : sql.trim();
        if (!text.isEmpty()) {
            statements.add(text);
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
