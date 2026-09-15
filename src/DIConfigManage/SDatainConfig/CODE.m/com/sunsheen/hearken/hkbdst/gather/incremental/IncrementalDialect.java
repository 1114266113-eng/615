package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 增量方言策略：把「多种类型数据库的增量差异」全部收口在此，旧采集组件不感知任何库差异。
 *
 * <p>五库差异集中体现在四件事上：
 * <ol>
 *   <li>标识符引用：MySQL 反引号；PostgreSQL / Oracle / 达梦 / 人大金仓 双引号</li>
 *   <li>增量谓词：统一为「字段 &gt; 占位符」，如后续需要可各自分化</li>
 *   <li>水位参数绑定：数值型转 BigDecimal，日期/字符串按字符串绑定</li>
 *   <li>流式游标：MySQL 用 Integer.MIN_VALUE；PostgreSQL / 达梦 / 人大金仓 需 autoCommit=false；Oracle 用 fetchSize 预取</li>
 * </ol>
 */
public interface IncrementalDialect {

    /**
     * 该库是否支持增量采集。
     * 未识别的库返回 false：仍可提供通用流式配置（保证非增量任务行为不变），
     * 但启用增量时由 Planner 明确报错，不做静默降级。
     */
    default boolean supportsIncremental() {
        return true;
    }

    /** 标识符引用（列名/字段名） */
    String quoteIdentifier(String identifier);

    /** 增量谓词，形如：已引用字段名 &gt; ? */
    String buildWhere(String quotedField);

    /** 水位参数绑定：数值型转 BigDecimal，其余按字符串绑定，交由数据库隐式转换 */
    void bindWatermark(PreparedStatement ps, int index, String value, String fieldType) throws SQLException;

    /** 流式游标配置：按库设置 fetchSize / 自动提交，保证大表流式读取不把结果集全量装入内存 */
    void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException;

    /** 释放流式资源：恢复被本方言改动的连接状态（如 autoCommit），默认无操作 */
    void releaseStreaming(Connection conn) throws SQLException;

    /**
     * 读取源表字段名集合（统一小写），用于增量字段白名单校验。
     *
     * @param queryPort      查询构件（QueryDataForListComponent）
     * @param connectInfo    源库连接配置（StructuredGather.selectConfigById 的结果）
     * @param table          源表名
     * @param connectId      源库连接ID（作为 persistenceUnit）
     */
    Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                  String table, String connectId);
}
