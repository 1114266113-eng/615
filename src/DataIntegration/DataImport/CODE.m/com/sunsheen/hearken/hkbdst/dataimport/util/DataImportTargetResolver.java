package com.sunsheen.hearken.hkbdst.dataimport.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据导入目标库解析。
 *
 * 「从 Excel 导入」手工输入表名的场景（{@link #resolveForExcelImport} / {@link #resolveForExcelImportCreate}）
 * 固定写系统 ODS 库（hearken.gather.ods.connect-id），ODS 不可用时直接报错、不回退系统主库：
 * 业务数据落 ODS，平台元数据留在主库，避免报表建到主库后用户在 ODS 里找不到。
 * 资料集带入的绑定表（{@link #resolveForTable} / {@link #resolveForRecord}）仍按原规则解析
 * （显式连接 / 按表名反查绑定库，未命中时退回系统主库）。
 *
 * 与采集模块（StructuredGatherDataComponent / DatabaseStructuredGatherDataComponent）保持同一套口径：
 * 外部连接先经 {@code AddDatabaseConfigByIdComponent} 注册到动态数据源，再从
 * {@link DynamicDataSourceConfig} 取 DataSource，避免各自直连造成连接泄漏。
 */
@Service
public class DataImportTargetResolver {

    private static final Logger logger = LoggerFactory.getLogger(DataImportTargetResolver.class);

    /** 系统主库的持久化单元名（对应 application*.yml 中 hearken.database.default） */
    public static final String DEFAULT_PERSISTENCE_UNIT = "default";

    /**
     * 按目标表名反查绑定库的元数据查询（系统主库中执行）。
     *
     * 资料集只保存连接ID（target_connect_id），不保存连接串；未显式传入 target_connect_id 时，
     * 通过这些关系还原出「这张表应该写哪个库」，避免一律落到系统主库而报「目标表不存在」。
     */
    private static final String[][] BOUND_CONNECT_SQL = {
        { "SELECT DISTINCT target_connect_id FROM bdst_rescatalog_record"
                + " WHERE UPPER(table_code) = UPPER(?)"
                + " AND target_connect_id IS NOT NULL AND target_connect_id <> ''" },
        { "SELECT DISTINCT target_connect_id FROM bdst_rescatalog"
                + " WHERE UPPER(table_code) = UPPER(?)"
                + " AND target_connect_id IS NOT NULL AND target_connect_id <> ''" },
        { "SELECT DISTINCT target_connect_id FROM bdst_in_db_config"
                + " WHERE (UPPER(target_table_name) = UPPER(?) OR UPPER(table_code) = UPPER(?))"
                + " AND target_connect_id IS NOT NULL AND target_connect_id <> ''" },
        { "SELECT DISTINCT r.target_connect_id FROM bdst_import_config i"
                + " INNER JOIN bdst_rescatalog r ON r.rescatalog_id = i.rescatalog_id"
                + " WHERE UPPER(i.table_code) = UPPER(?)"
                + " AND r.target_connect_id IS NOT NULL AND r.target_connect_id <> ''" }
    };

    /**
     * 系统 ODS 库连接ID（db_config_connect.connect_id），与快速采集固定写入的 ODS 库同一配置项。
     *
     * 「从 Excel 导入」（手工输入表名）新建的表默认落在这个库里：Excel 导入是为了把外部数据
     * 沉淀到平台的 ODS 库，而系统主库只放平台自身的元数据表。
     */
    @Value("${hearken.gather.ods.connect-id:ods}")
    private String odsConnectId;

    /**
     * 系统内置 DW 库的持久化单元名（对应 application*.yml 中 hearken.database.hkbdstdw）。
     *
     * DW 建表固定写这个内置数据源，不走 db_config_connect 连接记录：
     * 与「自定义 API 的 DW 数据源直连查询」保持同一套库口径，避免两边指向不同的库。
     */
    @Value("${hearken.gather.dw.persistence-unit:hkbdstdw}")
    private String dwPersistenceUnit;

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    private IDataPort addDatabaseConfigById;

    /** 目标库描述 */
    public static class Target {
        private final String persistenceUnit;
        private final DataSource dataSource;
        private final DatabaseType databaseType;
        private final String username;

        Target(String persistenceUnit, DataSource dataSource, DatabaseType databaseType, String username) {
            this.persistenceUnit = persistenceUnit;
            this.dataSource = dataSource;
            this.databaseType = databaseType;
            this.username = username;
        }

        public String getPersistenceUnit() {
            return persistenceUnit;
        }

        public DataSource getDataSource() {
            return dataSource;
        }

        public DatabaseType getDatabaseType() {
            return databaseType;
        }

        public String getUsername() {
            return username;
        }

        /** 是否写系统主库 */
        public boolean isDefaultTarget() {
            return DEFAULT_PERSISTENCE_UNIT.equals(persistenceUnit);
        }
    }

    /**
     * 按目标表名解析目标库：未显式指定连接时，先从平台元数据里反查该表绑定的目标库（资料集 / 采集配置）。
     *
     * 顺序：
     *   1. 显式 connectId（非 default）→ 直接使用；
     *   2. connectId 为 default → 系统主库（显式语义，不做反查）；
     *   3. 未指定 → 按 tableCode 反查绑定连接，逐个验证表确实存在，命中即用；
     *   4. 都没命中 → 系统主库（由上层抛出统一的「目标表不存在」错误）。
     *
     * @param connectId 显式指定的数据库连接ID，可为空
     * @param tableCode 目标表（物理表名）
     */
    public Target resolveForTable(String connectId, String tableCode) {
        String explicit = connectId == null ? "" : connectId.trim();
        if (!explicit.isEmpty() && !DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(explicit)) {
            return resolve(explicit);
        }
        String table = tableCode == null ? "" : tableCode.trim();
        if (DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(explicit) || table.isEmpty()) {
            return resolveDefault();
        }

        List<String> bound = boundConnectIds(table);
        // 候选连接名称/类型只用于把日志和报错写清楚，查不到不影响解析
        Map<String, String> connectNames = connectNames(bound);
        List<String> failures = new ArrayList<>();
        for (String candidate : bound) {
            try {
                Target target = resolve(candidate);
                loadTableDetail(target, table);
                logger.info("按资料集绑定关系解析到目标库：table={}，{}", table, describe(candidate, connectNames));
                return target;
            } catch (Exception e) {
                String reason = rootMessage(e);
                failures.add(describe(candidate, connectNames) + "：" + reason);
                logger.warn("表[{}]在{}中不可用，尝试下一个候选：{}", table, describe(candidate, connectNames), reason);
            }
        }
        // 反查到的绑定库都不可用，再试系统主库；仍不可用则把每个候选的失败原因一并说明，便于排查
        Target fallback = resolveDefault();
        try {
            loadTableDetail(fallback, table);
            return fallback;
        } catch (RuntimeException e) {
            if (failures.isEmpty()) {
                throw e;
            }
            throw new RuntimeException("目标表[" + table + "]在系统主库与资料集绑定的目标库中均不可用。"
                    + "候选库逐个校验的失败原因：" + String.join("；", failures)
                    + "。系统主库[" + DEFAULT_PERSISTENCE_UNIT + "]：" + rootMessage(e), e);
        }
    }

    /**
     * 按导入记录中已落库的目标库解析（异步执行 / 重跑使用）。
     *
     * 记录里的 target_connect_id 是提交时解析出来的结果，可能因为绑定关系被改、连接被删或
     * 驱动包丢失而失效。此时按表名重新反查绑定库，避免「一次解析错、每次重跑都失败」；
     * 返回的连接与记录不一致时由调用方回写记录，使后续执行不再依赖失效连接。
     *
     * @param recordedConnectId 导入记录中的目标库连接ID
     * @param tableCode         目标表（物理表名）
     * @return 可用的目标库
     */
    public Target resolveForRecord(String recordedConnectId, String tableCode) {
        String recorded = recordedConnectId == null ? "" : recordedConnectId.trim();
        if (recorded.isEmpty() || DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(recorded)) {
            return resolveForTable(recorded, tableCode);
        }
        try {
            Target target = resolve(recorded);
            loadTableDetail(target, tableCode);
            return target;
        } catch (RuntimeException e) {
            String reason = rootMessage(e);
            logger.warn("导入记录中的目标库[{}]已无法访问表[{}]（{}），按表名重新解析目标库", recorded, tableCode, reason);
            Target retry;
            try {
                retry = resolveForTable("", tableCode);
            } catch (RuntimeException retryError) {
                throw new RuntimeException("导入记录中的目标库[" + recorded + "]不可用：" + reason
                        + "；按表名重新解析目标库同样失败：" + rootMessage(retryError), e);
            }
            if (recorded.equalsIgnoreCase(retry.getPersistenceUnit())) {
                throw e;
            }
            logger.info("导入记录目标库已自动修正：记录值={}，重新解析值={}，表={}",
                    recorded, retry.getPersistenceUnit(), tableCode);
            return retry;
        }
    }

    /** 系统 ODS 库连接ID（hearken.gather.ods.connect-id），未配置时为空串 */
    public String getOdsConnectId() {
        return odsConnectId == null ? "" : odsConnectId.trim();
    }

    /**
     * 系统 ODS 库目标（Excel 导入的目标库）。
     *
     * 未配置 / 连接不存在 / 数据源注册失败（如驱动 jar 在部署机器上不可用）时直接抛异常并带上根因：
     * Excel 导入的表必须落 ODS 库，静默退回系统主库会把表建到错误的库——导入记录显示成功、
     * 用户去 ODS 库却找不到表，问题很难发现，所以这里不做兜底。
     */
    public Target resolveOdsRequired() {
        String connectId = getOdsConnectId();
        if (connectId.isEmpty()) {
            throw new RuntimeException("系统 ODS 库连接未配置，请检查配置项 hearken.gather.ods.connect-id");
        }
        try {
            Target target = resolve(connectId);
            logger.info("Excel 导入目标库：系统 ODS 库[{}]，类型={}", connectId, target.getDatabaseType());
            return target;
        } catch (RuntimeException e) {
            throw new RuntimeException("系统 ODS 库[" + connectId + "]不可用，Excel 导入无法建表 / 写数："
                    + rootMessage(e), e);
        }
    }

    /**
     * 系统内置 DW 库目标（DW 建表的目标库）。
     *
     * 未配置 / 数据源未注册（如驱动不可用）时直接抛异常并带上根因，不回退系统主库：
     * DW 表必须建在 DW 库，静默建到主库会让用户在 DW 库里找不到表，问题很难发现。
     */
    public Target resolveDwRequired() {
        String unit = dwPersistenceUnit == null ? "" : dwPersistenceUnit.trim();
        if (unit.isEmpty()) {
            throw new RuntimeException("系统 DW 库数据源未配置，请检查配置项 hearken.gather.dw.persistence-unit");
        }
        Target target = resolveByPersistenceUnit(unit);
        logger.info("DW 建表目标库：内置数据源[{}]，类型={}", unit, target.getDatabaseType());
        return target;
    }

    /**
     * 按持久化单元名（application*.yml 中 hearken.database 下的键）解析目标库。
     *
     * 与 {@link #resolve(String)} 的区别：{@code resolve} 面向 db_config_connect 里的外部连接，
     * 需要先注册动态数据源；这里直接取框架已注册的内置数据源。
     */
    public Target resolveByPersistenceUnit(String persistenceUnit) {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource dataSource = all == null ? null : all.get(persistenceUnit);
        if (dataSource == null && all != null) {
            for (Map.Entry<String, DataSource> entry : all.entrySet()) {
                if (entry.getKey() != null && persistenceUnit.equalsIgnoreCase(entry.getKey().trim())) {
                    dataSource = entry.getValue();
                    break;
                }
            }
        }
        if (dataSource == null) {
            throw new RuntimeException("未找到内置数据源[name=" + persistenceUnit + "]，"
                    + "请检查 hearken.database 配置，当前已注册数据源："
                    + (all == null ? "" : all.keySet()));
        }
        return new Target(persistenceUnit, dataSource, readDatabaseType(dataSource), readUsername(dataSource));
    }

    /**
     * 「从 Excel 导入」（手工输入表名）解析目标库：解析、字段匹配、导入三处共用，保证口径一致。
     *
     *   1. 显式指定了连接（非 default）→ 直接用该连接（资料集行带入的绑定库）；
     *   2. 手工导入（未指定 / default）→ 固定用系统 ODS 库；表还没建在 ODS 时 loadTableDetail 会报
     *      「表不存在」，由提交阶段在 ODS 建表后再导入。
     *
     * 不再回退系统主库 / 绑定库：历史上建在主库里的同名表会把新导入「吸」到主库，
     * 结果 ODS 库里始终看不到这张表（且导入记录显示成功）。
     *
     * @param connectId 显式指定的数据库连接ID，可为空
     * @param tableCode 目标表（物理表名）
     */
    public Target resolveForExcelImport(String connectId, String tableCode) {
        String explicit = connectId == null ? "" : connectId.trim();
        if (!explicit.isEmpty() && !DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(explicit)) {
            return resolve(explicit);
        }
        return resolveOdsRequired();
    }

    /**
     * 「从 Excel 导入」新建表时的建表库解析：与 {@link #resolveForExcelImport} 同一口径，固定 ODS 库。
     *
     * @param connectId 显式指定的数据库连接ID，可为空
     * @param tableCode 将要新建的目标表（物理表名）
     */
    public Target resolveForExcelImportCreate(String connectId, String tableCode) {
        String explicit = connectId == null ? "" : connectId.trim();
        if (!explicit.isEmpty() && !DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(explicit)) {
            return resolve(explicit);
        }
        return resolveOdsRequired();
    }

    /**
     * 候选连接名称/类型（connect_id -> 「名称 / 类型」），仅用于日志与报错，失败时降级为空表。
     */
    private Map<String, String> connectNames(List<String> connectIds) {
        Map<String, String> names = new HashMap<>();
        if (connectIds == null || connectIds.isEmpty()) {
            return names;
        }
        StringBuilder sql = new StringBuilder(
                "SELECT connect_id, connect_name, database_type FROM db_config_connect WHERE connect_id IN (");
        for (int i = 0; i < connectIds.size(); i++) {
            sql.append(i == 0 ? "?" : ",?");
        }
        sql.append(")");
        try (Connection connection = resolveDefault().getDataSource().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < connectIds.size(); i++) {
                statement.setObject(i + 1, connectIds.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("connect_id");
                    if (id == null || id.trim().isEmpty()) {
                        continue;
                    }
                    StringBuilder label = new StringBuilder();
                    String name = rs.getString("connect_name");
                    if (name != null && !name.trim().isEmpty()) {
                        label.append(name.trim());
                    }
                    String type = rs.getString("database_type");
                    if (type != null && !type.trim().isEmpty()) {
                        if (label.length() > 0) {
                            label.append(" / ");
                        }
                        label.append(type.trim());
                    }
                    if (label.length() > 0) {
                        names.put(id.trim(), label.toString());
                    }
                }
            }
        } catch (Exception e) {
            logger.debug("查询候选连接名称失败（不影响解析）：{}", e.getMessage());
        }
        return names;
    }

    /** 连接的可读描述：连接[14｜公司OA系统测试库 / oracle] */
    private String describe(String connectId, Map<String, String> connectNames) {
        String label = connectNames == null ? null : connectNames.get(connectId);
        return label == null || label.isEmpty()
                ? "连接[" + connectId + "]"
                : "连接[" + connectId + "｜" + label + "]";
    }

    /**
     * 汇总异常链上的消息（顶层 -> 根因），把「驱动加载失败 / 表不存在 / 无权限」这类原因说清楚。
     */
    private String rootMessage(Throwable e) {
        if (e == null) {
            return "";
        }
        List<String> messages = new ArrayList<>();
        int depth = 0;
        for (Throwable current = e; current != null && depth < 10; current = current.getCause(), depth++) {
            String message = current.getMessage();
            if (message == null) {
                continue;
            }
            message = message.trim();
            if (!message.isEmpty() && !messages.contains(message)) {
                messages.add(message);
            }
            if (messages.size() >= 4) {
                break;
            }
        }
        if (messages.isEmpty()) {
            return e.getClass().getSimpleName();
        }
        String joined = String.join(" -> ", messages);
        return joined.length() > 600 ? joined.substring(0, 600) + "..." : joined;
    }

    /** 按表名反查资料集/采集配置绑定的目标库连接ID（去重，保持注册顺序） */
    private List<String> boundConnectIds(String tableCode) {
        List<String> ids = new ArrayList<>();
        DataSource dataSource = resolveDefault().getDataSource();
        try (Connection connection = dataSource.getConnection()) {
            for (String[] query : BOUND_CONNECT_SQL) {
                List<String> params = new ArrayList<>();
                for (int i = 0; i < countPlaceholders(query[0]); i++) {
                    params.add(tableCode);
                }
                collectConnectIds(connection, ids, query[0], params);
            }
        } catch (Exception e) {
            logger.warn("查询资料集绑定关系失败，按系统主库处理：{}", e.getMessage());
        }
        return ids;
    }

    private void collectConnectIds(Connection connection, List<String> ids, String sql, List<String> params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString(1);
                    if (id != null && !id.trim().isEmpty() && !ids.contains(id.trim())) {
                        ids.add(id.trim());
                    }
                }
            }
        } catch (Exception e) {
            // 元数据表缺失或字段命名变化时不影响主流程，降级为系统主库
            logger.debug("按表名查询绑定连接失败（忽略）：{}", e.getMessage());
        }
    }

    private int countPlaceholders(String sql) {
        int count = 0;
        for (int i = 0; i < sql.length(); i++) {
            if (sql.charAt(i) == '?') {
                count++;
            }
        }
        return count;
    }

    /**
     * 解析目标库。
     *
     * @param connectId 外部数据库连接ID；为空或 default 时使用系统主库
     */
    public Target resolve(String connectId) {
        if (connectId == null || connectId.trim().isEmpty()
                || DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(connectId.trim())) {
            return resolveDefault();
        }
        String normalized = connectId.trim();
        // 注册动态数据源（已注册时会返回类型，重复注册由框架幂等处理）
        Object databaseType = addDatabaseConfigById.run(single("connect_id", normalized));
        DataSource dataSource = dataSources.getDataSources().get(normalized);
        if (dataSource == null) {
            throw new RuntimeException("未找到目标库数据源连接：" + normalized);
        }
        DatabaseType type = DatabaseType.fromType(databaseType == null ? null : databaseType.toString());
        String username = readUsername(dataSource);
        logger.info("数据导入目标库：connect_id={}，类型={}", normalized, type);
        return new Target(normalized, dataSource, type, username);
    }

    private Target resolveDefault() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource dataSource = all == null ? null : all.get(DEFAULT_PERSISTENCE_UNIT);
        if (dataSource == null && all != null) {
            // 兼容大小写/别名注册的默认数据源，但不允许退化成“随便挑一个”，避免写错库
            for (Map.Entry<String, DataSource> entry : all.entrySet()) {
                if (entry.getKey() != null && DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(entry.getKey().trim())) {
                    dataSource = entry.getValue();
                    break;
                }
            }
        }
        if (dataSource == null) {
            throw new RuntimeException("未获取到系统主库数据源[name=" + DEFAULT_PERSISTENCE_UNIT + "]，"
                    + "请检查 hearken.database.default 配置" + (all == null ? "" : "，当前已注册数据源：" + all.keySet()));
        }
        return new Target(DEFAULT_PERSISTENCE_UNIT, dataSource, readDatabaseType(dataSource), readUsername(dataSource));
    }

    /** 取目标表的结构信息（含每列注释，用于 Excel 表头与表字段的自动匹配） */
    public Map<String, Object> loadTableDetail(Target target, String tableName) {
        try (Connection connection = target.getDataSource().getConnection()) {
            Map<String, Object> detail = DatabaseUtil.getTableDetail(connection, target.getDatabaseType(),
                    target.getUsername(), tableName);
            if (detail == null) {
                throw new RuntimeException("目标表不存在或当前账号无权限访问：" + tableName);
            }
            return detail;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("读取目标表[" + tableName + "]结构失败：" + e.getMessage(), e);
        }
    }

    /**
     * 目标库中是否已存在该表（建表前判断，以及建表报错后的兜底确认，避免并发建表被当成失败）。
     */
    public boolean tableExists(Target target, String tableName) {
        try {
            loadTableDetail(target, tableName);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ==================== 关联资料集查询（系统主库） ====================

    /**
     * 按目标表名反查该表绑定的资料集（bdst_rescatalog_record）。
     *
     * <p>「关联资料集」项在目标表存在时由表数据带出：表名一但查到，就把资料集信息一并返回给前端，
     * 前端只读展示并随导入记录保存；表不存在或没有绑定时返回空 Map（前端保持可手工输入）。
     *
     * @return {rescatalog_id, rescatalog_code, rescatalog_name, rescatalog_type_id}，查不到时为空 Map
     */
    public Map<String, Object> loadRescatalogByTable(String tableCode) {
        String table = tableCode == null ? "" : tableCode.trim();
        if (table.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return queryRescatalog("SELECT r.rescatalog_record_id, r.rescatalog_code, r.rescatalog_name, r.target_connect_id"
                + " FROM bdst_rescatalog_record r"
                + " WHERE UPPER(r.table_code) = UPPER(?)"
                + " ORDER BY r.last_updated_date DESC", table);
    }

    /**
     * 按资料集名称或编码查重（bdst_rescatalog_record）：为「Excel 导入自动创建资料集」把关，
     * 库里已有同名或同编码的资料集就不再重复创建。
     *
     * <p>注意：查不到只代表确实不存在；查询本身失败时抛异常，避免把「查不到」与「查询出错」
     * 混为一谈而建出重复资料集（调用方按建资料集失败处理，导入照常进行）。
     *
     * @return {rescatalog_record_id, rescatalog_code, rescatalog_name, table_code, target_connect_id}，
     *         不存在时为空 Map
     */
    public Map<String, Object> loadRescatalogByNameOrCode(String rescatalogName, String rescatalogCode) {
        String name = rescatalogName == null ? "" : rescatalogName.trim();
        String code = rescatalogCode == null ? "" : rescatalogCode.trim();
        Map<String, Object> result = new LinkedHashMap<>();
        if (name.isEmpty() && code.isEmpty()) {
            return result;
        }
        String sql = "SELECT r.rescatalog_record_id, r.rescatalog_code, r.rescatalog_name, r.table_code, r.target_connect_id"
                + " FROM bdst_rescatalog_record r"
                + " WHERE UPPER(r.rescatalog_name) = UPPER(?) OR UPPER(r.rescatalog_code) = UPPER(?)"
                + " ORDER BY r.last_updated_date DESC";
        try (Connection connection = resolveDefault().getDataSource().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, name);
            statement.setObject(2, code);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    result.put("rescatalog_record_id", str(rs.getString("rescatalog_record_id")));
                    result.put("rescatalog_code", str(rs.getString("rescatalog_code")));
                    result.put("rescatalog_name", str(rs.getString("rescatalog_name")));
                    result.put("table_code", str(rs.getString("table_code")));
                    result.put("target_connect_id", str(rs.getString("target_connect_id")));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("查询资料集是否已存在失败：" + rootMessage(e), e);
        }
        return result;
    }

    /**
     * 按资料集名称（或编码）反查资料集：用于补齐用户手工输入的「关联资料集」的 ID/编码/分类，
     * 同时返回资料集绑定的目标库连接ID（target_connect_id），供前端选资料集后自动带出目标库。
     *
     * @return {rescatalog_id, rescatalog_code, rescatalog_name, rescatalog_type_id, target_connect_id}，查不到时为空 Map
     */
    public Map<String, Object> loadRescatalogByName(String rescatalogName) {
        String name = rescatalogName == null ? "" : rescatalogName.trim();
        if (name.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return queryRescatalog("SELECT r.rescatalog_record_id, r.rescatalog_code, r.rescatalog_name, r.target_connect_id"
                + " FROM bdst_rescatalog_record r"
                + " WHERE UPPER(r.rescatalog_name) = UPPER(?) OR UPPER(r.rescatalog_code) = UPPER(?)"
                + " ORDER BY r.last_updated_date DESC", name, name);
    }

    /**
     * 校验资料集是否已绑定其他表（「从 Excel 导入」新建资料集时使用）。
     *
     * <p>业务规则：一个资料集只能对应一张表。工具栏「从 Excel 导入」时用户手工填写资料集名称/编码，
     * 若同名或同编码的资料集已存在且绑定了其他表（table_code 非空且不等于当前导入表），
     * 则不允许再用该资料集导入到新表，返回已绑定的表名供前端提示；
     * 若资料集不存在、或存在但未绑定表、或绑定的就是当前表，返回空串表示无冲突。
     *
     * @param rescatalogName 资料集名称（可空）
     * @param rescatalogCode 资料集编码（可空）
     * @param currentTableCode 当前导入的目标表（物理表名）
     * @return 冲突的表名（物理表名），无冲突返回空串
     */
    public String checkRescatalogTableConflict(String rescatalogName, String rescatalogCode, String currentTableCode) {
        String name = rescatalogName == null ? "" : rescatalogName.trim();
        String code = rescatalogCode == null ? "" : rescatalogCode.trim();
        String current = currentTableCode == null ? "" : currentTableCode.trim();
        if (name.isEmpty() && code.isEmpty()) {
            return "";
        }
        StringBuilder sql = new StringBuilder(
                "SELECT r.table_code FROM bdst_rescatalog_record r WHERE ");
        List<String> params = new ArrayList<>();
        if (!name.isEmpty() && !code.isEmpty()) {
            sql.append("(UPPER(r.rescatalog_name) = UPPER(?) OR UPPER(r.rescatalog_code) = UPPER(?))");
            params.add(name);
            params.add(code);
        } else if (!name.isEmpty()) {
            sql.append("UPPER(r.rescatalog_name) = UPPER(?)");
            params.add(name);
        } else {
            sql.append("UPPER(r.rescatalog_code) = UPPER(?)");
            params.add(code);
        }
        sql.append(" AND r.table_code IS NOT NULL AND r.table_code <> ''");
        try (Connection connection = resolveDefault().getDataSource().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String boundTable = str(rs.getString("table_code")).trim();
                    if (!boundTable.isEmpty()
                            && !boundTable.equalsIgnoreCase(current)) {
                        return boundTable;
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("校验资料集绑定表冲突失败，按无冲突处理：{}", e.getMessage());
        }
        return "";
    }

    /**
     * 查询资料集记录（系统主库）：只取第一条命中的记录，并尽力补齐分类节点ID
     * （bdst_catalog_type_rel.rescatalog_type_id；该表缺失或没有关联时留空，不影响主流程）。
     */
    private Map<String, Object> queryRescatalog(String sql, String... params) {
        Map<String, Object> result = new LinkedHashMap<>();
        try (Connection connection = resolveDefault().getDataSource().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            String recordId = null;
            try (ResultSet rs = statement.executeQuery()) {
                // 不写 LIMIT / ROWNUM：各家方言写法不同，这里只取第一条
                if (rs.next()) {
                    recordId = rs.getString("rescatalog_record_id");
                    result.put("rescatalog_id", str(recordId));
                    result.put("rescatalog_code", str(rs.getString("rescatalog_code")));
                    result.put("rescatalog_name", str(rs.getString("rescatalog_name")));
                    // 资料集绑定的目标库连接ID：前端选资料集后可自动带出目标库
                    result.put("target_connect_id", str(rs.getString("target_connect_id")));
                }
            }
            if (!result.isEmpty()) {
                result.put("rescatalog_type_id", loadRescatalogTypeId(connection, recordId));
            }
        } catch (Exception e) {
            // 元数据表缺失 / 字段命名变化时不影响解析与导入，只留下可查的日志
            logger.warn("查询资料集信息失败，按未关联处理：{}", e.getMessage());
            return new LinkedHashMap<>();
        }
        return result;
    }

    /** 资料集分类节点ID（bdst_catalog_type_rel.rescatalog_type_id）：查不到返回空串 */
    private String loadRescatalogTypeId(Connection connection, String recordId) {
        if (recordId == null || recordId.trim().isEmpty()) {
            return "";
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT MIN(t.rescatalog_type_id) AS rescatalog_type_id FROM bdst_catalog_type_rel t"
                        + " WHERE t.rescatalog_id = ?")) {
            statement.setObject(1, recordId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? str(rs.getString("rescatalog_type_id")) : "";
            }
        } catch (Exception e) {
            logger.debug("查询资料集分类节点失败（忽略）：{}", e.getMessage());
            return "";
        }
    }

    /**
     * 资料集当前挂载的全部分类节点ID（bdst_catalog_type_rel.rescatalog_type_id，保持查询顺序）。
     *
     * <p>「开始导入」回写资料集分类前先看一眼：所选分类已经在关系里就不动，
     * 避免把资料集可能挂的其他分类误删掉；查不到（含关系表缺失）时返回空列表，
     * 由调用方按“需要回写”处理。
     *
     * @return 分类节点ID列表，查不到 / 查询失败时为空列表
     */
    public List<String> loadRescatalogTypeIds(String rescatalogRecordId) {
        String recordId = rescatalogRecordId == null ? "" : rescatalogRecordId.trim();
        if (recordId.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> typeIds = new ArrayList<>();
        try (Connection connection = resolveDefault().getDataSource().getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT t.rescatalog_type_id FROM bdst_catalog_type_rel t WHERE t.rescatalog_id = ?")) {
            statement.setObject(1, recordId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String typeId = str(rs.getString("rescatalog_type_id")).trim();
                    if (!typeId.isEmpty()) {
                        typeIds.add(typeId);
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("查询资料集分类关系失败（按需要回写处理）：{}", e.getMessage());
            return new ArrayList<>();
        }
        return typeIds;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    /** 表结构中的列名清单（小写），用于提交前校验字段映射 */
    public List<String> columnNames(Map<String, Object> tableDetail) {
        List<String> names = new ArrayList<>();
        Object columns = tableDetail == null ? null : tableDetail.get("columns");
        if (!(columns instanceof List)) {
            return names;
        }
        for (Object item : (List<?>) columns) {
            if (item instanceof Map) {
                Object name = ((Map<?, ?>) item).get("columnName");
                if (name != null) {
                    names.add(name.toString().toLowerCase());
                }
            }
        }
        return names;
    }

    /** 列名 -> 列元数据（小写列名为键） */
    public Map<String, Map<String, Object>> columnIndex(Map<String, Object> tableDetail) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        Object columns = tableDetail == null ? null : tableDetail.get("columns");
        if (!(columns instanceof List)) {
            return result;
        }
        for (Object item : (List<?>) columns) {
            if (item instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> column = (Map<String, Object>) item;
                Object name = column.get("columnName");
                if (name != null) {
                    result.put(name.toString().toLowerCase(), column);
                }
            }
        }
        return result;
    }

    /** 按数据库类型引用标识符（MySQL 反引号，其余双引号/方括号） */
    public String quote(String identifier, Target target) {
        return DatabaseDialect.quoteIdentifier(identifier, target.getDatabaseType());
    }

    private DatabaseType readDatabaseType(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            return DatabaseType.fromType(product);
        } catch (Exception e) {
            logger.warn("识别目标库类型失败，按 MySQL 处理：{}", e.getMessage());
            return DatabaseType.MYSQL;
        }
    }

    private String readUsername(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            return connection.getMetaData().getUserName();
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> single(String key, Object value) {
        Map<String, Object> param = new HashMap<>();
        param.put(key, value);
        return param;
    }
}
