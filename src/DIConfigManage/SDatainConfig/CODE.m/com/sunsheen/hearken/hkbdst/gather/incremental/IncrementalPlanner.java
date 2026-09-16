package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 增量计划构建器：解析任务配置、选择方言、校验增量字段，产出 {@link IncrementalPlan}。
 *
 * 所有增量业务判断集中在此；旧采集组件只消费结果，从而保持「旧组件零业务逻辑」。
 * 配置错误（字段为空、字段不在源表、库类型不支持）一律抛异常阻断本次执行，避免脏配置静默失败。
 */
public final class IncrementalPlanner {

    private IncrementalPlanner() {
    }

    /**
     * @param tableConfig       采集任务配置（含 incremental / incremental_field / incremental_type / incremental_value）
     * @param databaseType      源库类型（db_config_connect.database_type）
     * @param queryPort         QueryDataForListComponent
     * @param sourceConnectId   源库连接ID
     * @param sourceTableName   源表名
     */
    public static IncrementalPlan resolve(Map<String, Object> tableConfig, String databaseType,
                                          IDataPort queryPort, String sourceConnectId, String sourceTableName) {
        IncrementalDialect dialect = IncrementalDialectFactory.of(databaseType);
        Map<String, Object> connectInfo = selectOne(queryPort, "StructuredGather.selectConfigById",
                "connectId", sourceConnectId);
        if (connectInfo == null) {
            throw new RuntimeException("源库连接不存在：" + sourceConnectId);
        }
        // 源表 schema：PG 系必须显式限定（源连接 search_path 不含目标 schema 时裸表名会报 relation does not exist），
        // 与字段元数据同一套候选口径（db_public → public → db_schema）
        String sourceSchema = dialect.resolveSourceSchema(queryPort, connectInfo, sourceTableName, sourceConnectId);
        if (!"1".equals(str(tableConfig.get("incremental")))) {
            // 非增量任务：仍带上方言与源表 schema，用于正确的流式游标配置（MySQL MIN_VALUE / PG 系自动提交）与源表限定
            return IncrementalPlan.inactive(dialect, sourceSchema);
        }
        if (!dialect.supportsIncremental()) {
            throw new RuntimeException("暂不支持增量采集的源库类型[" + databaseType
                    + "]，当前支持 MySQL / PostgreSQL / Oracle / 达梦 / 人大金仓");
        }
        String field = str(tableConfig.get("incremental_field"));
        if (field.isEmpty()) {
            throw new RuntimeException("采集任务配置为增量采集，但增量字段为空，请修正任务配置或关闭增量");
        }
        Set<String> columns = dialect.loadSourceColumns(queryPort, connectInfo, sourceTableName,
                sourceConnectId, sourceSchema);
        if (!columns.contains(field.toLowerCase())) {
            throw new RuntimeException("增量字段[" + field + "]不存在于源表[" + sourceTableName
                    + "]，请修正任务配置或关闭增量");
        }
        return new IncrementalPlan(dialect, true, field,
                str(tableConfig.get("incremental_type")), str(tableConfig.get("incremental_value")), sourceSchema);
    }

    private static Map<String, Object> selectOne(IDataPort queryPort, String dataId,
                                                 String paramName, Object paramValue) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put(paramName, paramValue);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryPort.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private static String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
