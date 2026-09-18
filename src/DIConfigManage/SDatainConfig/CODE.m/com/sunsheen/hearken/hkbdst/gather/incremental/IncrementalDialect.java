package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/** 增量方言策略：收口各库的标识符引用、增量谓词、水位绑定与流式读取差异 */
public interface IncrementalDialect {

    /** 该库是否支持增量采集；不支持时由 Planner 明确报错，不做静默降级 */
    default boolean supportsIncremental() {
        return true;
    }

    /** 标识符引用（列名/字段名） */
    String quoteIdentifier(String identifier);

    /** 源表引用：默认裸表名；PG 系需带 schema 限定（search_path 不含目标 schema 会报 relation does not exist） */
    default String sourceTableRef(String table, String schema) {
        return table;
    }

    /** 增量谓词，形如：已引用字段名 > ? */
    String buildWhere(String quotedField);

    /** 水位参数绑定：数值型转 BigDecimal，其余按字符串绑定，交由数据库隐式转换 */
    void bindWatermark(PreparedStatement ps, int index, String value, String fieldType) throws SQLException;

    /** 流式游标配置：按库设置 fetchSize / 自动提交，保证大表流式读取不把结果集全量装入内存 */
    void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException;

    /** 释放流式资源：恢复被本方言改动的连接状态（如 autoCommit），默认无操作 */
    void releaseStreaming(Connection conn) throws SQLException;

    /** 解析源表 schema：默认取连接 db_schema（不探测）；PG 系按 db_public → public → db_schema 逐个探测 */
    String resolveSourceSchema(IDataPort queryPort, Map<String, Object> connectInfo,
                               String table, String connectId);

    /** 读取指定 schema 下源表字段名（统一小写），用于增量字段白名单校验 */
    Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                  String table, String connectId, String schema);
}
