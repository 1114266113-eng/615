package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * SQL 脚本文本工具：语句切分与「只允许写 SQL」的校验（SQL 类节点 / HiveDDL 节点共用）。
 *
 * <p><b>为什么单独一个类</b>：同一套切分口径有两个使用方——
 * <ul>
 *   <li>执行侧的 {@code SqlNodeExecutor}：按切分结果逐条发往目标库；</li>
 *   <li>保存侧的 {@code DevTaskSaveComponent}：HiveDDL 节点「只允许写 SQL 语句」在落库前就拦下，
 *       而不是等到运行时才报错。</li>
 * </ul>
 * 两处共用一份实现，避免「编辑器放行的脚本执行器跑不了」这类口径不一致。
 *
 * <p>切分不追求完整 SQL 解析（那要引第三方方言库），只覆盖脚本编辑器里会出现的情形：
 * 按 {@code ;} 拆语句，忽略单引号 / 双引号字符串里的分号与 {@code --} / 块注释。
 */
public final class DevSqlScripts {

    /**
     * 允许作为语句开头的 SQL 关键字（DDL / DML / DQL / 会话与元数据语句）。
     *
     * <p>口径是「是 SQL 语句即可」，不限于建表：HiveDDL 节点虽然以建表为主，
     * 但 {@code DROP TABLE IF EXISTS ...} 这种清理语句同样要放行。
     */
    private static final Set<String> SQL_KEYWORDS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "select", "insert", "update", "delete", "merge", "upsert", "replace", "values",
            "create", "alter", "drop", "truncate", "comment", "rename", "add", "purge",
            "grant", "revoke", "show", "describe", "desc", "explain", "analyze", "use", "set",
            "with", "call", "load", "msck", "refresh", "cache", "uncache", "optimize",
            "export", "import", "lock", "unlock", "commit", "rollback", "start", "vacuum")));

    private DevSqlScripts() {
    }

    /**
     * 按 {@code ;} 拆语句（忽略字符串字面量里的分号与 {@code --} / 块注释），
     * 结果已 trim 并去掉空语句。
     */
    public static List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
        if (script == null) {
            return statements;
        }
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

    /**
     * 校验「脚本里只能写 SQL 语句」：逐条语句取开头关键字，不在 SQL 关键字白名单内即拒绝。
     *
     * <p>空脚本 / 只有注释的脚本直接放行（那是「没写内容」，由执行侧的 {@code EMPTY_SCRIPT} 兜底），
     * 这里只拦「写成了 JSON / Python / Shell 等非 SQL 内容」。
     *
     * @param script 脚本文本
     * @param subject 报错前缀，形如「HiveDDL 节点只允许写 SQL 语句」
     * @throws RuntimeException 存在非 SQL 语句时抛出，消息里带上第几条与语句片段
     */
    public static void requireSqlOnly(String script, String subject) {
        List<String> statements = splitStatements(script);
        for (int index = 0; index < statements.size(); index++) {
            String statement = statements.get(index);
            String keyword = firstKeyword(statement);
            if (SQL_KEYWORDS.contains(keyword)) {
                continue;
            }
            throw new RuntimeException(subject + "：第 " + (index + 1) + " 条语句不是可识别的 SQL 语句（以「"
                    + (keyword.isEmpty() ? "?" : keyword) + "」开头）：" + oneLine(statement)
                    + "。请改为 SELECT / INSERT / CREATE / ALTER / DROP 等 SQL 语句");
        }
    }

    /** 语句的第一个词（小写）；跳过前导空白 / 括号 / {@code /* 注释}，取不到时返回空串 */
    public static String firstKeyword(String statement) {
        String text = statement == null ? "" : statement.trim();
        int index = 0;
        while (index < text.length()) {
            char c = text.charAt(index);
            if (Character.isWhitespace(c) || c == '(') {
                index++;
                continue;
            }
            break;
        }
        int start = index;
        while (index < text.length()) {
            char c = text.charAt(index);
            if (Character.isWhitespace(c) || c == '(' || c == ';') {
                break;
            }
            index++;
        }
        return text.substring(start, index).toLowerCase(Locale.ROOT);
    }

    /** 日志 / 报错里每条语句只留一行、限长，避免长脚本把消息刷爆 */
    public static String oneLine(String sql) {
        String text = sql == null ? "" : sql.replaceAll("\\s+", " ").trim();
        return text.length() > 200 ? text.substring(0, 200) + "..." : text;
    }

    private static void addStatement(List<String> statements, String sql) {
        String text = sql == null ? "" : sql.trim();
        if (!text.isEmpty()) {
            statements.add(text);
        }
    }
}
