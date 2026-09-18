package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/** 增量方言抽象基类：承载公共逻辑，子类只需给出标识符引用、字段元数据 dataId 与游标要求 */
public abstract class AbstractIncrementalDialect implements IncrementalDialect {

    /** 服务端游标的默认 fetchSize（Oracle/PostgreSQL/达梦/人大金仓） */
    protected static final int DEFAULT_FETCH_SIZE = 1000;

    @Override
    public String buildWhere(String quotedField) {
        return quotedField + " > ?";
    }

    @Override
    public void bindWatermark(PreparedStatement ps, int index, String value, String fieldType) throws SQLException {
        if (isNumeric(fieldType)) {
            try {
                ps.setBigDecimal(index, new BigDecimal(value));
                return;
            } catch (NumberFormatException ignore) {
                // 水位值与声明类型不一致时退回字符串绑定，交由数据库隐式转换
            }
        }
        ps.setString(index, value);
    }

    @Override
    public void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException {
        if (requireAutoCommitOff() && conn.getAutoCommit()) {
            // PG / 达梦 / 人大金仓：不关闭自动提交则 fetchSize 被忽略、结果集全量入内存
            conn.setAutoCommit(false);
        }
        ps.setFetchSize(fetchSize());
    }

    @Override
    public void releaseStreaming(Connection conn) throws SQLException {
        if (requireAutoCommitOff() && conn != null && !conn.getAutoCommit()) {
            conn.setAutoCommit(true);
        }
    }

    @Override
    public String resolveSourceSchema(IDataPort queryPort, Map<String, Object> connectInfo,
                                      String table, String connectId) {
        // 默认取 db_schema 不探测；PG 系由 PostgreSqlIncrementalDialect 覆盖为按候选探测
        return str(connectInfo.get("db_schema"));
    }

    @Override
    public Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                         String table, String connectId, String schema) {
        if (str(schema).isEmpty()) {
            return new HashSet<>();
        }
        return loadColumns(queryPort, connectInfo, table, connectId, schema);
    }

    /** 读取指定 schema 下的源表字段（统一小写）；PG 系探测候选 schema 时复用 */
    protected Set<String> loadColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                      String table, String connectId, String schemaParam) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", columnsDataId());
        param.put("persistenceUnit", connectId);
        param.put("tableName", table);
        param.put("dbSchema", schemaParam);
        fillColumnParams(param, connectInfo, table, connectId);

        List<Map<String, Object>> rows = (List<Map<String, Object>>) queryPort.run(param);
        Set<String> columns = new HashSet<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String name = str(row.get("COLUMN_NAME"));
                if (!name.isEmpty()) {
                    columns.add(name.toLowerCase());
                }
            }
        }
        return columns;
    }

    /** 字段查询用的 schema 候选，默认 db_schema；PG 系需覆盖（那里 db_schema 是库名） */
    protected List<String> schemaCandidates(Map<String, Object> connectInfo) {
        return Collections.singletonList(str(connectInfo.get("db_schema")));
    }

    /** 源表字段元数据查询的 dataId（selectTableColumns.*） */
    protected abstract String columnsDataId();

    /** 子类按需补齐元数据查询参数（如 Oracle / 达梦 需要 owner） */
    protected void fillColumnParams(Map<String, Object> param, Map<String, Object> connectInfo,
                                    String table, String connectId) {
        // 默认无额外参数
    }

    /** 服务端游标 fetchSize，子类可按库调整 */
    protected int fetchSize() {
        return DEFAULT_FETCH_SIZE;
    }

    /** 是否需要关闭自动提交才走服务端游标 */
    protected boolean requireAutoCommitOff() {
        return false;
    }

    /** 增量字段类型是否为数值型（数值型水位用 BigDecimal 绑定） */
    protected static boolean isNumeric(String fieldType) {
        if (fieldType == null) {
            return false;
        }
        String type = fieldType.toLowerCase();
        return type.contains("int") || type.contains("decimal") || type.contains("numeric")
                || type.contains("number") || type.contains("float") || type.contains("double")
                || type.contains("real") || type.contains("money") || type.contains("serial");
    }

    protected static String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
