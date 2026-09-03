package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.hkbdst.cleaning.CleaningEngine;
import com.sunsheen.hearken.hkbdst.cleaning.config.RecordSchema;
import com.sunsheen.hearken.hkbdst.cleaning.exec.CleanProgressListener;
import com.sunsheen.hearken.hkbdst.cleaning.exec.RulePipeline;
import com.sunsheen.hearken.hkbdst.cleaning.model.Record;
import com.sunsheen.hearken.hkbdst.cleaning.support.RecordConverter;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 数据清洗 ETL 执行器。
 *
 * 把「源资料集（ODS）物理表」的数据按清洗任务配置的规则链处理后，
 * 写入「目标资料集（DW）物理表」，并输出通过 / 过滤 / 脏数据三类计数。
 *
 * 执行链路：
 * <ol>
 *   <li>读清洗任务与双端资料集配置、双端数据库类型，校验均为关系型；</li>
 *   <li>读双端元数据：源列序按 {@code metadata_code} 排序（该 DM 无 ORDER BY，须在 Java 侧排序保证确定性），
 *       目标列取交集；</li>
 *   <li>{@code CleaningEngine.fromJson(ruleJson, schema)} 构造引擎（列名在此刻解析成下标，越界立即失败）；</li>
 *   <li>分页读源表 → 逐行过规则链 → 累批写入目标表（补主键 UUID）；</li>
 *   <li>写执行日志、回写任务的上次执行时间。</li>
 * </ol>
 *
 * 关键约定：源/目标连接都取资料集的 {@code target_connect_id}
 * —— {@code source_connect_id} 是采集时的来源业务库，不是本次 ETL 的源。
 *
 * 数据库类型判定：资料集本身不存数据库种类，需经 {@code target_connect_id}
 * 关联 {@code db_config_connect.database_type} 取得。判定时必须用原始字符串精确匹配，
 * 不能用 {@code DatabaseType.fromType}——详见 {@link #isRelationalType(String)}。
 *
 * 连接生命周期：连接来自 {@code DatabaseConnectionManager} 的缓存，
 * 多个任务共享，因此本执行器不关闭连接，只关闭自己创建的 Statement/ResultSet。
 *
 * 本类为内部 Service，不直接暴露 WebRemote；对外接口由
 * {@code CleanTaskExecuteComponent} 与 {@code CleanTaskPreviewComponent} 包装。
 */
@Service("CleanTaskExecutorComponent")
@Slf4j
public class CleanTaskExecutorComponent {

    /** 单次执行最多保留的脏数据样本条数，防止大表场景下内存被撑爆 */
    private static final int MAX_DIRTY_SAMPLES = 100;

    /** 默认写入批次大小 */
    private static final int DEFAULT_BATCH_SIZE = 1000;

    /** 试跑预览默认 / 最大行数 */
    private static final int DEFAULT_PREVIEW_LIMIT = 20;
    private static final int MAX_PREVIEW_LIMIT = 200;

    /**
     * 本期支持的关系型数据库类型（{@code db_config_connect.database_type} 的取值，小写）。
     *
     * 用 LinkedHashSet 保证错误信息里列出的顺序稳定。
     */
    private static final Set<String> RELATIONAL_DB_TYPES = Collections.unmodifiableSet(
            new LinkedHashSet<String>(Arrays.asList(
                    "mysql", "oracle", "postgresql", "sqlserver", "db2", "sqlite")));

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort getConnectionById;

    // ---------------- 对外入口 ----------------

    /**
     * 全量执行清洗任务（同步、无进度上报、不可停止）。
     *
     * 保留此签名是为了让 {@link #preview}、脚本化调用等既有用法不受影响；
     * 异步可监控的执行请走 {@link #execute(String, CleanProgressListener)}。
     */
    public CleanStats execute(String cleanTaskId) {
        return execute(cleanTaskId, CleanProgressListener.NO_OP);
    }

    /**
     * 全量执行清洗任务，支持进度上报与优雅停止。
     *
     * 本方法本身仍是同步的，异步由 {@code CleanTaskRunner} 负责（提交到线程池）。
     * 这样拆分是为了让"执行"与"调度/进度/停止"各自职责单一、可分别测试。
     *
     * 停止为协作式：仅在每页循环边界检查 {@code listener.isStopRequested()}。
     * 若线程正阻塞在 JDBC 调用上（如网络故障）不会立即响应，需等该次调用返回或超时。
     *
     * @param cleanTaskId 清洗任务 ID
     * @param listener    进度回调；为 null 时按 no-op 处理
     * @return 执行统计；调用方据 {@code success} / {@code stopped} / {@code errorMsg} 判定结果，
     *         并可用 {@link CleanStats#logId} 把实例与执行日志关联
     */
    public CleanStats execute(String cleanTaskId, CleanProgressListener listener) {
        long start = System.currentTimeMillis();
        CleanStats stats = new CleanStats();
        String logId = UUID.randomUUID().toString().replace("-", "");
        stats.logId = logId;
        final CleanProgressListener sink = null == listener ? CleanProgressListener.NO_OP : listener;

        Connection sourceConn = null;
        Connection targetConn = null;
        try {
            Map<String, Object> task = loadTask(cleanTaskId);
            validateEnabled(task);

            TaskContext ctx = buildContext(task);
            stats.sourceTable = ctx.sourceTable;
            stats.targetTable = ctx.targetTable;

            log.info("清洗任务开始 taskId={} 源表={} 目标表={} 写入方式={} 源列={} 写入列={} 规则数={}",
                    cleanTaskId, ctx.sourceTable, ctx.targetTable, ctx.writeMode,
                    ctx.sourceColumns.size(), ctx.writeColumns.size(), ctx.engine.getExecutions().size());

            Map<String, Object> sourceMeta = openConnectionMeta(ctx.sourceConnectId);
            sourceConn = (Connection) sourceMeta.get("connection");
            ctx.sourceUsername = str(sourceMeta.get("db_username"));

            Map<String, Object> targetMeta = openConnectionMeta(ctx.targetConnectId);
            targetConn = (Connection) targetMeta.get("connection");
            ctx.targetUsername = str(targetMeta.get("db_username"));
            // 写库前先确认目标表存在，否则要等到 INSERT 才炸，且 0 行时根本走不到那一步
            validateTargetTableExists(targetConn, ctx, ctx.targetUsername);

            // 估算总行数：读 information_schema 元数据，不扫表，作为进度百分比的分母
            ctx.estimateTotal = estimateTotalRows(sourceConn, ctx.sourceDbType, ctx.sourceUsername, ctx.sourceTable);
            sink.onStart(ctx.sourceTable, ctx.targetTable, ctx.estimateTotal);

            runEtl(ctx, sourceConn, targetConn, stats, sink);

            // 被停止时 success 置 false，但 stopped=true 让上层能区分「失败」与「主动停止」
            stats.success = !stats.stopped;
            log.info("清洗任务结束 taskId={} 总行数={} 通过={} 过滤={} 脏数据={} 停止={} 耗时ms={}",
                    cleanTaskId, stats.totalCount, stats.passedCount, stats.filteredCount,
                    stats.failedCount, stats.stopped, stats.durationMs);
        } catch (Exception e) {
            stats.success = false;
            stats.errorMsg = e.getMessage();
            log.error("清洗任务失败 taskId={} 原因={}", cleanTaskId, e.getMessage());
        } finally {
            // 源/目标连接来自 DatabaseConnectionManager 的共享缓存，由它统一回收，此处不关闭
            stats.durationMs = System.currentTimeMillis() - start;
            writeLog(logId, cleanTaskId, stats, start);
            if (stats.success) {
                updateLastExecuteTime(cleanTaskId, new Date());
            }
        }
        return stats;
    }

    /**
     * 试跑预览：抽样若干行执行规则链，返回清洗前后对比，不写目标库。
     *
     * @param cleanTaskId       清洗任务 ID
     * @param overrideRuleJson  临时规则 JSON（可空）；非空时覆盖库中的配置，不落库
     * @param limit             抽样行数
     */
    public PreviewResult preview(String cleanTaskId, String overrideRuleJson, Integer limit) {
        int rows = null == limit || limit <= 0 ? DEFAULT_PREVIEW_LIMIT : Math.min(limit, MAX_PREVIEW_LIMIT);
        long start = System.currentTimeMillis();

        Map<String, Object> task = loadTask(cleanTaskId);
        TaskContext ctx = buildContext(task, overrideRuleJson);

        Connection sourceConn = null;
        PreviewResult result = new PreviewResult();
        result.columns = ctx.sourceColumns;

        // 统计对象提前挂上并填好两端表名，保证异常时响应里也能看到已明确的字段
        CleanStats stats = new CleanStats();
        stats.sourceTable = ctx.sourceTable;
        stats.targetTable = ctx.targetTable;
        result.stats = stats;

        try {
            sourceConn = openConnection(ctx.sourceConnectId);
            List<Map<String, Object>> sampleRows = readPage(sourceConn, ctx, 0, rows);

            for (Map<String, Object> raw : sampleRows) {
                stats.totalCount++;
                Map<String, Object> before = new LinkedHashMap<String, Object>();
                for (String col : ctx.sourceColumns) {
                    before.put(col, raw.get(col));
                }
                result.before.add(before);

                RulePipeline.Outcome outcome = ctx.engine.processOne(RecordConverter.toRecord(raw, ctx.schema));
                if (RulePipeline.Outcome.Status.PASSED == outcome.getStatus()) {
                    stats.passedCount++;
                    Map<String, Object> after = RecordConverter.toMap(outcome.getRecord(), ctx.schema);
                    result.after.add(keepOrder(after, ctx.sourceColumns));
                } else {
                    if (RulePipeline.Outcome.Status.FILTERED == outcome.getStatus()) {
                        stats.filteredCount++;
                    } else {
                        stats.failedCount++;
                    }
                    Map<String, Object> rejected = new LinkedHashMap<String, Object>(before);
                    rejected.put("_status", outcome.getStatus().name());
                    rejected.put("_rule", outcome.getRuleName());
                    rejected.put("_reason", outcome.getMessage());
                    result.rejected.add(rejected);
                }
            }
            if (stats.totalCount == 0) {
                result.hint = "已连通源库但读到 0 行，请确认源物理表[" + ctx.sourceTable + "]中是否有数据";
            }
            stats.success = true;
        } catch (Exception e) {
            stats.success = false;
            stats.errorMsg = e.getMessage();
            log.error("清洗试跑失败 taskId={} 原因={}", cleanTaskId, e.getMessage());
            throw new RuntimeException("清洗试跑失败: " + e.getMessage(), e);
        } finally {
            stats.durationMs = System.currentTimeMillis() - start;
            // 源连接为共享缓存连接，不关闭
            if (null != ctx.engine) {
                ctx.engine.reset();
            }
        }
        return result;
    }

    // ---------------- 供构件层复用的能力 ----------------

    /**
     * 规则编译试跑（保存即校验）：按源资料集字段建 schema 并构造引擎，
     * 规则类型不支持、列名不存在、参数非法都会在此抛出。
     *
     * @param sourceRescatalogId 源资料集 ID
     * @param ruleJson           规则 JSON
     */
    public RuleValidation validateRules(String sourceRescatalogId, String ruleJson) {
        List<String> codes = loadMetadataCodes(sourceRescatalogId);
        if (codes.isEmpty()) {
            throw new RuntimeException("源资料集[" + sourceRescatalogId + "]未配置元数据字段");
        }
        CleaningEngine engine = CleaningEngine.fromJson(ruleJson, new RecordSchema(codes));
        RuleValidation validation = new RuleValidation();
        validation.ruleCount = engine.getExecutions().size();
        validation.disabledRuleCount = engine.getRulePackageTotal() - validation.ruleCount;
        return validation;
    }

    /**
     * 读取资料集的元数据字段清单（供详情接口渲染规则配置下拉框）。
     * 按 metadata_code 排序，保证顺序与执行时一致。
     */
    public List<Map<String, Object>> loadMetadata(String rescatalogId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "MetaDataType.selectMetaDataByRescatalogId");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        if (null == list) {
            return result;
        }
        for (Map<String, Object> meta : list) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("code", str(meta.get("metadata_code")));
            item.put("name", str(meta.get("metadata_name")));
            item.put("data_type", str(meta.get("data_type")));
            item.put("data_length", meta.get("data_length"));
            result.add(item);
        }
        result.sort((a, b) -> String.valueOf(a.get("code")).compareTo(String.valueOf(b.get("code"))));
        return result;
    }

    /**
     * 判断数据库类型是否为关系型。
     *
     * 必须用原始字符串精确匹配，不能用 {@code DatabaseType.fromType}。
     * {@code fromType} 是关键字包含匹配且兜底返回 MYSQL，因此
     * {@code "neo4j"} / {@code "elasticsearch"} 都会被误判成 MYSQL，
     * 若用它做准入判断会导致 ES / Neo4j 意外通过关系型校验。
     *
     * 口径与平台 {@code StructuredDataPushComponent#isRelationalDb} 保持一致，
     * 供 {@code CleanTaskSaveComponent} 复用，保证保存校验与执行校验口径统一。
     *
     * @param databaseType {@code db_config_connect.database_type}（大小写不敏感，内部转小写后比较）
     */
    public static boolean isRelationalType(String databaseType) {
        return RELATIONAL_DB_TYPES.contains(
                null == databaseType ? "" : databaseType.trim().toLowerCase());
    }

    // ---------------- 主链路 ----------------

    /**
     * 分页读源表 → 过规则链 → 累批写目标表。
     *
     * 优雅停止的插入点：在「flush 之后、读取下一页之前」询问
     * {@code listener.isStopRequested()}。命中时跳出循环，由循环外的收尾 flush
     * 把已累积的批次写完 —— 因此已处理、已通过的行不会丢，只是不再继续读下一页。
     * {@code flushBatch} 是整批单事务，批次原子，不会写半批。
     */
    private void runEtl(TaskContext ctx, Connection sourceConn, Connection targetConn, CleanStats stats,
                        CleanProgressListener listener) throws SQLException {
        String insertSql = buildInsertSql(ctx);
        List<Map<String, Object>> batch = new ArrayList<Map<String, Object>>(ctx.batchSize);

        // overwrite：先清空目标表（独立事务提交），随后按 append 流程全量重灌
        if ("overwrite".equals(ctx.writeMode)) {
            clearTargetTable(targetConn, ctx);
        }

        int offset = 0;
        while (true) {
            if (listener.isStopRequested()) {
                stats.stopped = true;
                log.info("清洗任务收到停止请求 源表={} 已处理={} 行，写完当前批次后退出",
                        ctx.sourceTable, stats.totalCount);
                break;
            }

            List<Map<String, Object>> page = readPage(sourceConn, ctx, offset, ctx.batchSize);
            if (page.isEmpty()) {
                break;
            }
            offset += page.size();

            for (Map<String, Object> raw : page) {
                stats.totalCount++;
                RulePipeline.Outcome outcome = ctx.engine.processOne(RecordConverter.toRecord(raw, ctx.schema));
                if (RulePipeline.Outcome.Status.PASSED == outcome.getStatus()) {
                    Map<String, Object> cleaned = RecordConverter.toMap(outcome.getRecord(), ctx.schema, ctx.writeColumns);
                    cleaned.put(ctx.targetPkColumn, newPk());
                    batch.add(cleaned);
                    stats.passedCount++;
                } else if (RulePipeline.Outcome.Status.FILTERED == outcome.getStatus()) {
                    stats.filteredCount++;
                } else {
                    stats.failedCount++;
                    if (stats.dirtySamples.size() < MAX_DIRTY_SAMPLES) {
                        Map<String, Object> sample = new LinkedHashMap<String, Object>();
                        sample.put("rule", outcome.getRuleName());
                        sample.put("reason", outcome.getMessage());
                        sample.put("row", new LinkedHashMap<String, Object>(raw));
                        stats.dirtySamples.add(sample);
                    }
                }
            }

            if (batch.size() >= ctx.batchSize) {
                flushBatch(targetConn, insertSql, batch, ctx);
                batch.clear();
            }
            // 在批次落库之后上报，保证「已处理」与「已写入」的计数口径一致
            listener.onProgress(stats.totalCount, stats.passedCount, stats.filteredCount, stats.failedCount);

            if (page.size() < ctx.batchSize) {
                break;
            }
        }

        // 收尾：把不足一批的剩余行写入。被停止时也会走到这里，保证已处理行不丢
        if (!batch.isEmpty()) {
            flushBatch(targetConn, insertSql, batch, ctx);
            batch.clear();
        }
        ctx.engine.reset();
    }

    /**
     * 批量写入目标表。整批作为一个事务，失败即抛出，由上层终止任务避免半写状态。
     */
    private void flushBatch(Connection conn, String insertSql, List<Map<String, Object>> batch, TaskContext ctx)
            throws SQLException {
        boolean oldAutoCommit = conn.getAutoCommit();
        PreparedStatement ps = null;
        try {
            conn.setAutoCommit(false);
            // upsert：同一批次事务内先按匹配键删除目标表旧行，再 INSERT 本批 —— 删与插同事务，批原子
            if ("upsert".equals(ctx.writeMode) && null != ctx.upsertKeys && !ctx.upsertKeys.isEmpty()
                    && !batch.isEmpty()) {
                deleteBatchRowsByKeys(conn, batch, ctx);
            }
            ps = conn.prepareStatement(insertSql);
            for (Map<String, Object> row : batch) {
                int idx = 1;
                ps.setObject(idx++, row.get(ctx.targetPkColumn));
                for (String col : ctx.writeColumns) {
                    ps.setObject(idx++, row.get(col));
                }
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // 回滚失败不影响原始异常的抛出
            }
            throw e;
        } finally {
            if (null != ps) {
                ps.close();
            }
            try {
                conn.setAutoCommit(oldAutoCommit);
            } catch (SQLException ignored) {
                // 恢复失败不掩盖业务逻辑
            }
        }
    }

    /**
     * upsert 模式：在同一批次事务内先按匹配键删除目标表旧行，再由调用方 INSERT 本批，实现「键存在则整行替换、不存在则新增」。
     *
     * DELETE SQL 形态：DELETE FROM {t} WHERE (k1 = ? AND k2 = ?) OR (k1 = ? AND k2 = ?) ...
     * 每组最多 DELETE_GROUP_MAX_ROWS 行，规避 SQL Server 2100 个绑定参数上限；组数多时在同一事务内串行执行。
     * 匹配键存在 NULL/空值的行不参与删除（无法定位目标旧行），仍按普通 INSERT 落库 —— 属已知限制，见接口文档。
     */
    private void deleteBatchRowsByKeys(Connection conn, List<Map<String, Object>> batch, TaskContext ctx)
            throws SQLException {
        List<String> keys = ctx.upsertKeys;
        if (null == keys || keys.isEmpty()) {
            return;
        }
        List<Map<String, Object>> matched = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : batch) {
            boolean complete = true;
            for (String key : keys) {
                Object value = row.get(key);
                if (null == value || String.valueOf(value).trim().isEmpty()) {
                    complete = false;
                    break;
                }
            }
            if (complete) {
                matched.add(row);
            }
        }
        if (matched.isEmpty()) {
            return;
        }
        StringBuilder keyCond = new StringBuilder();
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) {
                keyCond.append(" AND ");
            }
            keyCond.append(DatabaseUtil.quoteIdentifier(keys.get(i), ctx.targetDbType)).append(" = ?");
        }
        String target = DatabaseUtil.quoteIdentifier(ctx.targetTable, ctx.targetDbType);
        final int deleteGroupMaxRows = 200;
        int from = 0;
        while (from < matched.size()) {
            int to = Math.min(matched.size(), from + deleteGroupMaxRows);
            StringBuilder sql = new StringBuilder("DELETE FROM ").append(target).append(" WHERE ");
            for (int i = from; i < to; i++) {
                if (i > from) {
                    sql.append(" OR ");
                }
                sql.append("(").append(keyCond).append(")");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                int idx = 1;
                for (int i = from; i < to; i++) {
                    Map<String, Object> row = matched.get(i);
                    for (String key : keys) {
                        ps.setObject(idx++, row.get(key));
                    }
                }
                ps.executeUpdate();
            }
            from = to;
        }
    }

    /**
     * overwrite 模式：全表清空（独立事务提交），随后执行全量重灌。
     * 用户已确认接受「先删后插、中途失败留下部分数据」的容错语义。
     */
    private void clearTargetTable(Connection conn, TaskContext ctx) throws SQLException {
        String sql = "DELETE FROM " + DatabaseUtil.quoteIdentifier(ctx.targetTable, ctx.targetDbType);
        boolean oldAutoCommit = conn.getAutoCommit();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            int deleted = ps.executeUpdate();
            conn.commit();
            log.info("清洗任务 overwrite 模式已清空目标表 {}，删除 {} 行", ctx.targetTable, deleted);
        } catch (SQLException e) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // 回滚失败不掩盖原始异常
            }
            throw e;
        } finally {
            try {
                conn.setAutoCommit(oldAutoCommit);
            } catch (SQLException ignored) {
                // 恢复失败不掩盖业务逻辑
            }
        }
    }

    /**
     * 分页读取源表。按源表主键列排序，保证分页结果稳定不重不漏。
     */
    private List<Map<String, Object>> readPage(Connection conn, TaskContext ctx, int offset, int size)
            throws SQLException {
        PageClause page = buildPageClause(ctx.sourceDbType);
        String sql = buildPageSql(ctx, page.sql);
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(size);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            // 绑定顺序由 PageClause 给出，不再自行判断，避免与 SQL 占位符错位
            if (page.limitFirst) {
                ps.setInt(idx++, size);
                ps.setInt(idx++, offset);
            } else {
                ps.setInt(idx++, offset);
                ps.setInt(idx++, size);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<String, Object>();
                    for (String col : ctx.sourceColumns) {
                        row.put(col, rs.getObject(col));
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    // ---------------- SQL 构造 ----------------

    /**
     * 分页查询 SQL。按源表主键排序保证分页稳定。
     *
     * 深翻页（千万级以上）时 OFFSET 会退化，后续需改为主键区间分段。
     */
    private String buildPageSql(TaskContext ctx, String pageClause) {
        StringBuilder sb = new StringBuilder("SELECT ");
        List<String> cols = ctx.sourceColumns;
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(DatabaseUtil.quoteIdentifier(cols.get(i), ctx.sourceDbType));
        }
        sb.append(" FROM ").append(DatabaseUtil.quoteIdentifier(ctx.sourceTable, ctx.sourceDbType));
        sb.append(" ORDER BY ").append(DatabaseUtil.quoteIdentifier(ctx.sourcePkColumn, ctx.sourceDbType));
        sb.append(pageClause);
        return sb.toString();
    }

    private String buildInsertSql(TaskContext ctx) {
        StringBuilder sb = new StringBuilder("INSERT INTO ")
                .append(DatabaseUtil.quoteIdentifier(ctx.targetTable, ctx.targetDbType))
                .append(" (")
                .append(DatabaseUtil.quoteIdentifier(ctx.targetPkColumn, ctx.targetDbType));
        for (String col : ctx.writeColumns) {
            sb.append(", ").append(DatabaseUtil.quoteIdentifier(col, ctx.targetDbType));
        }
        sb.append(") VALUES (?");
        for (int i = 0; i < ctx.writeColumns.size(); i++) {
            sb.append(", ?");
        }
        sb.append(")");
        return sb.toString();
    }

    /**
     * 分页子句及其占位符语义。
     *
     * SQL 文本与绑定顺序必须同源：二者若各自独立判断「哪个占位符在前」，
     * 一旦不一致就会拼出 {@code LIMIT 0 OFFSET 20} 这类不报错但恒返回 0 行的 SQL，
     * 故障极难定位。故由本对象同时提供 SQL 与绑定顺序。
     */
    private static final class PageClause {
        /** 追加在 ORDER BY 之后的分页子句，占位符用 ? */
        final String sql;
        /** true 表示占位符顺序为 (size, offset)，即 LIMIT ? OFFSET ? */
        final boolean limitFirst;

        PageClause(String sql, boolean limitFirst) {
            this.sql = sql;
            this.limitFirst = limitFirst;
        }
    }

    /**
     * 按数据库方言给出分页子句。MySQL / PostgreSQL / SQLite 为 LIMIT 在前，其余用 SQL 标准写法。
     */
    private PageClause buildPageClause(DatabaseType dbType) {
        if (DatabaseType.MYSQL == dbType || DatabaseType.POSTGRESQL == dbType
                || DatabaseType.SQLITE == dbType) {
            return new PageClause(" LIMIT ? OFFSET ?", true);
        }
        return new PageClause(" OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", false);
    }

    // ---------------- 上下文装配 ----------------

    private TaskContext buildContext(Map<String, Object> task) {
        return buildContext(task, null);
    }

    private TaskContext buildContext(Map<String, Object> task, String overrideRuleJson) {
        String sourceRescatalogId = str(task.get("source_rescatalog_id"));
        String targetRescatalogId = str(task.get("target_rescatalog_id"));

        Map<String, Object> source = loadRescatalog(sourceRescatalogId);
        Map<String, Object> target = loadRescatalog(targetRescatalogId);

        TaskContext ctx = new TaskContext();
        ctx.sourceConnectId = str(source.get("target_connect_id"));
        ctx.targetConnectId = str(target.get("target_connect_id"));
        ctx.sourceTable = str(source.get("table_code"));
        ctx.targetTable = str(target.get("table_code"));

        // 先用原始字符串做准入校验（避免 fromType 兜底误判 ES/Neo4j 为 MYSQL），
        // 通过后再转枚举用于 SQL 方言 —— 此时取值已限定在关系型集合内，fromType 不会误判。
        String sourceDbTypeRaw = loadDatabaseType(ctx.sourceConnectId);
        String targetDbTypeRaw = loadDatabaseType(ctx.targetConnectId);
        validateRelational(sourceDbTypeRaw, "源");
        validateRelational(targetDbTypeRaw, "目标");
        ctx.sourceDbType = DatabaseType.fromType(sourceDbTypeRaw);
        ctx.targetDbType = DatabaseType.fromType(targetDbTypeRaw);

        ctx.sourcePkColumn = ctx.sourceTable + "_id";
        ctx.targetPkColumn = ctx.targetTable + "_id";

        // 源列：按 metadata_code 排序，保证列序确定（该 DM 无 ORDER BY）
        ctx.sourceColumns = loadMetadataCodes(sourceRescatalogId);
        if (ctx.sourceColumns.isEmpty()) {
            throw new RuntimeException("源资料集[" + sourceRescatalogId + "]未配置元数据字段");
        }
        // 目标列：与源列取交集，DW 不存在的列丢弃
        Set<String> targetCodes = new HashSet<String>(loadMetadataCodes(targetRescatalogId));
        ctx.writeColumns = new ArrayList<String>();
        for (String code : ctx.sourceColumns) {
            if (targetCodes.contains(code)) {
                ctx.writeColumns.add(code);
            }
        }
        if (ctx.writeColumns.isEmpty()) {
            throw new RuntimeException("源资料集与目标资料集没有同名(metadata_code)字段，无法写入");
        }

        // 数据加载方式与 upsert 匹配键（保存期已强校验，此处为执行期兜底复核）
        String writeMode = str(task.get("write_mode")).trim().toLowerCase();
        if (writeMode.isEmpty()) {
            writeMode = "append";
        }
        if (!"append".equals(writeMode) && !"overwrite".equals(writeMode) && !"upsert".equals(writeMode)) {
            throw new RuntimeException("任务 write_mode 非法：" + writeMode);
        }
        ctx.writeMode = writeMode;
        List<String> upsertKeys = new ArrayList<String>();
        if ("upsert".equals(writeMode)) {
            for (String part : str(task.get("upsert_keys")).split(",")) {
                String key = part.trim();
                if (!key.isEmpty() && !upsertKeys.contains(key)) {
                    upsertKeys.add(key);
                }
            }
            if (upsertKeys.isEmpty()) {
                throw new RuntimeException("任务 write_mode=upsert 但未配置 upsert_keys，请编辑任务补充匹配键");
            }
            Set<String> writeSet = new HashSet<String>(ctx.writeColumns);
            for (String key : upsertKeys) {
                if (!writeSet.contains(key)) {
                    throw new RuntimeException("upsert 匹配键[" + key + "]不在源/目标共有字段(写入列)中，请检查资料集元数据或编辑任务");
                }
            }
        }
        ctx.upsertKeys = upsertKeys;

        ctx.batchSize = toInt(task.get("batch_size"), DEFAULT_BATCH_SIZE);
        ctx.schema = new RecordSchema(ctx.sourceColumns);

        String ruleJson = null == overrideRuleJson || overrideRuleJson.trim().isEmpty()
                ? str(task.get("rule_json")) : overrideRuleJson;
        ctx.engine = CleaningEngine.fromJson(ruleJson, ctx.schema);
        return ctx;
    }

    // ---------------- 平台数据读取 ----------------

    private Map<String, Object> loadTask(String cleanTaskId) {
        if (null == cleanTaskId || cleanTaskId.trim().isEmpty()) {
            throw new RuntimeException("参数 clean_task_id 必传");
        }
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("clean_task_id", cleanTaskId);
        param.put("dataId", "CleanTask.selectTask");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException("未找到清洗任务 " + cleanTaskId);
        }
        return list.get(0);
    }

    private void validateEnabled(Map<String, Object> task) {
        if (!"1".equals(str(task.get("enabled")))) {
            throw new RuntimeException("清洗任务未启用，请先启用后再执行");
        }
    }

    /**
     * 读取资料集配置。
     *
     * 资料集主表是 {@code bdst_rescatalog}（主键 {@code rescatalog_id}），不是
     * {@code bdst_rescatalog_record}。平台上所有实际资料集都登记在前者，后者是本系统里
     * 另一套并行的登记体系。二者不是同一批数据，混用会查不到。
     *
     * 复用 {@code DataPush.selectRescatalogConfig}：它读 {@code bdst_rescatalog} 并
     * 已 LEFT JOIN db_config_connect，一次取回 {@code table_code} /
     * {@code target_connect_id} / {@code database_type}，无需再查
     * {@code Connention.getConfigById}，也没有目录树 INNER JOIN（资料集没挂到目录节点
     * 时不会被静默过滤掉）。平台的 {@code CleanDataExecutorComponent}、
     * {@code StructuredDataPushComponent} 等 6 个构件都走这条，是标准取法。
     */
    private Map<String, Object> loadRescatalog(String rescatalogId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException("未找到资料集 " + rescatalogId
                    + "（须为 bdst_rescatalog.rescatalog_id）");
        }
        Map<String, Object> rescatalog = list.get(0);
        if (str(rescatalog.get("target_connect_id")).isEmpty() || str(rescatalog.get("table_code")).isEmpty()) {
            throw new RuntimeException("资料集[" + rescatalogId + "]未发布或未配置目标连接");
        }
        return rescatalog;
    }

    /**
     * 读取目标连接的数据库类型原始字符串（已转小写）。
     *
     * 为何返回字符串而不是 DatabaseType 枚举：{@code DatabaseType.fromType} 是
     * 关键字包含匹配且兜底返回 MYSQL，直接用它做准入判断会让
     * {@code "neo4j"} / {@code "elasticsearch"} 被误判成 MYSQL。
     */
    private String loadDatabaseType(String connectId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("connect_id", connectId);
        param.put("dataId", "Connention.getConfigById");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException("未找到数据库连接 " + connectId);
        }
        return str(list.get(0).get("database_type")).trim().toLowerCase();
    }

    private void validateRelational(String databaseType, String role) {
        if (!isRelationalType(databaseType)) {
            throw new RuntimeException(role + "库类型[" + databaseType
                    + "]暂不支持，本期清洗仅支持关系型数据库，支持类型：" + RELATIONAL_DB_TYPES);
        }
    }

    /**
     * 读取资料集的元数据物理列名；按 metadata_code 排序保证列序确定。
     */
    private List<String> loadMetadataCodes(String rescatalogId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "MetaDataType.selectMetaDataByRescatalogId");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        List<String> codes = new ArrayList<String>();
        if (null == list) {
            return codes;
        }
        for (Map<String, Object> meta : list) {
            String code = str(meta.get("metadata_code"));
            if (!code.isEmpty() && !codes.contains(code)) {
                codes.add(code);
            }
        }
        Collections.sort(codes);
        return codes;
    }

    /**
     * 取连接元数据（含 {@code connection} / {@code db_username} / {@code dbType}）。
     *
     * 单独暴露是因为 {@code db_username} 在按平台口径解析 schema 时需要
     * （Oracle / DB2 用用户名作 schema），见 {@link #tableExists}。
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> openConnectionMeta(String connectId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("connect_id", connectId);
        Map<String, Object> result = (Map<String, Object>) getConnectionById.run(param);
        if (null == result || null == result.get("connection")) {
            throw new RuntimeException("获取数据库连接失败 connectId=" + connectId);
        }
        return result;
    }

    private Connection openConnection(String connectId) {
        return (Connection) openConnectionMeta(connectId).get("connection");
    }

    /**
     * 校验目标物理表存在。
     *
     * 清洗执行器不建表 —— 建表是「资料集发布」的职责
     * （{@code RescatalogPublishComponent}，由 {@code createtable} 标志控制）。
     * 若目标表不存在，要到 INSERT 阶段才会炸；而源端读到 0 行时压根走不到 INSERT，
     * 故障现象与真实原因相距甚远，因此在写库前显式校验并给出可操作的提示。
     */
    private void validateTargetTableExists(Connection targetConn, TaskContext ctx, String dbUsername) {
        try {
            if (!tableExists(targetConn, ctx.targetDbType, dbUsername, ctx.targetTable)) {
                throw new RuntimeException("目标表[" + ctx.targetTable + "]在目标库中不存在，"
                        + "请先在平台发布目标资料集（确保 createtable=1）以创建该表");
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (SQLException e) {
            throw new RuntimeException("校验目标表[" + ctx.targetTable + "]是否存在时失败：" + e.getMessage(), e);
        }
    }

    /**
     * 判断物理表是否存在。schema 解析复用平台 {@code DatabaseUtil.getSchema}，
     * 与 {@code TableMetadataUtil} 的取表口径一致；表名按原样精确匹配，
     * 因为平台建表时用的就是 {@code table_code} 原文
     * （见 {@code JdialectsDDLGenerator}：{@code CREATE TABLE `tableCode`}）。
     */
    private boolean tableExists(Connection conn, DatabaseType dbType, String dbUsername, String table)
            throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(
                conn.getCatalog(),
                DatabaseUtil.getSchema(dbType, dbUsername),
                table,
                new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    /**
     * 估算源表总行数，作为进度百分比的分母。
     *
     * 取自 {@code information_schema.TABLES.TABLE_ROWS} —— 读元数据不扫表，
     * 零额外开销，提交瞬间即可拿到，进度条从第一秒起就有意义。
     *
     * 代价：InnoDB 下该值是采样估算，误差可能较大。因此：
     * <ul>
     *   <li>进度百分比在 UI 上应标注「约」；</li>
     *   <li>始终同时展示精确的已处理行数；</li>
     *   <li>执行结束时用真实行数把进度修正为 100%。</li>
     * </ul>
     *
     * schema 解析复用平台 {@code DatabaseUtil.getSchema}（Oracle / DB2 用用户名），
     * 回退 {@code conn.getCatalog()}，与 {@code TableMetadataUtil} 取表口径保持一致。
     * 任何异常都返回 0（表示分母未知），绝不因取分母失败而中断清洗。
     */
    public long estimateTotalRows(Connection conn, DatabaseType dbType, String dbUsername, String table) {
        String schema = null;
        try {
            schema = DatabaseUtil.getSchema(dbType, dbUsername);
            if (null == schema || schema.isEmpty()) {
                schema = conn.getCatalog();
            }
            if (null == schema || schema.isEmpty() || null == table || table.isEmpty()) {
                return 0L;
            }
            Map<String, Object> param = new HashMap<String, Object>();
            param.put("table_schema", schema);
            param.put("table_name", table);
            param.put("dataId", "CleanTask.selectTableRows");
            List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
            if (null == list || list.isEmpty() || null == list.get(0)) {
                return 0L;
            }
            // BIGINT 经 JDBC 可能映射为 Long 或 BigDecimal，统一按 Number 取值
            Object rows = list.get(0).get("table_rows");
            if (rows instanceof Number) {
                long value = ((Number) rows).longValue();
                return value > 0 ? value : 0L;
            }
            return 0L;
        } catch (Exception e) {
            log.warn("估算表行数失败 schema={} table={} 原因={}，进度将只展示已处理行数",
                    schema, table, e.getMessage());
            return 0L;
        }
    }

    // ---------------- 日志回写 ----------------

    private void writeLog(String logId, String cleanTaskId, CleanStats stats, long startAt) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date now = new Date();
            Map<String, Object> data = new HashMap<String, Object>();
            data.put("log_id", logId);
            data.put("clean_task_id", cleanTaskId);
            data.put("start_time", sdf.format(new Date(startAt)));
            data.put("end_time", sdf.format(now));
            data.put("duration_ms", stats.durationMs);
            data.put("total_count", stats.totalCount);
            data.put("passed_count", stats.passedCount);
            data.put("filtered_count", stats.filteredCount);
            data.put("failed_count", stats.failedCount);
            data.put("status", stats.success ? "0" : "1");
            data.put("error_msg", truncate(stats.errorMsg, 2000));

            Map<String, Object> param = new HashMap<String, Object>();
            param.put("dataId", "CleanTask.insertLog");
            param.put("data", data);
            saveData.run(param);
        } catch (Exception e) {
            log.warn("写入清洗执行日志失败 taskId={} 原因={}", cleanTaskId, e.getMessage());
        }
    }

    private void updateLastExecuteTime(String cleanTaskId, Date time) {
        try {
            Map<String, Object> data = new HashMap<String, Object>();
            data.put("clean_task_id", cleanTaskId);
            data.put("last_execute_time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(time));
            Map<String, Object> param = new HashMap<String, Object>();
            param.put("dataId", "CleanTask.updateLastExecuteTime");
            param.put("data", data);
            saveData.run(param);
        } catch (Exception e) {
            log.warn("回写清洗任务执行时间失败 taskId={} 原因={}", cleanTaskId, e.getMessage());
        }
    }

    // ---------------- 工具 ----------------

    private Map<String, Object> keepOrder(Map<String, Object> row, List<String> columns) {
        Map<String, Object> ordered = new LinkedHashMap<String, Object>();
        for (String col : columns) {
            ordered.put(col, row.get(col));
        }
        return ordered;
    }

    private String newPk() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }

    private int toInt(Object value, int defaultValue) {
        if (null == value) {
            return defaultValue;
        }
        if (value instanceof Number) {
            int v = ((Number) value).intValue();
            return v > 0 ? v : defaultValue;
        }
        try {
            int v = Integer.parseInt(String.valueOf(value).trim());
            return v > 0 ? v : defaultValue;
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String truncate(String value, int max) {
        if (null == value) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    // ---------------- 结果模型 ----------------

    /**
     * 一次执行的统计结果。
     */
    public static class CleanStats {
        public boolean success;
        /**
         * 是否被用户请求停止而提前结束。
         *
         * 与 {@code success} 互斥：被停止时 {@code stopped=true}、{@code success=false}，
         * 但不算失败 —— 已写入目标库的批次全部保留，不回滚。
         * 运行器据此把实例状态置为「已停止」而不是「失败」。
         */
        public boolean stopped;
        /**
         * 执行日志 ID。由执行器生成并回填给运行器，用于把实例与日志关联
         * （异步线程取不到请求上下文，不能依赖 DM 里的 {@code $S.account} 之类写法）。
         */
        public String logId;
        public long totalCount;
        public long passedCount;
        public long filteredCount;
        public long failedCount;
        public long durationMs;
        public String sourceTable;
        public String targetTable;
        public String errorMsg;
        public final List<Map<String, Object>> dirtySamples = new ArrayList<Map<String, Object>>();

        /**
         * @return 可直接作为接口响应体的 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("success", success);
            map.put("total_count", totalCount);
            map.put("passed_count", passedCount);
            map.put("filtered_count", filteredCount);
            map.put("failed_count", failedCount);
            map.put("duration_ms", durationMs);
            map.put("source_table", sourceTable);
            map.put("target_table", targetTable);
            map.put("dirty_samples", dirtySamples);
            if (null != errorMsg) {
                map.put("error_msg", errorMsg);
            }
            return map;
        }
    }

    /**
     * 规则编译试跑的结果。
     */
    public static class RuleValidation {
        public int ruleCount;
        public int disabledRuleCount;
    }

    /**
     * 试跑预览结果。
     */
    public static class PreviewResult {
        public List<String> columns;
        public final List<Map<String, Object>> before = new ArrayList<Map<String, Object>>();
        public final List<Map<String, Object>> after = new ArrayList<Map<String, Object>>();
        public final List<Map<String, Object>> rejected = new ArrayList<Map<String, Object>>();
        public CleanStats stats;
        /** 仅在读到 0 行时填充，说明可能的原因，避免调用方靠猜 */
        public String hint;

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("columns", columns);
            map.put("before", before);
            map.put("after", after);
            map.put("rejected", rejected);
            if (null != stats) {
                Map<String, Object> s = stats.toMap();
                s.remove("dirty_samples");
                map.put("stats", s);
            }
            if (null != hint) {
                map.put("hint", hint);
            }
            return map;
        }
    }

    /**
     * 一次执行所需上下文，避免在方法间传递长参数列表。
     */
    private static class TaskContext {
        String sourceConnectId;
        String targetConnectId;
        String sourceTable;
        String targetTable;
        String sourcePkColumn;
        String targetPkColumn;
        DatabaseType sourceDbType;
        DatabaseType targetDbType;
        /** 源库用户名：Oracle / DB2 用它解析 schema，见 DatabaseUtil.getSchema */
        String sourceUsername;
        /** 目标库用户名，同上 */
        String targetUsername;
        /** 估算总行数（information_schema），进度百分比的分母；0 表示取不到 */
        long estimateTotal;
        List<String> sourceColumns;
        List<String> writeColumns;
        /** 数据加载方式：append（追加）/ overwrite（先清后灌）/ upsert（按匹配键删旧插新） */
        String writeMode;
        /** upsert 匹配键（metadata_code 列表）；非 upsert 模式为空 */
        List<String> upsertKeys;
        int batchSize;
        RecordSchema schema;
        CleaningEngine engine;
    }
}
