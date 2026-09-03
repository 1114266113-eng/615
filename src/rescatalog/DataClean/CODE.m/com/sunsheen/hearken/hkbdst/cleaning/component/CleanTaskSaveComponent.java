package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.hkbdst.cleaning.component.CleanTaskExecutorComponent.RuleValidation;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleJsonLoader;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 清洗任务新增 / 编辑（合一）。
 *
 * 用 {@code clean_task_id} 是否为空区分新增与更新 —— 两者校验逻辑完全一致。
 * 新增时客户端无需传该字段（不传、传空串、传 null 等价），主键由后端用 UUID 自动生成。
 *
 * 保存即校验：入库前完成 7 步校验，其中第 6 步会用源资料集字段建
 * {@code RecordSchema} 并构造清洗引擎做规则编译试跑，
 * 让「规则类型不支持 / 列名不存在 / 参数非法」在保存阶段就暴露。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskSave.json }</pre>
 */
@Service("CleanTaskSaveComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskSaveComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    CleanTaskExecutorComponent executor;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskSaveComponent", memo = "新增或编辑清洗任务", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "clean_task_id", comment = "清洗任务ID；不传或传空串=新增（ID由后端UUID自动生成），传入已有ID=更新"),
            @ParamItem(type = "java.lang.String", name = "task_code", comment = "任务编码"),
            @ParamItem(type = "java.lang.String", name = "task_name", comment = "任务名称"),
            @ParamItem(type = "java.lang.String", name = "source_rescatalog_id", comment = "源资料集ID(ODS)"),
            @ParamItem(type = "java.lang.String", name = "target_rescatalog_id", comment = "目标资料集ID(DW)"),
            @ParamItem(type = "java.util.Map", name = "rule_json", comment = "清洗规则对象（整包），形如 {version:1, rules:[...]}；兼容传 JSON 字符串"),
            @ParamItem(type = "java.lang.String", name = "enabled", comment = "1启用 0停用，默认0"),
            @ParamItem(type = "java.lang.Integer", name = "batch_size", comment = "写入批次大小，默认1000"),
            @ParamItem(type = "java.lang.String", name = "write_mode", comment = "数据加载方式：append追加写入(默认) / overwrite覆盖写入(先清空后全量重灌) / upsert更新写入(按 upsert_keys 业务匹配键删旧插新)"),
            @ParamItem(type = "java.lang.String", name = "upsert_keys", comment = "upsert 匹配键，逗号分隔的源/目标共有字段编码（如 patient_id,visit_date）；仅 write_mode=upsert 时生效")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果")
    })
    public Object run(Map param) {
        String taskId = str(param.get("clean_task_id"));
        String taskCode = str(param.get("task_code")).trim();
        String taskName = str(param.get("task_name")).trim();
        String sourceId = str(param.get("source_rescatalog_id")).trim();
        String targetId = str(param.get("target_rescatalog_id")).trim();
        String ruleJson = RuleJsonLoader.writeAsString(param.get("rule_json")).trim();
        String enabled = str(param.get("enabled")).trim();
        if (enabled.isEmpty()) {
            enabled = "0";
        }
        int batchSize = toInt(param.get("batch_size"), 1000);

        // 数据加载方式：缺省/空串一律按 append（与存量任务行为一致）
        String writeMode = str(param.get("write_mode")).trim().toLowerCase();
        if (writeMode.isEmpty()) {
            writeMode = "append";
        }
        if (!"append".equals(writeMode) && !"overwrite".equals(writeMode) && !"upsert".equals(writeMode)) {
            throw new RuntimeException("参数 write_mode 仅支持 append/overwrite/upsert，当前传入："
                    + str(param.get("write_mode")));
        }
        // upsert 匹配键：逗号拆分去空去重；非 upsert 模式一律忽略并置空
        String upsertKeys = normalizeUpsertKeys(param.get("upsert_keys"));
        if ("upsert".equals(writeMode) && upsertKeys.isEmpty()) {
            throw new RuntimeException("write_mode=upsert 时必传 upsert_keys（逗号分隔的业务匹配键）");
        }
        if (!"upsert".equals(writeMode)) {
            upsertKeys = "";
        }

        // 1. 必填校验
        if (taskCode.isEmpty()) {
            throw new RuntimeException("参数 task_code 必传");
        }
        if (taskName.isEmpty()) {
            throw new RuntimeException("参数 task_name 必传");
        }
        if (sourceId.isEmpty()) {
            throw new RuntimeException("参数 source_rescatalog_id 必传");
        }
        if (targetId.isEmpty()) {
            throw new RuntimeException("参数 target_rescatalog_id 必传");
        }

        // 2. 源 ≠ 目标
        if (sourceId.equals(targetId)) {
            throw new RuntimeException("源资料集与目标资料集不能相同");
        }

        // 3. 两端资料集存在、已发布，且目标库为关系型；返回配置供后续复用，避免重复查询
        Map<String, Object> sourceRescatalog = checkRescatalog(sourceId, "源");
        Map<String, Object> targetRescatalog = checkRescatalog(targetId, "目标");

        // 4. 两端不能指向同一库的同一张表，否则会变成自我读写
        checkNotSamePhysicalTable(sourceRescatalog, targetRescatalog);

        // 5. rule_json 非空
        if (ruleJson.isEmpty()) {
            throw new RuntimeException("参数 rule_json 必传");
        }

        // 6. 规则编译试跑（保存即校验的核心）
        RuleValidation validation = executor.validateRules(sourceId, ruleJson);

        // 6.1 upsert 匹配键必须同时存在于源、目标资料集元数据（保证执行期键值必然进入写入列）
        if ("upsert".equals(writeMode) && !upsertKeys.isEmpty()) {
            Set<String> sourceCodes = new HashSet<String>(loadMetadataCodes(sourceId));
            Set<String> targetCodes = new HashSet<String>(loadMetadataCodes(targetId));
            for (String key : upsertKeys.split(",")) {
                String k = key.trim();
                if (k.isEmpty()) {
                    continue;
                }
                if (!sourceCodes.contains(k)) {
                    throw new RuntimeException("upsert 匹配键[" + k + "]不在源资料集元数据中");
                }
                if (!targetCodes.contains(k)) {
                    throw new RuntimeException("upsert 匹配键[" + k + "]不在目标资料集元数据中");
                }
            }
        }

        // 7. 新增时任务编码唯一
        boolean insert = taskId.isEmpty();
        if (insert && existsTaskCode(taskCode)) {
            throw new RuntimeException("任务编码已存在：" + taskCode);
        }
        if (insert) {
            taskId = UUID.randomUUID().toString().replace("-", "");
        }

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("clean_task_id", taskId);
        data.put("task_code", taskCode);
        data.put("task_name", taskName);
        data.put("source_rescatalog_id", sourceId);
        data.put("target_rescatalog_id", targetId);
        data.put("rule_json", ruleJson);
        data.put("enabled", enabled);
        data.put("batch_size", batchSize);
        data.put("write_mode", writeMode);
        data.put("upsert_keys", upsertKeys);

        Map<String, Object> saveParam = new HashMap<String, Object>();
        saveParam.put("dataId", insert ? "CleanTask.insertTask" : "CleanTask.updateTask");
        saveParam.put("data", data);
        saveData.run(saveParam);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("clean_task_id", taskId);
        result.put("mode", insert ? "insert" : "update");
        result.put("rule_count", validation.ruleCount);
        result.put("disabled_rule_count", validation.disabledRuleCount);
        result.put("write_mode", writeMode);
        result.put("msg", "清洗任务保存成功");
        return result;
    }

    // ---------------- 校验 ----------------

    /**
     * 校验资料集存在、已发布、目标库为关系型数据库；通过后返回其配置供后续复用。
     *
     * 资料集主表是 {@code bdst_rescatalog}（主键 {@code rescatalog_id}）。
     * 平台上所有实际资料集都登记在这张表；{@code bdst_rescatalog_record} 是另一套
     * 并行的登记体系，两者不是同一批数据，查它会得到「资料集不存在」的假象。
     *
     * 因此这里复用 {@code DataPush.selectRescatalogConfig} 而不是
     * {@code Rescatalog.selectRescatalog} —— 后者读的是 {@code bdst_rescatalog_record}，
     * 且带 {@code bdst_catalog_type_rel} / {@code bdst_rescatalog_type} 两级 INNER JOIN，
     * 资料集未挂到目录节点时会被静默过滤。前者读 {@code bdst_rescatalog}、无目录树 JOIN，
     * 并已 LEFT JOIN 出 {@code database_type}，一次查询即可完成三项校验。
     *
     * 库类型判定不能用 {@code DatabaseType.fromType}：它是关键字包含匹配且
     * 兜底返回 MYSQL，{@code "neo4j"} / {@code "elasticsearch"} 会被误判成 MYSQL 而放行。
     * 这里复用执行器的 {@link CleanTaskExecutorComponent#isRelationalType(String)}，
     * 用原始字符串精确匹配，保证保存校验与执行校验口径完全一致。
     */
    private Map<String, Object> checkRescatalog(String rescatalogId, String role) {
        Map<String, Object> query = new HashMap<String, Object>();
        query.put("rescatalog_id", rescatalogId);
        query.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException(role + "资料集不存在：" + rescatalogId
                    + "（须为 bdst_rescatalog.rescatalog_id）");
        }
        Map<String, Object> rescatalog = list.get(0);
        if (str(rescatalog.get("target_connect_id")).isEmpty() || str(rescatalog.get("table_code")).isEmpty()) {
            throw new RuntimeException(role + "资料集[" + rescatalogId + "]未发布或未配置目标连接");
        }
        // database_type 由 selectRescatalogConfig 的 LEFT JOIN db_config_connect 直接带出，
        // 无需再查 Connention.getConfigById；取不到说明 target_connect_id 指向了不存在的连接。
        String databaseType = str(rescatalog.get("database_type")).trim().toLowerCase();
        if (databaseType.isEmpty()) {
            throw new RuntimeException(role + "资料集[" + rescatalogId + "]未配置有效的目标数据库连接");
        }
        if (!CleanTaskExecutorComponent.isRelationalType(databaseType)) {
            throw new RuntimeException(role + "库类型[" + databaseType
                    + "]暂不支持，本期清洗仅支持关系型数据库");
        }
        return rescatalog;
    }

    /**
     * 两端不能指向同一库的同一张物理表。
     *
     * 只校验「资料集 ID 不同」是不够的：两个不同资料集完全可能配了相同的
     * {@code target_connect_id} 与 {@code table_code}，那样会变成从自己读、再写回自己，
     * 数据翻倍且不可恢复。同库不同表是允许的（ODS 与 DW 同库分表是合理用法），
     * 因此只在连接与表名同时相同时才拦截。
     */
    private void checkNotSamePhysicalTable(Map<String, Object> source, Map<String, Object> target) {
        String sourceConnect = str(source.get("target_connect_id")).trim();
        String targetConnect = str(target.get("target_connect_id")).trim();
        String sourceTable = str(source.get("table_code")).trim();
        String targetTable = str(target.get("table_code")).trim();
        if (sourceConnect.equals(targetConnect) && sourceTable.equals(targetTable)) {
            throw new RuntimeException("源端与目标端指向同一库的同一张表[" + sourceTable
                    + "]，会导致自我读写、数据翻倍；请让两端落在不同库或不同表");
        }
    }

    private boolean existsTaskCode(String taskCode) {
        Map<String, Object> query = new HashMap<String, Object>();
        query.put("task_code", taskCode);
        query.put("dataId", "CleanTask.selectTask");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        return null != list && !list.isEmpty();
    }

    // ---------------- 工具 ----------------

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

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }

    /**
     * 规范化 upsert_keys：按逗号拆分、去空白、去重后拼回。
     */
    private String normalizeUpsertKeys(Object value) {
        String raw = str(value).trim();
        if (raw.isEmpty()) {
            return "";
        }
        List<String> keys = new ArrayList<String>();
        for (String part : raw.split(",")) {
            String key = part.trim();
            if (!key.isEmpty() && !keys.contains(key)) {
                keys.add(key);
            }
        }
        return String.join(",", keys);
    }

    /**
     * 读取资料集元数据字段编码（metadata_code），与执行器同口径。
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
}
