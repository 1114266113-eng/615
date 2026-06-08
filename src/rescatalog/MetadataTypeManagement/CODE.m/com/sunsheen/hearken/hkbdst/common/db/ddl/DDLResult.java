package com.sunsheen.hearken.hkbdst.common.db.ddl;

import java.util.ArrayList;
import java.util.List;

/**
 * DDL生成结果
 * 包含建表SQL和注释SQL
 */
public class DDLResult {
    private final String createTableSql;
    private final List<String> commentSqls;

    public DDLResult(String createTableSql, List<String> commentSqls) {
        this.createTableSql = createTableSql;
        this.commentSqls = commentSqls != null ? commentSqls : new ArrayList<>();
    }

    public String getCreateTableSql() {
        return createTableSql;
    }

    public List<String> getCommentSqls() {
        return commentSqls;
    }

    /**
     * 获取所有SQL（建表SQL + 注释SQL），按顺序执行
     */
    public List<String> getAllSqls() {
        List<String> allSqls = new ArrayList<>();
        // 拆分建表SQL为多条（可能存在多条DDL语句）
        String[] parts = createTableSql.split(";\\s*");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                allSqls.add(trimmed);
            }
        }
        allSqls.addAll(commentSqls);
        return allSqls;
    }
}