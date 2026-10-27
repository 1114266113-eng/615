package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 节点执行目标库解析（{@code bdst_dev_task.target_connect_id}，Q2）。
 *
 * <p>口径与既有采集 / Excel 导入一致：外部连接先经 {@code AddDatabaseConfigByIdComponent}
 * 注册到动态数据源，再从 {@link DynamicDataSourceConfig} 取 {@code DataSource}，
 * 避免各自直连造成连接泄漏；{@code target_connect_id} 为空或 {@code default} 时回落系统主库，
 * 并让调用方在日志里记一条 {@code [WARN] 未指定目标库，使用系统主库}（不因此让节点失败）。
 */
@Service("DevTargetResolver")
public class DevTargetResolver {

    private static final Logger logger = LoggerFactory.getLogger(DevTargetResolver.class);

    /** 系统主库的持久化单元名（对应 application*.yml 中 hearken.database.default 的键） */
    public static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    private IDataPort addDatabaseConfigById;

    /** 目标库描述 */
    public static class Target {
        private final String connectId;
        private final DataSource dataSource;
        private final boolean fallbackDefault;

        Target(String connectId, DataSource dataSource, boolean fallbackDefault) {
            this.connectId = connectId;
            this.dataSource = dataSource;
            this.fallbackDefault = fallbackDefault;
        }

        public String getConnectId() {
            return connectId;
        }

        public DataSource getDataSource() {
            return dataSource;
        }

        /** 是否是「没配目标库、回落系统主库」的情况（日志要提醒） */
        public boolean isFallbackDefault() {
            return fallbackDefault;
        }
    }

    /**
     * 解析目标库。
     *
     * @param connectId {@code bdst_dev_task.target_connect_id}，为空 / default 时用系统主库
     */
    public Target resolve(String connectId) {
        String id = connectId == null ? "" : connectId.trim();
        if (id.isEmpty() || DEFAULT_PERSISTENCE_UNIT.equalsIgnoreCase(id)) {
            return resolveDefault();
        }
        DataSource existing = find(id);
        if (existing != null) {
            return new Target(id, existing, false);
        }
        synchronized (this) {
            existing = find(id);
            if (existing != null) {
                return new Target(id, existing, false);
            }
            // 注册动态数据源（已注册时由框架幂等处理）
            addDatabaseConfigById.run(single("connect_id", id));
            DataSource dataSource = find(id);
            if (dataSource == null) {
                throw new RuntimeException("未找到执行目标库的数据源连接：" + id + "，请在「数据连接」里确认该连接可用");
            }
            logger.info("离线开发节点执行目标库：connect_id={}", id);
            return new Target(id, dataSource, false);
        }
    }

    private Target resolveDefault() {
        DataSource dataSource = find(DEFAULT_PERSISTENCE_UNIT);
        if (dataSource == null) {
            Map<String, DataSource> all = dataSources.getDataSources();
            throw new RuntimeException("未获取到系统主库数据源[name=" + DEFAULT_PERSISTENCE_UNIT + "]，"
                    + "请检查 hearken.database.default 配置"
                    + (all == null ? "" : "，当前已注册数据源：" + all.keySet()));
        }
        return new Target(DEFAULT_PERSISTENCE_UNIT, dataSource, true);
    }

    /** 按连接ID取已注册的数据源（兼容大小写注册） */
    private DataSource find(String connectId) {
        Map<String, DataSource> all = dataSources.getDataSources();
        if (all == null || all.isEmpty()) {
            return null;
        }
        DataSource dataSource = all.get(connectId);
        if (dataSource != null) {
            return dataSource;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && connectId.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private Map<String, Object> single(String key, Object value) {
        return Map.of(key, value);
    }
}
