package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

/** 增量计划（Context）：旧采集组件唯一接触的对象，增量语义与库差异封装在此与 IncrementalDialect 内 */
@Slf4j
public class IncrementalPlan {

    private final IncrementalDialect dialect;
    /** 源表所在 schema（PG 系由连接解析，用于给源表加限定；其余库为空表示不限定） */
    private final String sourceSchema;
    /** 任务是否配置了增量（gather_mode=2） */
    private final boolean active;
    /** 是否在采集前清空目标表（gather_mode=0：全量采集-每次采集清空表） */
    private final boolean truncateBeforeLoad;
    /** 增量字段（源表字段名） */
    private final String field;
    /** 增量字段类型（用于水位参数绑定） */
    private final String fieldType;
    /** 上次水位（为空表示首次，等同全量） */
    private final String watermark;
    /** 已按方言引用的增量字段名 */
    private final String quotedField;

    /** 本次是否出现目标表写入失败（存在失败则不推进水位，避免数据被跳过） */
    private final AtomicBoolean insertFailed = new AtomicBoolean(false);
    /** 本次读到的最大水位（结果按增量字段升序，最后一个非空值即最大） */
    private volatile String maxWatermark;

    IncrementalPlan(IncrementalDialect dialect, boolean active, String field, String fieldType,
                    String watermark, String sourceSchema) {
        this(dialect, active, false, field, fieldType, watermark, sourceSchema);
    }

    IncrementalPlan(IncrementalDialect dialect, boolean active, boolean truncateBeforeLoad,
                    String field, String fieldType, String watermark, String sourceSchema) {
        this.dialect = dialect;
        this.active = active;
        this.truncateBeforeLoad = truncateBeforeLoad;
        this.field = field;
        this.fieldType = fieldType;
        this.watermark = watermark;
        this.sourceSchema = sourceSchema;
        this.quotedField = field == null ? null : dialect.quoteIdentifier(field);
    }

    /**
     * 非增量任务：仅用于承载流式配置与源表限定，不做任何过滤与水位推进。
     *
     * @param dialect             源库方言
     * @param sourceSchema        源表 schema
     * @param truncateBeforeLoad  是否采集前清空目标表（全量-每次采集清空表）
     */
    static IncrementalPlan inactive(IncrementalDialect dialect, String sourceSchema,
                                    boolean truncateBeforeLoad) {
        return new IncrementalPlan(dialect, false, truncateBeforeLoad, null, null, null, sourceSchema);
    }

    /** 任务是否配置了增量 */
    public boolean active() {
        return active;
    }

    /** 是否需要在采集前清空目标表（全量采集-每次采集清空表） */
    public boolean truncateBeforeLoad() {
        return truncateBeforeLoad;
    }

    /** 本次是否真正带增量过滤（配置了增量且已有水位） */
    public boolean useFilter() {
        return active && quotedField != null && watermark != null && !watermark.isEmpty();
    }

    /** 源表引用：PG 系加 schema 限定；其余库裸表名（MySQL 由 URL 选库，Oracle / 达梦 连接用户即 owner） */
    public String sourceTableRef(String sourceTable) {
        return dialect.sourceTableRef(sourceTable, sourceSchema);
    }

    /** 源查询 SQL：增量时按字段升序（保证最后一个非空值即本次最大水位），有水位再加「字段 > ?」过滤 */
    public String selectSql(String sourceTable) {
        String sql = "select * from " + sourceTableRef(sourceTable);
        if (!active) {
            return sql;
        }
        if (useFilter()) {
            sql = sql + " where " + dialect.buildWhere(quotedField);
        }
        return sql + " order by " + quotedField + " asc";
    }

    /** 计数：与源查询使用同一过滤条件，保证进度分母与实际采集数不漂移 */
    public long count(IDataPort queryPort, String sourceTable, String persistenceUnit) {
        Map<String, Object> param = new HashMap<>();
        param.put("table_name", sourceTableRef(sourceTable));
        param.put("system_persistenceUnit", persistenceUnit);
        if (useFilter()) {
            param.put("dataId", "Bdst_base.select_count_where");
            param.put("incremental_field", quotedField);
            param.put("incremental_value", watermark);
        } else {
            param.put("dataId", "Bdst_base.select_count");
        }
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryPort.run(param);
        if (list == null || list.isEmpty()) {
            return 0L;
        }
        Object count = list.get(0).get("count");
        return count instanceof Number ? ((Number) count).longValue() : 0L;
    }

    /** 流式游标配置 + 水位参数绑定（作用于源连接的 PreparedStatement） */
    public void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException {
        dialect.configureStreaming(conn, ps, databaseType);
        if (useFilter()) {
            dialect.bindWatermark(ps, 1, watermark, fieldType);
        }
    }

    /** 释放流式资源：恢复被方言改动的连接状态（如 autoCommit），异常只记日志 */
    public void releaseStreaming(Connection conn) {
        try {
            dialect.releaseStreaming(conn);
        } catch (Exception e) {
            log.warn("增量采集释放流式资源失败：{}", e.getMessage());
        }
    }

    /** 记录本次读到的最大水位（仅增量任务） */
    public void trackRow(Map<String, Object> row) {
        if (!active) {
            return;
        }
        Object value = extractFieldValue(row, field);
        if (value != null) {
            maxWatermark = String.valueOf(value);
        }
    }

    /** 目标表写入失败：本次不推进水位 */
    public void markInsertFailed() {
        insertFailed.set(true);
    }

    /** 推进水位：非空才覆盖 incremental_value，始终刷新时间；有写入失败则不推进；水位更新失败抛异常（静默吞掉会让增量任务每轮退化为全量采集） */
    public void commitWatermark(IDataPort savePort, String inDbConfigId) {
        if (!active) {
            return;
        }
        if (insertFailed.get()) {
            log.warn("本次采集存在写入失败，不推进增量水位 in_db_config_id={}", inDbConfigId);
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        data.put("incremental_value", maxWatermark == null ? "" : maxWatermark);
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "Bdst_base.update_incremental_value");
        param.put("data", data);
        try {
            savePort.run(param);
        } catch (Exception e) {
            throw new RuntimeException("推进增量水位失败，任务[" + inDbConfigId
                    + "]增量字段[" + field + "]水位未更新，请检查后重试", e);
        }
        log.info("增量水位已推进 in_db_config_id={}, incremental_field={}, watermark={}",
                inDbConfigId, field, maxWatermark);
    }

    /** 按字段名（忽略大小写）取值，兼容 Oracle / 达梦 等返回大写列名的驱动 */
    private Object extractFieldValue(Map<String, Object> row, String field) {
        if (row == null || field == null) {
            return null;
        }
        Object value = row.get(field);
        if (value != null) {
            return value;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(field)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
