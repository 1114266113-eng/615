package com.sunsheen.hearken.hkbdst.dedup.service;

import java.io.Writer;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 数据清洗执行追踪服务。
 *
 * <p>每次清洗/去重执行成功时，记录本次执行的输入/输出行数、清洗结果快照以及被移除行明细，
 * 供「去重效果追踪」页面按历史执行回看数据。
 *
 * <ul>
 *   <li>快照表 {SNAP_清洗表_运行号} 建在清洗结果表所在库，保留最近 {@link #KEEP_RUNS} 次；</li>
 *   <li>追踪元数据存放在 hkbdst_db 的 BDST_DEDUP_TRACE_RUN / BDST_DEDUP_TRACE_REMOVED；</li>
 *   <li>被移除行只存行标识与所属组保留标识，行内容展示时按 id 回查源表。</li>
 * </ul>
 */
@Service
public class DedupTraceService {

    private static final Logger log = LoggerFactory.getLogger(DedupTraceService.class);

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    /** 清洗结果表默认所在数据源 */
    private static final String DEFAULT_TRACE_DS = "hkbdstods";

    /** 每个规则保留的最近执行次数 */
    private static final int KEEP_RUNS = 10;
    /** 被移除行明细批量写入大小 */
    private static final int INSERT_BATCH = 2000;
    /** 追踪页明细导出时每批获取的行标识数 */
    private static final int EXPORT_BATCH = 2000;
    /** 重复组详情最多展示的被移除行数 */
    private static final int GROUP_DETAIL_LIMIT = 500;
    /** 单次执行记录列表最大返回条数 */
    private static final int RUN_LIST_LIMIT = 20;

    /** 追踪类型：按规则去重 */
    public static final String TYPE_DEDUP = "dedup";
    /** 追踪类型：复杂规则清洗 */
    public static final String TYPE_RULE = "rule";
    /** 追踪类型：大模型清洗 */
    public static final String TYPE_LLM = "llm";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 全局元数据字段中文名缓存（列名小写 -> 中文名），5 分钟刷新一次 */
    private volatile Map<String, String> globalMetaCache;
    private volatile long globalMetaCacheTime;

    // ==================== 写入追踪 ====================

    /** 生成本次执行的结果快照表名（达梦标识符长度控制在 90 以内） */
    public String snapshotName(String cleanTable, String runId) {
        String suffix = runId == null ? "" : runId.replaceAll("[^0-9]", "");
        if (suffix.isEmpty()) {
            suffix = String.valueOf(System.currentTimeMillis());
        }
        return snapshotName("SNAP_", cleanTable, suffix);
    }

    /** 生成本次执行的源表快照名（与结果快照区分前缀，避免同表执行时重名） */
    public String sourceSnapshotName(String sourceTable, String runId) {
        String suffix = runId == null ? "" : runId.replaceAll("[^0-9]", "");
        if (suffix.isEmpty()) {
            suffix = String.valueOf(System.currentTimeMillis());
        }
        return snapshotName("SRC_", sourceTable, suffix);
    }

    private String snapshotName(String prefix, String table, String suffix) {
        int keep = Math.max(1, 90 - prefix.length() - suffix.length() - 1);
        String base = table == null ? "" : table.toUpperCase();
        if (base.length() > keep) {
            base = base.substring(0, keep);
        }
        return prefix + base + "_" + suffix;
    }

    /**
     * 创建清洗结果快照表。追踪失败不影响主流程，仅记录日志。
     *
     * @return 快照表名，创建失败返回 null
     */
    public String createSnapshot(DataSource ds, String dbType, String cleanTable, String snapshot) {
        if (ds == null || cleanTable == null || cleanTable.isEmpty() || snapshot == null) {
            return null;
        }
        try {
            JdbcTemplate jt = new JdbcTemplate(ds);
            try {
                jt.execute("DROP TABLE " + quote(snapshot, dbType));
            } catch (Exception ignore) {
                // 快照表不存在时忽略
            }
            jt.execute("CREATE TABLE " + quote(snapshot, dbType)
                    + " AS SELECT * FROM " + quote(cleanTable, dbType));
            log.info("清洗结果快照创建成功 cleanTable={}, snapshot={}", cleanTable, snapshot);
            return snapshot;
        } catch (Exception e) {
            log.warn("创建清洗结果快照失败 cleanTable={}, snapshot={}：{}", cleanTable, snapshot, e.getMessage());
            return null;
        }
    }

    /**
     * 规则执行前为源表创建快照。
     * 清洗结果写回同一张表时，源表会被覆盖，只有快照才能还原被移除行明细。
     *
     * @return 快照表名，创建失败返回 null
     */
    public String createSourceSnapshot(String dsName, String dbType, String sourceTable, String runId) {
        if (sourceTable == null || sourceTable.isEmpty()) {
            return null;
        }
        String snapshot = createSnapshot(getDataSourceByName(dsName), dbType, sourceTable,
                sourceSnapshotName(sourceTable, runId));
        if (snapshot != null) {
            log.info("源表快照创建成功 sourceTable={}, snapshot={}", sourceTable, snapshot);
        }
        return snapshot;
    }

    /**
     * 记录一次「按规则去重」执行：写快照 + 被移除行明细（行标识与所属组保留标识）+ 执行汇总。
     *
     * @param sourceDs 源表/清洗表所在数据源
     */
    public void recordDedupTrace(String runId, String flowId, String flowName,
                                 String sourceTable, String cleanTable, String dsName, String dbType,
                                 String idColumn, String dedupStrategy, String dedupFields, String keepStrategy,
                                 long inputRows, long outputRows, List<String> partitionColumns, String orderDir) {
        String snapshot = snapshotName(cleanTable, runId);
        snapshot = createSnapshot(getDataSourceByName(dsName), dbType, cleanTable, snapshot);

        long removedRows = Math.max(0, inputRows - outputRows);
        Long groupCount = null;
        boolean removedDetail = false;
        if (idColumn != null && !idColumn.isEmpty()
                && partitionColumns != null && !partitionColumns.isEmpty() && removedRows > 0) {
            DataSource sourceDs = getDataSourceByName(dsName);
            if (sourceDs != null) {
                try {
                    groupCount = countGroups(sourceDs, dbType, sourceTable, idColumn, partitionColumns, orderDir);
                    deleteRemovedRows(runId);
                    long written = writeRemovedRows(runId, sourceDs, dbType, sourceTable, idColumn,
                            partitionColumns, orderDir);
                    removedDetail = written > 0;
                    log.info("写入被移除行明细 runId={}, rows={}, groups={}", runId, written, groupCount);
                } catch (Exception e) {
                    deleteRemovedRows(runId);
                    groupCount = null;
                    log.warn("写入被移除行明细失败 runId={}：{}", runId, e.getMessage());
                }
            }
        }

        Map<String, Object> trace = new LinkedHashMap<>();
        trace.put("run_id", runId);
        trace.put("flow_id", flowId);
        trace.put("flow_name", flowName);
        trace.put("trace_type", TYPE_DEDUP);
        trace.put("source_table", cut(sourceTable, 200));
        trace.put("clean_table", cut(cleanTable, 200));
        trace.put("clean_snapshot", snapshot);
        trace.put("snapshot_ds", dsName);
        trace.put("snapshot_db_type", dbType);
        trace.put("id_column", removedDetail ? cut(idColumn, 128) : "");
        trace.put("dedup_strategy", dedupStrategy);
        trace.put("dedup_fields", cut(dedupFields, 1000));
        trace.put("keep_strategy", keepStrategy);
        trace.put("input_rows", inputRows);
        trace.put("output_rows", outputRows);
        trace.put("removed_rows", removedRows);
        trace.put("group_count", groupCount);
        upsertTraceRun(trace);
        cleanupOldRuns(flowId);
    }

    /**
     * 记录一次「复杂规则 / 大模型」执行：写快照 + 可选的被移除行标识（无重复组概念）。
     */
    public void recordBasicTrace(String runId, String flowId, String flowName, String traceType,
                                 String sourceTable, String cleanTable, String dsName, String dbType,
                                 String idColumn, long inputRows, long outputRows, List<Object[]> removedPairs) {
        recordBasicTrace(runId, flowId, flowName, traceType, sourceTable, cleanTable, dsName, dbType,
                idColumn, inputRows, outputRows, null, removedPairs);
    }

    /**
     * 记录一次「复杂规则 / 大模型」执行，可附带执行前的源表快照。
     *
     * @param sourceSnapshot 源表快照（可为空），清洗结果覆盖源表时用于还原被移除行
     */
    public void recordBasicTrace(String runId, String flowId, String flowName, String traceType,
                                 String sourceTable, String cleanTable, String dsName, String dbType,
                                 String idColumn, long inputRows, long outputRows,
                                 String sourceSnapshot, List<Object[]> removedPairs) {
        String snapshot = null;
        if (cleanTable != null && !cleanTable.isEmpty()) {
            snapshot = createSnapshot(getDataSourceByName(dsName), dbType, cleanTable,
                    snapshotName(cleanTable, runId));
        }
        long removedRows = Math.max(0, inputRows - outputRows);
        boolean removedDetail = false;
        if (removedPairs != null && !removedPairs.isEmpty()) {
            try {
                deleteRemovedRows(runId);
                writeRemovedPairs(runId, removedPairs);
                removedDetail = true;
                removedRows = removedPairs.size();
            } catch (Exception e) {
                deleteRemovedRows(runId);
                log.warn("写入被移除行标识失败 runId={}：{}", runId, e.getMessage());
            }
        }

        Map<String, Object> trace = new LinkedHashMap<>();
        trace.put("run_id", runId);
        trace.put("flow_id", flowId);
        trace.put("flow_name", flowName);
        trace.put("trace_type", traceType);
        trace.put("source_table", cut(sourceTable, 200));
        trace.put("clean_table", cut(cleanTable, 200));
        trace.put("clean_snapshot", snapshot);
        trace.put("source_snapshot", sourceSnapshot == null ? "" : cut(sourceSnapshot, 200));
        trace.put("snapshot_ds", dsName);
        trace.put("snapshot_db_type", dbType);
        trace.put("id_column", removedDetail ? cut(idColumn, 128) : "");
        trace.put("dedup_strategy", "");
        trace.put("dedup_fields", "");
        trace.put("keep_strategy", "");
        trace.put("input_rows", inputRows);
        trace.put("output_rows", outputRows);
        trace.put("removed_rows", removedRows);
        trace.put("group_count", null);
        upsertTraceRun(trace);
        cleanupOldRuns(flowId);
    }

    // ==================== 格式转换 / 异常检测追踪写入 ====================

    /** 记录一次格式转换执行（源快照与结果快照由执行器提前创建） */
    public void recordTransformTrace(String runId, String flowId, String flowName,
                                     String sourceTable, String cleanTable,
                                     String sourceSnapshot, String resultSnapshot,
                                     String dsName, String dbType, String idColumn,
                                     String transformType, String sourceField, String targetField,
                                     String writeMode, long inputRows, long outputRows, Long changedRows) {
        Map<String, Object> trace = new LinkedHashMap<>();
        trace.put("run_id", runId);
        trace.put("flow_id", flowId);
        trace.put("flow_name", flowName);
        trace.put("trace_type", "transform");
        trace.put("source_table", cut(sourceTable, 200));
        trace.put("clean_table", cut(cleanTable, 200));
        trace.put("clean_snapshot", resultSnapshot);
        trace.put("source_snapshot", sourceSnapshot);
        trace.put("snapshot_ds", dsName);
        trace.put("snapshot_db_type", dbType);
        trace.put("id_column", cut(idColumn, 128));
        trace.put("dedup_strategy", transformType);
        trace.put("dedup_fields", cut(sourceField + "→" + targetField, 1000));
        trace.put("keep_strategy", writeMode);
        trace.put("input_rows", inputRows);
        trace.put("output_rows", outputRows);
        trace.put("removed_rows", 0L);
        trace.put("affected_rows", changedRows);
        trace.put("group_count", null);
        upsertTraceRun(trace);
        cleanupOldRuns(flowId);
    }

    /** 写入格式转换字段变更明细，返回写入条数 */
    public long writeTransformChanged(String runId, DataSource ds, String sql, String fieldName) {
        deleteTransformChanged(runId);
        JdbcTemplate traceJt = jdbc();
        JdbcTemplate sourceJt = new JdbcTemplate(ds);
        sourceJt.setFetchSize(INSERT_BATCH);
        final long[] count = {0};
        final List<Object[]> buffer = new ArrayList<>(INSERT_BATCH);
        sourceJt.query(sql, (RowCallbackHandler) rs -> {
            String rowId = valueText(rs.getObject(1));
            if (rowId == null || rowId.isEmpty()) {
                return;
            }
            buffer.add(new Object[]{runId, rowId, cut(fieldName, 128),
                    cut(valueText(rs.getObject(2)), 2000), cut(valueText(rs.getObject(3)), 2000)});
            count[0]++;
            if (buffer.size() >= INSERT_BATCH) {
                flushTransformChanged(traceJt, buffer);
            }
        });
        flushTransformChanged(traceJt, buffer);
        return count[0];
    }

    private void flushTransformChanged(JdbcTemplate traceJt, List<Object[]> buffer) {
        if (buffer.isEmpty()) {
            return;
        }
        traceJt.batchUpdate("INSERT INTO BDST_TRANSFORM_TRACE_CHANGED "
                + "(RUN_ID, ROW_ID, FIELD_NAME, BEFORE_VALUE, AFTER_VALUE) VALUES (?,?,?,?,?)", buffer);
        buffer.clear();
    }

    private void deleteTransformChanged(String runId) {
        try {
            jdbc().update("DELETE FROM BDST_TRANSFORM_TRACE_CHANGED WHERE RUN_ID = ?", runId);
        } catch (Exception e) {
            log.warn("清理转换变更明细失败 runId={}：{}", runId, e.getMessage());
        }
    }

    /** 记录一次异常检测执行（源快照与异常结果快照由执行器提前创建） */
    public void recordAnomalyTrace(String runId, String flowId, String flowName,
                                   String sourceTable, String resultTable,
                                   String sourceSnapshot, String resultSnapshot,
                                   String dsName, String dbType,
                                   String detectType, String fieldCode, String fieldName,
                                   long inputRows, long anomalyRows) {
        Map<String, Object> trace = new LinkedHashMap<>();
        trace.put("run_id", runId);
        trace.put("flow_id", flowId);
        trace.put("flow_name", flowName);
        trace.put("trace_type", "anomaly");
        trace.put("source_table", cut(sourceTable, 200));
        trace.put("clean_table", cut(resultTable, 200));
        trace.put("clean_snapshot", resultSnapshot);
        trace.put("source_snapshot", sourceSnapshot);
        trace.put("snapshot_ds", dsName);
        trace.put("snapshot_db_type", dbType);
        trace.put("id_column", "");
        trace.put("dedup_strategy", detectType);
        trace.put("dedup_fields", cut(fieldCode, 1000));
        trace.put("keep_strategy", cut(fieldName, 200));
        trace.put("input_rows", inputRows);
        trace.put("output_rows", anomalyRows);
        trace.put("removed_rows", 0L);
        trace.put("affected_rows", anomalyRows);
        trace.put("group_count", null);
        upsertTraceRun(trace);
        cleanupOldRuns(flowId);
    }

    /** 写入/覆盖执行追踪记录 */
    private void upsertTraceRun(Map<String, Object> trace) {
        String runId = str(trace.get("run_id"));
        try {
            jdbc().update("DELETE FROM BDST_DEDUP_TRACE_RUN WHERE RUN_ID = ?", runId);
            jdbc().update("INSERT INTO BDST_DEDUP_TRACE_RUN (RUN_ID, FLOW_ID, FLOW_NAME, TRACE_TYPE, "
                            + "SOURCE_TABLE, CLEAN_TABLE, CLEAN_SNAPSHOT, SOURCE_SNAPSHOT, SNAPSHOT_DS, "
                            + "SNAPSHOT_DB_TYPE, ID_COLUMN, DEDUP_STRATEGY, DEDUP_FIELDS, KEEP_STRATEGY, "
                            + "INPUT_ROWS, OUTPUT_ROWS, REMOVED_ROWS, AFFECTED_ROWS, GROUP_COUNT, CREATED_TIME) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    runId, str(trace.get("flow_id")), str(trace.get("flow_name")), str(trace.get("trace_type")),
                    str(trace.get("source_table")), str(trace.get("clean_table")), str(trace.get("clean_snapshot")),
                    str(trace.get("source_snapshot")), str(trace.get("snapshot_ds")),
                    str(trace.get("snapshot_db_type")), str(trace.get("id_column")),
                    str(trace.get("dedup_strategy")), str(trace.get("dedup_fields")), str(trace.get("keep_strategy")),
                    trace.get("input_rows"), trace.get("output_rows"), trace.get("removed_rows"),
                    trace.get("affected_rows"), trace.get("group_count"), now());
        } catch (Exception e) {
            log.warn("写入执行追踪记录失败 runId={}：{}", runId, e.getMessage());
        }
    }

    /** 统计本次执行有重复的分组数 */
    private long countGroups(DataSource ds, String dbType, String sourceTable, String idColumn,
                             List<String> partitionColumns, String orderDir) {
        String id = quote(idColumn, dbType);
        String partition = joinQuoted(partitionColumns, dbType);
        String agg = "ASC".equalsIgnoreCase(orderDir) ? "MIN" : "MAX";
        String sql = "SELECT COUNT(DISTINCT x.KID) FROM (SELECT " + agg + "(t." + id + ") OVER (PARTITION BY "
                + partition + ") AS KID, ROW_NUMBER() OVER (PARTITION BY " + partition
                + " ORDER BY t." + id + " " + orderDir + ") AS RN FROM "
                + quote(sourceTable, dbType) + " t) x WHERE x.RN > 1";
        Long value = new JdbcTemplate(ds).queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    /** 扫描源表，把被移除行的标识与所属组保留标识批量写入追踪表 */
    private long writeRemovedRows(String runId, DataSource sourceDs, String dbType, String sourceTable,
                                  String idColumn, List<String> partitionColumns, String orderDir) {
        String id = quote(idColumn, dbType);
        String partition = joinQuoted(partitionColumns, dbType);
        String agg = "ASC".equalsIgnoreCase(orderDir) ? "MIN" : "MAX";
        String sql = "SELECT x.RID AS ROW_ID, x.KID AS KEPT_ID FROM (SELECT t." + id + " AS RID, "
                + agg + "(t." + id + ") OVER (PARTITION BY " + partition + ") AS KID, "
                + "ROW_NUMBER() OVER (PARTITION BY " + partition + " ORDER BY t." + id + " " + orderDir
                + ") AS RN FROM " + quote(sourceTable, dbType) + " t) x WHERE x.RN > 1";

        JdbcTemplate traceJt = jdbc();
        JdbcTemplate sourceJt = new JdbcTemplate(sourceDs);
        sourceJt.setFetchSize(INSERT_BATCH);
        final long[] count = {0};
        final List<Object[]> buffer = new ArrayList<>(INSERT_BATCH);
        sourceJt.query(sql, (RowCallbackHandler) rs -> {
            String rowId = valueText(rs.getObject(1));
            if (rowId == null || rowId.isEmpty()) {
                return;
            }
            buffer.add(new Object[]{runId, rowId, valueText(rs.getObject(2))});
            count[0]++;
            if (buffer.size() >= INSERT_BATCH) {
                flushRemovedRows(traceJt, buffer);
            }
        });
        flushRemovedRows(traceJt, buffer);
        return count[0];
    }

    /** 批量写入被移除行标识 */
    private void writeRemovedPairs(String runId, List<Object[]> pairs) {
        JdbcTemplate traceJt = jdbc();
        List<Object[]> buffer = new ArrayList<>(INSERT_BATCH);
        for (Object[] pair : pairs) {
            buffer.add(new Object[]{runId, str(pair[0]), pair.length > 1 ? str(pair[1]) : null});
            if (buffer.size() >= INSERT_BATCH) {
                flushRemovedRows(traceJt, buffer);
            }
        }
        flushRemovedRows(traceJt, buffer);
    }

    private void flushRemovedRows(JdbcTemplate traceJt, List<Object[]> buffer) {
        if (buffer.isEmpty()) {
            return;
        }
        traceJt.batchUpdate("INSERT INTO BDST_DEDUP_TRACE_REMOVED (RUN_ID, ROW_ID, KEPT_ID) VALUES (?,?,?)",
                buffer);
        buffer.clear();
    }

    private void deleteRemovedRows(String runId) {
        try {
            jdbc().update("DELETE FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ?", runId);
        } catch (Exception e) {
            log.warn("清理被移除行失败 runId={}：{}", runId, e.getMessage());
        }
    }

    /** 每个规则只保留最近 KEEP_RUNS 次执行，更早的快照与明细自动清理 */
    public void cleanupOldRuns(String flowId) {
        if (flowId == null || flowId.trim().isEmpty()) {
            return;
        }
        try {
            List<Map<String, Object>> olds = jdbc().queryForList(
                    "SELECT RUN_ID, CLEAN_SNAPSHOT, SOURCE_SNAPSHOT, SNAPSHOT_DS, SNAPSHOT_DB_TYPE FROM ("
                            + "SELECT RUN_ID, CLEAN_SNAPSHOT, SOURCE_SNAPSHOT, SNAPSHOT_DS, SNAPSHOT_DB_TYPE, "
                            + "ROW_NUMBER() OVER (PARTITION BY FLOW_ID ORDER BY CREATED_TIME DESC) AS RN "
                            + "FROM BDST_DEDUP_TRACE_RUN WHERE FLOW_ID = ?) t WHERE t.RN > ?",
                    flowId, KEEP_RUNS);
            for (Map<String, Object> old : olds) {
                String runId = str(old.get("RUN_ID"));
                String cleanSnapshot = str(old.get("CLEAN_SNAPSHOT"));
                String sourceSnapshot = str(old.get("SOURCE_SNAPSHOT"));
                dropSnapshot(cleanSnapshot, str(old.get("SNAPSHOT_DS")),
                        str(old.get("SNAPSHOT_DB_TYPE")));
                if (!sourceSnapshot.isEmpty() && !sourceSnapshot.equalsIgnoreCase(cleanSnapshot)) {
                    dropSnapshot(sourceSnapshot, str(old.get("SNAPSHOT_DS")),
                            str(old.get("SNAPSHOT_DB_TYPE")));
                }
                jdbc().update("DELETE FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ?", runId);
                jdbc().update("DELETE FROM BDST_TRANSFORM_TRACE_CHANGED WHERE RUN_ID = ?", runId);
                jdbc().update("DELETE FROM BDST_DEDUP_TRACE_RUN WHERE RUN_ID = ?", runId);
                log.info("清理历史清洗追踪记录 runId={}", runId);
            }
        } catch (Exception e) {
            log.warn("清理历史清洗追踪记录失败 flowId={}：{}", flowId, e.getMessage());
        }
    }

    private void dropSnapshot(String snapshot, String dsName, String dbType) {
        if (snapshot == null || snapshot.isEmpty()) {
            return;
        }
        DataSource ds = getDataSourceByName(dsName);
        if (ds == null) {
            return;
        }
        try {
            new JdbcTemplate(ds).execute("DROP TABLE " + quote(snapshot, dbType));
        } catch (Exception e) {
            log.warn("删除清洗快照失败 snapshot={}：{}", snapshot, e.getMessage());
        }
    }

    // ==================== 查询 ====================

    /** 查询执行追踪概览：最近执行列表 + 当前执行详情 + 动态列信息 */
    public Map<String, Object> getOverview(String flowId, String runId) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> runs = listTraceRuns(flowId);
        result.put("runs", runs);

        Map<String, Object> run = null;
        if (runId != null && !runId.trim().isEmpty()) {
            run = getTraceRun(runId.trim());
        } else if (!runs.isEmpty()) {
            run = getTraceRun(str(runs.get(0).get("run_id")));
        }
        result.put("run", run);

        List<String> cleanColumns = new ArrayList<>();
        List<String> removedColumns = new ArrayList<>();
        Map<String, String> cleanComments = new LinkedHashMap<>();
        Map<String, String> removedComments = new LinkedHashMap<>();
        boolean canClean = false;
        boolean canRemoved = false;
        boolean canGroup = false;
        if (run != null) {
            DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
            String dbType = str(run.get("snapshot_db_type"));
            String snapshot = str(run.get("clean_snapshot"));
            String sourceTable = str(run.get("source_table"));
            Map<String, String> metaComments = datasetComments(str(run.get("flow_id")));
            if (ds != null && !snapshot.isEmpty()) {
                TableInfo info = resolveTable(ds, snapshot);
                if (info != null) {
                    cleanColumns = info.columns;
                    cleanComments = resolveComments(ds, info.columns, metaComments, sourceTable, snapshot);
                    canClean = true;
                }
            }
            String idColumn = str(run.get("id_column"));
            TableInfo sourceInfo = ds != null && !sourceTable.isEmpty() ? resolveTable(ds, sourceTable) : null;
            if (sourceInfo != null) {
                removedColumns = sourceInfo.columns;
                removedComments = resolveComments(ds, sourceInfo.columns, metaComments, sourceTable);
                canRemoved = !idColumn.isEmpty() && num(run.get("removed_rows")) > 0;
                canGroup = TYPE_DEDUP.equals(str(run.get("trace_type")))
                        && num(run.get("group_count")) > 0;
            }
        }
        result.put("clean_columns", cleanColumns);
        result.put("removed_columns", removedColumns);
        result.put("clean_column_comments", cleanComments);
        result.put("removed_column_comments", removedComments);
        result.put("can_clean", canClean);
        result.put("can_removed", canRemoved);
        result.put("can_group", canGroup);
        return result;
    }

    /** 明细数据分页查询：type=clean 清洗后数据 / type=removed 被移除数据 */
    public Map<String, Object> dataPage(String runId, String type, int pageNum, int pageSize) {
        Map<String, Object> run = requireRun(runId);
        boolean removed = "removed".equalsIgnoreCase(type);
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null) {
            throw new RuntimeException("未找到清洗结果所在数据源：" + str(run.get("snapshot_ds")));
        }
        String dbType = str(run.get("snapshot_db_type"));
        // 被移除行优先查询执行前的源表快照：清洗结果覆盖源表时，源表已不含被移除行
        String table;
        if (removed) {
            table = str(run.get("source_snapshot"));
            if (table.isEmpty()) {
                table = str(run.get("source_table"));
            }
        } else {
            table = str(run.get("clean_snapshot"));
        }
        if (table.isEmpty()) {
            throw new RuntimeException(removed ? "本次执行没有源表信息" : "本次执行没有清洗结果快照");
        }
        TableInfo info = resolveTable(ds, table);
        if (info == null) {
            throw new RuntimeException("数据表不存在或已被清理：" + table);
        }
        int size = Math.max(1, Math.min(pageSize, 500));
        int page = Math.max(1, pageNum);
        int offset = (page - 1) * size;
        JdbcTemplate jt = new JdbcTemplate(ds);
        List<Map<String, Object>> rows = new ArrayList<>();
        long total;
        if (removed) {
            String idColumn = resolveActualColumn(info.columns, str(run.get("id_column")));
            total = countRemoved(runId);
            if (!idColumn.isEmpty()) {
                List<Map<String, Object>> ids = jdbc().queryForList(
                        "SELECT ROW_ID, KEPT_ID FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ? "
                                + "ORDER BY KEPT_ID, ROW_ID OFFSET " + offset + " ROWS FETCH NEXT " + size + " ROWS ONLY",
                        runId);
                rows = fetchRowsByIds(jt, dbType, table, idColumn, ids, true);
            }
        } else {
            total = num(run.get("output_rows"));
            String orderColumn = resolveActualColumn(info.columns, str(run.get("id_column")));
            String order = "";
            if (!orderColumn.isEmpty() && containsIgnoreCase(info.columns, orderColumn)) {
                order = " ORDER BY " + quote(orderColumn, dbType);
            }
            rows = jt.query("SELECT * FROM " + quote(info.tableName, dbType) + order
                            + " OFFSET " + offset + " ROWS FETCH NEXT " + size + " ROWS ONLY",
                    (org.springframework.jdbc.core.ResultSetExtractor<List<Map<String, Object>>>)
                            rs -> readRows(rs));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", total);
        result.put("columns", info.columns);
        result.put("column_comments", removed
                ? resolveComments(ds, info.columns, datasetComments(str(run.get("flow_id"))), table)
                : resolveComments(ds, info.columns, datasetComments(str(run.get("flow_id"))),
                        str(run.get("source_table")), table));
        return result;
    }

    /** 重复组分页：按保留行聚合被移除行数 */
    public Map<String, Object> groupPage(String runId, int pageNum, int pageSize) {
        Map<String, Object> run = requireRun(runId);
        if (!TYPE_DEDUP.equals(str(run.get("trace_type")))) {
            return emptyPage();
        }
        String idColumn = str(run.get("id_column"));
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null || idColumn.isEmpty()) {
            return emptyPage();
        }
        String sourceTable = str(run.get("source_table"));
        TableInfo info = resolveTable(ds, sourceTable);
        if (info == null) {
            return emptyPage();
        }
        String dbType = str(run.get("snapshot_db_type"));
        idColumn = resolveActualColumn(info.columns, idColumn);
        int size = Math.max(1, Math.min(pageSize, 200));
        int page = Math.max(1, pageNum);
        int offset = (page - 1) * size;
        long total = num(run.get("group_count"));
        List<Map<String, Object>> groups = jdbc().queryForList(
                "SELECT KEPT_ID, COUNT(*) AS CNT FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ? "
                        + "GROUP BY KEPT_ID ORDER BY COUNT(*) DESC, KEPT_ID OFFSET " + offset
                        + " ROWS FETCH NEXT " + size + " ROWS ONLY", runId);
        List<Map<String, Object>> rows = new ArrayList<>();
        if (!groups.isEmpty()) {
            List<Map<String, Object>> ids = new ArrayList<>();
            for (Map<String, Object> group : groups) {
                Map<String, Object> id = new LinkedHashMap<>();
                id.put("ROW_ID", group.get("KEPT_ID"));
                id.put("KEPT_ID", group.get("KEPT_ID"));
                ids.add(id);
            }
            List<Map<String, Object>> keptRows = fetchRowsByIds(new JdbcTemplate(ds), dbType,
                    sourceTable, idColumn, ids, false);
            Map<String, Map<String, Object>> keptById = new LinkedHashMap<>();
            for (Map<String, Object> kept : keptRows) {
                keptById.put(str(kept.get("__row_id")), kept);
            }
            for (Map<String, Object> group : groups) {
                String keptId = str(group.get("KEPT_ID"));
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("kept_id", keptId);
                row.put("removed_count", num(group.get("CNT")));
                Map<String, Object> kept = keptById.get(keptId);
                if (kept != null) {
                    kept.remove("__row_id");
                    row.putAll(kept);
                }
                rows.add(row);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", total);
        result.put("columns", info.columns);
        result.put("column_comments",
                resolveComments(ds, info.columns, datasetComments(str(run.get("flow_id"))), sourceTable));
        return result;
    }

    /** 重复组详情：保留行 + 全部被移除行 */
    public Map<String, Object> groupDetail(String runId, String keptId) {
        Map<String, Object> run = requireRun(runId);
        String idColumn = str(run.get("id_column"));
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null || idColumn.isEmpty()) {
            throw new RuntimeException("本次执行没有可用的行标识，无法查看重复组明细");
        }
        String sourceTable = str(run.get("source_table"));
        TableInfo info = resolveTable(ds, sourceTable);
        if (info == null) {
            throw new RuntimeException("源表不存在或已被清理：" + sourceTable);
        }
        String dbType = str(run.get("snapshot_db_type"));
        idColumn = resolveActualColumn(info.columns, idColumn);
        JdbcTemplate jt = new JdbcTemplate(ds);

        Long removedTotal = jdbc().queryForObject(
                "SELECT COUNT(*) FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ? AND KEPT_ID = ?",
                Long.class, runId, keptId);
        List<Map<String, Object>> removedIds = jdbc().queryForList(
                "SELECT ROW_ID, KEPT_ID FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ? AND KEPT_ID = ? "
                        + "ORDER BY ROW_ID OFFSET 0 ROWS FETCH NEXT " + GROUP_DETAIL_LIMIT + " ROWS ONLY",
                runId, keptId);
        List<Map<String, Object>> removedRows = fetchRowsByIds(jt, dbType, sourceTable, idColumn, removedIds, true);
        removedRows.forEach(row -> row.remove("__row_id"));

        Map<String, Object> keptRow = firstRowById(jt, dbType, sourceTable, idColumn, keptId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("kept_row", keptRow);
        result.put("removed_rows", removedRows);
        result.put("removed_total", removedTotal == null ? 0 : removedTotal);
        result.put("columns", info.columns);
        result.put("column_comments",
                resolveComments(ds, info.columns, datasetComments(str(run.get("flow_id"))), sourceTable));
        return result;
    }

    /** 导出明细 CSV（clean=清洗后数据 / removed=被移除数据） */
    public void exportCsv(String runId, String type, Writer writer) throws Exception {
        Map<String, Object> run = requireRun(runId);
        boolean removed = "removed".equalsIgnoreCase(type);
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null) {
            throw new RuntimeException("未找到清洗结果所在数据源：" + str(run.get("snapshot_ds")));
        }
        String dbType = str(run.get("snapshot_db_type"));
        String table;
        if (removed) {
            table = str(run.get("source_snapshot"));
            if (table.isEmpty()) {
                table = str(run.get("source_table"));
            }
        } else {
            table = str(run.get("clean_snapshot"));
        }
        TableInfo info = table.isEmpty() ? null : resolveTable(ds, table);
        if (info == null) {
            throw new RuntimeException("数据表不存在或已被清理：" + table);
        }
        try {
            writer.write('\ufeff');
            writeCsvLine(writer, info.columns);
            if (removed) {
                exportRemoved(ds, dbType, info, run, runId, writer);
            } else {
                JdbcTemplate jt = new JdbcTemplate(ds);
                jt.setFetchSize(1000);
                String orderColumn = resolveActualColumn(info.columns, str(run.get("id_column")));
                String order = !orderColumn.isEmpty() && containsIgnoreCase(info.columns, orderColumn)
                        ? " ORDER BY " + quote(orderColumn, dbType) : "";
                jt.query("SELECT * FROM " + quote(info.tableName, dbType) + order, rs -> {
                    try {
                        writeCsvResultSet(writer, rs);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            }
            writer.flush();
        } finally {
            writer.close();
        }
    }

    private void exportRemoved(DataSource ds, String dbType, TableInfo info, Map<String, Object> run,
                               String runId, Writer writer) throws Exception {
        String idColumn = resolveActualColumn(info == null ? null : info.columns, str(run.get("id_column")));
        if (idColumn.isEmpty()) {
            return;
        }
        JdbcTemplate jt = new JdbcTemplate(ds);
        int offset = 0;
        while (true) {
            List<Map<String, Object>> ids = jdbc().queryForList(
                    "SELECT ROW_ID, KEPT_ID FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ? "
                            + "ORDER BY KEPT_ID, ROW_ID OFFSET " + offset + " ROWS FETCH NEXT " + EXPORT_BATCH
                            + " ROWS ONLY", runId);
            if (ids.isEmpty()) {
                break;
            }
            List<Map<String, Object>> rows = fetchRowsByIds(jt, dbType, info.tableName, idColumn, ids, false);
            for (Map<String, Object> row : rows) {
                List<String> values = new ArrayList<>();
                for (String column : info.columns) {
                    values.add(valueText(row.get(column)));
                }
                writeCsvLine(writer, values);
            }
            offset += ids.size();
            if (ids.size() < EXPORT_BATCH) {
                break;
            }
        }
    }

    /** 查询执行追踪记录（含流程执行耗时） */
    public Map<String, Object> getTraceRun(String runId) {
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT t.RUN_ID, t.FLOW_ID, t.FLOW_NAME, t.TRACE_TYPE, t.SOURCE_TABLE, t.CLEAN_TABLE, "
                        + "t.CLEAN_SNAPSHOT, t.SOURCE_SNAPSHOT, t.SNAPSHOT_DS, t.SNAPSHOT_DB_TYPE, t.ID_COLUMN, "
                        + "t.DEDUP_STRATEGY, t.DEDUP_FIELDS, t.KEEP_STRATEGY, t.INPUT_ROWS, t.OUTPUT_ROWS, "
                        + "t.REMOVED_ROWS, t.AFFECTED_ROWS, t.GROUP_COUNT, t.CREATED_TIME, r.START_TIME, "
                        + "r.END_TIME, r.DURATION_MS "
                        + "FROM BDST_DEDUP_TRACE_RUN t LEFT JOIN BDST_DEDUP_FLOW_RUN r ON r.RUN_ID = t.RUN_ID "
                        + "WHERE t.RUN_ID = ?", runId);
        return rows.isEmpty() ? null : lowerKeys(rows.get(0));
    }

    /** 查询某规则最近的执行追踪记录 */
    public List<Map<String, Object>> listTraceRuns(String flowId) {
        StringBuilder sql = new StringBuilder(
                "SELECT t.RUN_ID, t.FLOW_ID, t.FLOW_NAME, t.TRACE_TYPE, t.INPUT_ROWS, t.OUTPUT_ROWS, "
                        + "t.REMOVED_ROWS, t.AFFECTED_ROWS, t.GROUP_COUNT, t.CREATED_TIME, r.DURATION_MS "
                        + "FROM BDST_DEDUP_TRACE_RUN t LEFT JOIN BDST_DEDUP_FLOW_RUN r ON r.RUN_ID = t.RUN_ID");
        List<Object> args = new ArrayList<>();
        if (flowId != null && !flowId.trim().isEmpty()) {
            sql.append(" WHERE t.FLOW_ID = ?");
            args.add(flowId.trim());
        }
        sql.append(" ORDER BY t.CREATED_TIME DESC OFFSET 0 ROWS FETCH NEXT ").append(RUN_LIST_LIMIT).append(" ROWS ONLY");
        List<Map<String, Object>> rows = jdbc().queryForList(sql.toString(), args.toArray());
        return rows.stream().map(this::lowerKeys).toList();
    }

    private Map<String, Object> pickRun(List<Map<String, Object>> runs, String runId) {
        if (runId != null && !runId.trim().isEmpty()) {
            return getTraceRun(runId.trim());
        }
        return runs.isEmpty() ? null : getTraceRun(str(runs.get(0).get("run_id")));
    }

    /** 格式转换追踪概览 */
    public Map<String, Object> getTransformOverview(String flowId, String runId) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> runs = listTraceRuns(flowId);
        result.put("runs", runs);
        Map<String, Object> run = pickRun(runs, runId);
        result.put("run", run);

        List<String> sourceColumns = new ArrayList<>();
        List<String> resultColumns = new ArrayList<>();
        Map<String, String> sourceComments = new LinkedHashMap<>();
        Map<String, String> resultComments = new LinkedHashMap<>();
        boolean canSource = false;
        boolean canResult = false;
        boolean canChanged = false;
        if (run != null) {
            DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
            String sourceSnap = str(run.get("source_snapshot"));
            String resultSnap = str(run.get("clean_snapshot"));
            Map<String, String> metaComments = datasetComments(str(run.get("flow_id")));
            if (ds != null && !sourceSnap.isEmpty()) {
                TableInfo info = resolveTable(ds, sourceSnap);
                if (info != null) {
                    sourceColumns = info.columns;
                    sourceComments = resolveComments(ds, info.columns, metaComments,
                            str(run.get("source_table")), sourceSnap);
                    canSource = true;
                }
            }
            if (ds != null && !resultSnap.isEmpty()) {
                TableInfo info = resolveTable(ds, resultSnap);
                if (info != null) {
                    resultColumns = info.columns;
                    resultComments = resolveComments(ds, info.columns, metaComments,
                            str(run.get("source_table")), resultSnap);
                    canResult = true;
                }
            }
            canChanged = num(run.get("affected_rows")) > 0;
        }
        result.put("source_columns", sourceColumns);
        result.put("result_columns", resultColumns);
        result.put("source_column_comments", sourceComments);
        result.put("result_column_comments", resultComments);
        result.put("can_source", canSource);
        result.put("can_result", canResult);
        result.put("can_changed", canChanged);
        return result;
    }

    /** 转换前后数据分页：type=result 转换后 / source 转换前 */
    public Map<String, Object> transformDataPage(String runId, String type, int pageNum, int pageSize) {
        Map<String, Object> run = requireRun(runId);
        boolean source = "source".equalsIgnoreCase(type);
        String table = source ? str(run.get("source_snapshot")) : str(run.get("clean_snapshot"));
        return snapshotDataPage(run, table, source ? "input_rows" : "output_rows", pageNum, pageSize, false);
    }

    /** 格式转换变更明细分页 */
    public Map<String, Object> transformChangedPage(String runId, int pageNum, int pageSize) {
        Map<String, Object> run = requireRun(runId);
        int size = Math.max(1, Math.min(pageSize, 500));
        int page = Math.max(1, pageNum);
        int offset = (page - 1) * size;
        Long total = jdbc().queryForObject(
                "SELECT COUNT(*) FROM BDST_TRANSFORM_TRACE_CHANGED WHERE RUN_ID = ?", Long.class, runId);
        List<Map<String, Object>> rows = jdbc().queryForList(
                        "SELECT ROW_ID, FIELD_NAME, BEFORE_VALUE, AFTER_VALUE FROM BDST_TRANSFORM_TRACE_CHANGED "
                                + "WHERE RUN_ID = ? ORDER BY ROW_ID OFFSET " + offset + " ROWS FETCH NEXT "
                                + size + " ROWS ONLY", runId)
                .stream().map(this::lowerKeys).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", total == null ? 0 : total);
        result.put("field_label", str(run.get("dedup_fields")));
        return result;
    }

    /** 转换单行对比：转换前 / 转换后完整行 */
    public Map<String, Object> transformCompare(String runId, String rowId) {
        Map<String, Object> run = requireRun(runId);
        String idColumn = str(run.get("id_column"));
        if (idColumn.isEmpty()) {
            throw new RuntimeException("本次执行没有行标识，无法对比明细");
        }
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null) {
            throw new RuntimeException("未找到数据源：" + str(run.get("snapshot_ds")));
        }
        String dbType = str(run.get("snapshot_db_type"));
        String sourceSnap = str(run.get("source_snapshot"));
        String resultSnap = str(run.get("clean_snapshot"));
        TableInfo sourceInfo = resolveTable(ds, sourceSnap);
        TableInfo resultInfo = resolveTable(ds, resultSnap);
        if (sourceInfo == null || resultInfo == null) {
            throw new RuntimeException("转换前后快照不存在或已被清理");
        }
        JdbcTemplate jt = new JdbcTemplate(ds);
        Map<String, Object> sourceRow = firstRowById(jt, dbType, sourceInfo.tableName, idColumn, rowId);
        Map<String, Object> resultRow = firstRowById(jt, dbType, resultInfo.tableName, idColumn, rowId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source_row", sourceRow);
        result.put("result_row", resultRow);
        result.put("columns", resultInfo.columns);
        result.put("column_comments", resolveComments(ds, resultInfo.columns,
                datasetComments(str(run.get("flow_id"))), str(run.get("source_table")), resultSnap));
        return result;
    }

    /** 异常检测追踪概览 */
    public Map<String, Object> getAnomalyOverview(String flowId, String runId) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> runs = listTraceRuns(flowId);
        result.put("runs", runs);
        Map<String, Object> run = pickRun(runs, runId);
        result.put("run", run);

        List<String> sourceColumns = new ArrayList<>();
        List<String> resultColumns = new ArrayList<>();
        Map<String, String> sourceComments = new LinkedHashMap<>();
        Map<String, String> resultComments = new LinkedHashMap<>();
        boolean canSource = false;
        boolean canResult = false;
        if (run != null) {
            DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
            String sourceSnap = str(run.get("source_snapshot"));
            String resultSnap = str(run.get("clean_snapshot"));
            Map<String, String> metaComments = datasetComments(str(run.get("flow_id")));
            if (ds != null && !sourceSnap.isEmpty()) {
                TableInfo info = resolveTable(ds, sourceSnap);
                if (info != null) {
                    sourceColumns = info.columns;
                    sourceComments = resolveComments(ds, info.columns, metaComments,
                            str(run.get("source_table")), sourceSnap);
                    canSource = true;
                }
            }
            if (ds != null && !resultSnap.isEmpty()) {
                TableInfo info = resolveTable(ds, resultSnap);
                if (info != null) {
                    resultColumns = info.columns;
                    resultComments = anomalyComments(info.columns, resolveComments(ds, info.columns,
                            metaComments, str(run.get("source_table")), resultSnap));
                    canResult = true;
                }
            }
        }
        result.put("source_columns", sourceColumns);
        result.put("result_columns", resultColumns);
        result.put("source_column_comments", sourceComments);
        result.put("result_column_comments", resultComments);
        result.put("can_source", canSource);
        result.put("can_result", canResult);
        return result;
    }

    /** 异常检测数据分页：type=result 异常结果 / source 原始数据 */
    public Map<String, Object> anomalyDataPage(String runId, String type, int pageNum, int pageSize) {
        Map<String, Object> run = requireRun(runId);
        boolean source = "source".equalsIgnoreCase(type);
        String table = source ? str(run.get("source_snapshot")) : str(run.get("clean_snapshot"));
        return snapshotDataPage(run, table, source ? "input_rows" : "output_rows", pageNum, pageSize, !source);
    }

    /** 快照表分页查询（转换/异常检测复用） */
    private Map<String, Object> snapshotDataPage(Map<String, Object> run, String table, String totalKey,
                                                 int pageNum, int pageSize, boolean anomaly) {
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null) {
            throw new RuntimeException("未找到数据源：" + str(run.get("snapshot_ds")));
        }
        String dbType = str(run.get("snapshot_db_type"));
        if (table == null || table.isEmpty()) {
            throw new RuntimeException("本次执行没有可查看的数据快照");
        }
        TableInfo info = resolveTable(ds, table);
        if (info == null) {
            throw new RuntimeException("数据表不存在或已被清理：" + table);
        }
        int size = Math.max(1, Math.min(pageSize, 500));
        int page = Math.max(1, pageNum);
        int offset = (page - 1) * size;
        String order = "";
        String idColumn = resolveActualColumn(info.columns, str(run.get("id_column")));
        if (!idColumn.isEmpty() && containsIgnoreCase(info.columns, idColumn)) {
            order = " ORDER BY " + quote(idColumn, dbType);
        }
        JdbcTemplate jt = new JdbcTemplate(ds);
        List<Map<String, Object>> rows = jt.query("SELECT * FROM " + quote(info.tableName, dbType) + order
                        + " OFFSET " + offset + " ROWS FETCH NEXT " + size + " ROWS ONLY",
                (org.springframework.jdbc.core.ResultSetExtractor<List<Map<String, Object>>>) rs -> readRows(rs));
        Map<String, String> comments = resolveComments(ds, info.columns,
                datasetComments(str(run.get("flow_id"))), str(run.get("source_table")), table);
        if (anomaly) {
            comments = anomalyComments(info.columns, comments);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", num(run.get(totalKey)));
        result.put("columns", info.columns);
        result.put("column_comments", comments);
        return result;
    }

    /** 异常结果表附加列的注释 */
    private Map<String, String> anomalyComments(List<String> columns, Map<String, String> comments) {
        Map<String, String> result = new LinkedHashMap<>(comments);
        for (String column : columns) {
            String lower = column.toLowerCase();
            String label = switch (lower) {
                case "__anomaly_reason" -> "异常原因";
                case "__anomaly_field" -> "异常字段";
                case "__anomaly_type" -> "异常类型";
                case "__anomaly_value" -> "异常值";
                default -> "";
            };
            if (!label.isEmpty()) {
                result.putIfAbsent(column, label);
            }
        }
        return result;
    }

    /** 导出转换/异常检测快照数据 CSV（type=result 结果 / source 原始） */
    public void exportSnapshotCsv(String runId, String type, Writer writer) throws Exception {
        Map<String, Object> run = requireRun(runId);
        boolean source = "source".equalsIgnoreCase(type);
        String table = source ? str(run.get("source_snapshot")) : str(run.get("clean_snapshot"));
        exportTableCsv(run, table, writer);
    }

    /** 导出格式转换变更明细 CSV */
    public void exportTransformChangedCsv(String runId, Writer writer) throws Exception {
        requireRun(runId);
        try {
            writer.write('\ufeff');
            writeCsvLine(writer, List.of("row_id", "field_name", "before_value", "after_value"));
            JdbcTemplate jt = new JdbcTemplate(bizDataSource());
            jt.setFetchSize(1000);
            jt.query("SELECT ROW_ID, FIELD_NAME, BEFORE_VALUE, AFTER_VALUE FROM BDST_TRANSFORM_TRACE_CHANGED "
                    + "WHERE RUN_ID = ? ORDER BY ROW_ID", new Object[]{runId}, rs -> {
                try {
                    writeCsvResultSet(writer, rs);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            writer.flush();
        } finally {
            writer.close();
        }
    }

    /** 流式导出指定快照表 */
    private void exportTableCsv(Map<String, Object> run, String table, Writer writer) throws Exception {
        DataSource ds = getDataSourceByName(str(run.get("snapshot_ds")));
        if (ds == null) {
            throw new RuntimeException("未找到数据源：" + str(run.get("snapshot_ds")));
        }
        String dbType = str(run.get("snapshot_db_type"));
        TableInfo info = table == null || table.isEmpty() ? null : resolveTable(ds, table);
        if (info == null) {
            throw new RuntimeException("数据表不存在或已被清理：" + table);
        }
        try {
            writer.write('\ufeff');
            writeCsvLine(writer, info.columns);
            JdbcTemplate jt = new JdbcTemplate(ds);
            jt.setFetchSize(1000);
            String order = "";
            String idColumn = resolveActualColumn(info.columns, str(run.get("id_column")));
            if (!idColumn.isEmpty() && containsIgnoreCase(info.columns, idColumn)) {
                order = " ORDER BY " + quote(idColumn, dbType);
            }
            jt.query("SELECT * FROM " + quote(info.tableName, dbType) + order, rs -> {
                try {
                    writeCsvResultSet(writer, rs);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            writer.flush();
        } finally {
            writer.close();
        }
    }

    private Map<String, Object> requireRun(String runId) {
        if (runId == null || runId.trim().isEmpty()) {
            throw new RuntimeException("run_id 不能为空");
        }
        Map<String, Object> run = getTraceRun(runId.trim());
        if (run == null) {
            throw new RuntimeException("该次执行没有追踪数据：" + runId);
        }
        return run;
    }

    private long countRemoved(String runId) {
        Long value = jdbc().queryForObject(
                "SELECT COUNT(*) FROM BDST_DEDUP_TRACE_REMOVED WHERE RUN_ID = ?", Long.class, runId);
        return value == null ? 0 : value;
    }

    private Map<String, Object> emptyPage() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", new ArrayList<>());
        result.put("total", 0);
        result.put("columns", new ArrayList<>());
        result.put("column_comments", new LinkedHashMap<>());
        return result;
    }

    // ==================== 行数据读取 ====================

    private List<Map<String, Object>> readRows(ResultSet rs) throws java.sql.SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        ResultSetMetaData md = rs.getMetaData();
        int count = md.getColumnCount();
        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= count; i++) {
                row.put(md.getColumnLabel(i).toLowerCase(), normalize(rs.getObject(i)));
            }
            rows.add(row);
        }
        return rows;
    }

    /** 按行标识批量回查源表数据（保持 ids 顺序） */
    private List<Map<String, Object>> fetchRowsByIds(JdbcTemplate jt, String dbType, String table,
                                                     String idColumn, List<Map<String, Object>> ids,
                                                     boolean withKeptId) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        List<String> rowIds = new ArrayList<>();
        Map<String, String> keptById = new LinkedHashMap<>();
        for (Map<String, Object> id : ids) {
            String rowId = str(id.get("ROW_ID"));
            if (rowId.isEmpty()) {
                continue;
            }
            rowIds.add(rowId);
            keptById.put(rowId, str(id.get("KEPT_ID")));
        }
        if (rowIds.isEmpty()) {
            return result;
        }
        List<Object> args = new ArrayList<>(rowIds);
        List<Map<String, Object>> dbRows = jt.query(
                "SELECT * FROM " + quote(table, dbType) + " WHERE " + quote(idColumn, dbType)
                        + " IN (" + placeholders(rowIds.size()) + ")", args.toArray(),
                (org.springframework.jdbc.core.ResultSetExtractor<List<Map<String, Object>>>)
                        rs -> readRows(rs));
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        String idKey = idColumn.toLowerCase();
        for (Map<String, Object> row : dbRows) {
            Object value = row.get(idKey);
            if (value == null) {
                // 物理列名与元数据大小写不一致时兜底
                for (String key : row.keySet()) {
                    if (key.equalsIgnoreCase(idColumn)) {
                        value = row.get(key);
                        break;
                    }
                }
            }
            if (value != null) {
                byId.put(valueText(value), row);
            }
        }
        for (String rowId : rowIds) {
            Map<String, Object> row = byId.get(rowId);
            if (row == null) {
                continue;
            }
            row.put("__row_id", rowId);
            if (withKeptId) {
                row.put("_kept_id", keptById.get(rowId));
            }
            result.add(row);
        }
        return result;
    }

    private Map<String, Object> firstRowById(JdbcTemplate jt, String dbType, String table,
                                             String idColumn, String id) {
        List<Map<String, Object>> rows = jt.query(
                "SELECT * FROM " + quote(table, dbType) + " WHERE " + quote(idColumn, dbType) + " = ? "
                        + "OFFSET 0 ROWS FETCH NEXT 1 ROWS ONLY", new Object[]{id},
                (org.springframework.jdbc.core.ResultSetExtractor<List<Map<String, Object>>>)
                        rs -> readRows(rs));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void writeCsvResultSet(Writer writer, ResultSet rs) throws Exception {
        ResultSetMetaData md = rs.getMetaData();
        int count = md.getColumnCount();
        List<String> values = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            values.add(valueText(normalize(rs.getObject(i))));
        }
        writeCsvLine(writer, values);
    }

    private void writeCsvLine(Writer writer, List<String> values) throws Exception {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(csvValue(values.get(i)));
        }
        line.append("\r\n");
        writer.write(line.toString());
    }

    private String csvValue(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    // ==================== 表结构 / 数据源 ====================

    /** 目标表物理结构 */
    private static class TableInfo {
        private String tableName;
        private final List<String> columns = new ArrayList<>();
        /** 列名 -> 字段注释（数据库注释，可能为空） */
        private final Map<String, String> commentByColumn = new LinkedHashMap<>();
    }

    /** 读取实际表名与列名（修正元数据表名/列名大小写与实际存储不一致的问题） */
    private TableInfo resolveTable(DataSource ds, String tableCode) {
        if (ds == null || tableCode == null || tableCode.isEmpty()) {
            return null;
        }
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String currentSchema = null;
            try {
                currentSchema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            String actualTable = null;
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName == null || !tableName.equalsIgnoreCase(tableCode)) {
                        continue;
                    }
                    String schema = rs.getString("TABLE_SCHEM");
                    if (currentSchema != null && schema != null && !schema.equalsIgnoreCase(currentSchema)) {
                        continue;
                    }
                    actualTable = tableName;
                    break;
                }
            }
            if (actualTable == null) {
                return null;
            }
            TableInfo info = new TableInfo();
            info.tableName = actualTable;
            try (ResultSet rs = md.getColumns(null, null, actualTable, "%")) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME");
                    if (column != null) {
                        info.columns.add(column);
                        String comment = cleanComment(rs.getString("REMARKS"));
                        if (!comment.isEmpty()) {
                            info.commentByColumn.put(column, comment);
                        }
                    }
                }
            }
            return info;
        } catch (Exception e) {
            log.warn("读取表结构失败 table={}：{}", tableCode, e.getMessage());
            return null;
        }
    }

    /**
     * 查询字段注释：清洗结果表/快照表由 CTAS 创建，注释不会继承，优先从源表读取。
     *
     * @param columns  需要展示的列
     * @param fallback 兜底注释（资料集元数据字段中文名，大模型清洗表无数据库注释时使用）
     * @param tables   注释来源表，按优先级排列（源表在前）
     * @return 列名 -> 注释（仅包含有注释的列）
     */
    private Map<String, String> resolveComments(DataSource ds, List<String> columns,
                                                Map<String, String> fallback, String... tables) {
        Map<String, String> found = new LinkedHashMap<>();
        for (String table : tables) {
            if (table == null || table.isEmpty()) {
                continue;
            }
            TableInfo info = resolveTable(ds, table);
            if (info == null) {
                continue;
            }
            for (Map.Entry<String, String> entry : info.commentByColumn.entrySet()) {
                found.putIfAbsent(entry.getKey().toLowerCase(), entry.getValue());
            }
        }
        if (fallback != null) {
            for (Map.Entry<String, String> entry : fallback.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                    found.putIfAbsent(entry.getKey().toLowerCase(), entry.getValue());
                }
            }
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String column : columns) {
            String comment = found.get(column.toLowerCase());
            if (comment == null || comment.isEmpty()) {
                // 资料集未关联该字段时，再到全局元数据中按字段名匹配中文名
                comment = globalMetadataComments().get(column.toLowerCase());
            }
            if (comment != null && !comment.isEmpty()) {
                result.put(column, comment);
            }
        }
        return result;
    }

    /** 全局元数据字段中文名（列名小写 -> 中文名），带 5 分钟缓存 */
    private Map<String, String> globalMetadataComments() {
        long now = System.currentTimeMillis();
        Map<String, String> cache = globalMetaCache;
        if (cache != null && now - globalMetaCacheTime < 5 * 60 * 1000L) {
            return cache;
        }
        synchronized (this) {
            if (globalMetaCache != null && System.currentTimeMillis() - globalMetaCacheTime < 5 * 60 * 1000L) {
                return globalMetaCache;
            }
            Map<String, String> result = new LinkedHashMap<>();
            try {
                List<Map<String, Object>> rows = jdbc().queryForList(
                        "SELECT name_item, metadata_name FROM bdst_metadata WHERE name_item IS NOT NULL");
                for (Map<String, Object> row : rows) {
                    Map<String, Object> lower = lowerKeys(row);
                    String column = str(lower.get("name_item"));
                    String comment = str(lower.get("metadata_name"));
                    if (!column.isEmpty() && !comment.isEmpty()) {
                        result.putIfAbsent(column.toLowerCase(), comment);
                    }
                }
            } catch (Exception e) {
                log.warn("读取全局元数据字段中文名失败：{}", e.getMessage());
            }
            globalMetaCache = result;
            globalMetaCacheTime = System.currentTimeMillis();
            return result;
        }
    }

    /**
     * 读取流程关联资料集的字段中文名（列名 -> 中文名）。
     *
     * <p>大模型清洗结果表按 JSON 字段动态建表，没有数据库注释；
     * 这里从资料集元数据取字段中文名作为注释兜底。资料集 ID 优先取流程的 DATASET_ID，
     * 大模型流程为空时从流程 JSON 的取数服务 URL 中解析 rescatalog_id。
     */
    private Map<String, String> datasetComments(String flowId) {
        Map<String, String> result = new LinkedHashMap<>();
        if (flowId == null || flowId.trim().isEmpty()) {
            return result;
        }
        try {
            List<Map<String, Object>> rows = jdbc().queryForList(
                    "SELECT DATASET_ID, FLOW_JSON FROM BDST_DEDUP_FLOW WHERE FLOW_ID = ?", flowId.trim());
            if (rows.isEmpty()) {
                return result;
            }
            Map<String, Object> row = rows.get(0);
            String rescatalogId = str(row.get("DATASET_ID"));
            if (rescatalogId.isEmpty()) {
                rescatalogId = str(row.get("dataset_id"));
            }
            if (rescatalogId.isEmpty()) {
                Object json = row.get("FLOW_JSON");
                if (json == null) {
                    json = row.get("flow_json");
                }
                String text = json instanceof Clob clob ? clobText(clob) : str(json);
                Matcher matcher = Pattern.compile("rescatalog_id=(\\d+)").matcher(text);
                if (matcher.find()) {
                    rescatalogId = matcher.group(1);
                }
            }
            if (rescatalogId.isEmpty()) {
                return result;
            }
            List<Map<String, Object>> fields = jdbc().queryForList(
                    "SELECT me.name_item, me.metadata_code, me.metadata_name, mt.data_item_memo "
                            + "FROM bdst_catalog_metadata_rel_record mt, bdst_metadata me "
                            + "WHERE mt.metadata_id = me.metadata_id AND mt.rescatalog_id = ? "
                            + "AND me.metadata_state = '20' ORDER BY mt.metadata_seq", rescatalogId);
            for (Map<String, Object> field : fields) {
                Map<String, Object> lower = lowerKeys(field);
                String column = str(lower.get("name_item"));
                if (column.isEmpty()) {
                    column = str(lower.get("metadata_code"));
                }
                if (column.isEmpty()) {
                    continue;
                }
                String comment = str(lower.get("metadata_name"));
                if (comment.isEmpty()) {
                    comment = str(lower.get("data_item_memo"));
                }
                if (!comment.isEmpty()) {
                    result.putIfAbsent(column.toLowerCase(), comment);
                }
            }
        } catch (Exception e) {
            log.warn("读取资料集字段中文名失败 flowId={}：{}", flowId, e.getMessage());
        }
        return result;
    }

    private String clobText(Clob clob) {
        try {
            return clob.getSubString(1, (int) clob.length());
        } catch (Exception e) {
            return "";
        }
    }

    /** 达梦返回的注释带外层单引号（如 '飞行任务编号'），这里还原为纯文本 */
    private String cleanComment(String comment) {
        if (comment == null) {
            return "";
        }
        String text = comment.trim();
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'")) {
            text = text.substring(1, text.length() - 1).replace("''", "'");
        }
        return text.trim();
    }

    private DataSource getDataSourceByName(String name) {
        Map<String, DataSource> all = dataSources.getDataSources();
        String key = name == null || name.trim().isEmpty() ? DEFAULT_TRACE_DS : name.trim();
        DataSource ds = findDataSource(all, key);
        if (ds == null && !DEFAULT_TRACE_DS.equalsIgnoreCase(key)) {
            ds = findDataSource(all, DEFAULT_TRACE_DS);
        }
        if (ds == null) {
            throw new RuntimeException("未找到数据源[" + key + "]，请检查数据库配置");
        }
        return ds;
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null || name == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }

    // ==================== 工具方法 ====================

    private String joinQuoted(List<String> columns, String dbType) {
        List<String> quoted = new ArrayList<>();
        for (String column : columns) {
            quoted.add(quote(column, dbType));
        }
        return String.join(", ", quoted);
    }

    private String quote(String name, String dbType) {
        if (dbType != null && dbType.contains("mysql")) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    private String placeholders(int count) {
        return String.join(",", java.util.Collections.nCopies(count, "?"));
    }

    private boolean containsIgnoreCase(List<String> values, String target) {
        for (String value : values) {
            if (value != null && value.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private Object normalize(Object value) {
        if (value instanceof Clob clob) {
            try {
                long length = clob.length();
                return clob.getSubString(1, (int) Math.min(length, 4000));
            } catch (Exception e) {
                return "";
            }
        }
        if (value instanceof java.sql.Blob) {
            return "[BLOB]";
        }
        return value;
    }

    /**
     * 按物理列名忽略大小写解析实际列名。
     *
     * <p>达梦未加引号建表时物理列为大写，而追踪记录中的 id 列可能是小写（如 id / ID），
     * 直接使用双引号列名会报 Invalid column name。
     */
    private String resolveActualColumn(List<String> columns, String target) {
        if (target == null || target.isEmpty() || columns == null) {
            return target == null ? "" : target;
        }
        for (String column : columns) {
            if (column != null && column.equalsIgnoreCase(target)) {
                return column;
            }
        }
        return target;
    }

    private String valueText(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        return text.length() > 4000 ? text.substring(0, 4000) : text;
    }

    private Map<String, Object> lowerKeys(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            result.put(entry.getKey() == null ? "" : entry.getKey().toLowerCase(), entry.getValue());
        }
        return result;
    }

    private String cut(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private long num(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0L : Long.parseLong(value.toString());
        } catch (Exception e) {
            return 0L;
        }
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }
}
