package com.sunsheen.hearken.hkbdst.gather;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 快速采集任务属性编辑：更新任务名称、增量配置、cron、业务系统、备注。
 * 未传入的字段保持原值；任务改名时同步资料集名称。
 * 不改动表结构（源表、目标物理表、字段映射均不变），结构调整请删除后重建。
 */
@Service("QuickGatherUpdateComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class QuickGatherUpdateComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "QuickGatherUpdateComponent", memo = "快速采集任务属性编辑", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "in_db_config_id", comment = "采集任务ID"),
            @ParamItem(type = "java.lang.String", name = "in_db_config_name", comment = "任务名称，不传保持原值"),
            @ParamItem(type = "java.lang.String", name = "gather_mode", comment = "采集方式 0全量清空表/1全量不清空表/2增量，不传保持原值"),
            @ParamItem(type = "java.lang.String", name = "incremental_field", comment = "增量更新字段，gather_mode=2时必填"),
            @ParamItem(type = "java.lang.String", name = "cron_expr", comment = "定时cron表达式，不传保持原值"),
            @ParamItem(type = "java.lang.String", name = "business_system_code", comment = "业务系统，不传保持原值"),
            @ParamItem(type = "java.lang.String", name = "memo", comment = "备注，不传保持原值")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "更新结果")})
    public Object run(Map param) {
        String inDbConfigId = str(param.get("in_db_config_id"));
        if (isBlank(inDbConfigId)) {
            throw new RuntimeException("参数 in_db_config_id 必传");
        }

        Map<String, Object> task = selectTask(inDbConfigId);
        if (task == null) {
            throw new RuntimeException("快速采集任务不存在：" + inDbConfigId);
        }

        // 未传入的字段沿用原值
        String taskName = str(param.get("in_db_config_name"));
        String gatherModeInput = str(param.get("gather_mode"));
        String incrementalField = str(param.get("incremental_field"));
        String cronExpr = str(param.get("cron_expr"));
        String businessSystemCode = str(param.get("business_system_code"));
        String memo = str(param.get("memo"));

        // 库中原采集方式（列 NOT NULL DEFAULT '1'，异常空值兜底为 1）
        String oldGatherMode = normalizeStoredGatherMode(str(task.get("gather_mode")));
        // 采集方式未传时沿用原值，传入时严格校验 0/1/2
        String gatherMode = isBlank(gatherModeInput) ? oldGatherMode : normalizeGatherMode(gatherModeInput);

        if (isBlank(taskName)) {
            taskName = str(task.get("in_db_config_name"));
        }
        if (isBlank(incrementalField)) {
            incrementalField = str(task.get("incremental_field"));
        }
        if (isBlank(cronExpr)) {
            cronExpr = str(task.get("cron_expr"));
        }
        if (isBlank(businessSystemCode)) {
            businessSystemCode = str(task.get("business_system_code"));
        }
        if (isBlank(memo)) {
            memo = str(task.get("memo"));
        }

        if (isBlank(taskName)) {
            throw new RuntimeException("参数 in_db_config_name 不能为空");
        }
        String incrementalFieldType = "";
        if ("2".equals(gatherMode)) {
            if (isBlank(incrementalField)) {
                throw new RuntimeException("gather_mode=2（增量）时参数 incremental_field 必传");
            }
            String sourceType = findSourceFieldType(inDbConfigId, incrementalField);
            if (sourceType == null) {
                throw new RuntimeException("增量更新字段[" + incrementalField + "]不在采集字段映射中");
            }
            if (!isComparableType(sourceType)) {
                throw new RuntimeException("增量字段[" + incrementalField + "]的类型[" + sourceType
                        + "]不支持增量比较，请选择日期/时间或数值类型字段");
            }
            incrementalFieldType = sourceType;
        }
        if (!cronExpr.isEmpty()) {
            // 兼容 Quartz 风格的 ?，非法表达式直接拒绝，避免定时执行时才发现问题
            CronExpression.parse(cronExpr.replace('?', '*'));
        }

        // 采集方式或增量字段发生变化的，重置既有水位，避免用旧水位过滤新字段
        String oldIncrementalField = str(task.get("incremental_field"));
        if (!gatherMode.equals(oldGatherMode) || !incrementalField.equalsIgnoreCase(oldIncrementalField)) {
            Map<String, Object> reset = new HashMap<>();
            reset.put("in_db_config_id", inDbConfigId);
            save(reset, "Bdst_base.reset_incremental_value");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        data.put("in_db_config_name", taskName);
        data.put("gather_mode", gatherMode);
        data.put("incremental_type", incrementalFieldType);
        data.put("incremental_field", incrementalField);
        data.put("cron_expr", cronExpr);
        data.put("business_system_code", businessSystemCode);
        data.put("memo", memo);
        save(data, "QuickGather.updateDbConfig");

        // 任务名同时是资料集名称，改名时同步
        if (!taskName.equals(str(task.get("in_db_config_name")))) {
            Map<String, Object> rescatalog = new HashMap<>();
            rescatalog.put("rescatalog_id", str(task.get("rescatalog_id")));
            rescatalog.put("rescatalog_name", taskName);
            save(rescatalog, "QuickGather.updateRescatalogName");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("in_db_config_id", inDbConfigId);
        result.put("in_db_config_name", taskName);
        result.put("gather_mode", gatherMode);
        result.put("incremental_type", incrementalFieldType);
        result.put("incremental_field", incrementalField);
        result.put("cron_expr", cronExpr);
        result.put("business_system_code", businessSystemCode);
        result.put("msg", "快速采集任务更新成功");
        return result;
    }

    /** 归一化库中读取的采集方式：仅 0/1/2 合法，异常值兜底为 1（全量不清空表） */
    private String normalizeStoredGatherMode(String storedMode) {
        return "0".equals(storedMode) || "1".equals(storedMode) || "2".equals(storedMode) ? storedMode : "1";
    }

    /** 归一化入参采集方式：仅允许 0/1/2，非法值直接报错 */
    private String normalizeGatherMode(String mode) {
        if ("0".equals(mode) || "1".equals(mode) || "2".equals(mode)) {
            return mode;
        }
        throw new RuntimeException("参数 gather_mode 仅支持 0(全量清空表) / 1(全量不清空表) / 2(增量)");
    }

    /**
     * 取增量字段在采集字段映射中的源字段类型（source_field_type）；
     * 字段不在映射中时返回 null（调用方据此报"不在采集字段映射中"）。
     */
    private String findSourceFieldType(String inDbConfigId, String field) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "StructuredGather.getfield");
        param.put("in_db_config_id", inDbConfigId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null) {
            return null;
        }
        for (Map<String, Object> item : list) {
            if (field.equalsIgnoreCase(str(item.get("source_field")))) {
                return str(item.get("source_field_type"));
            }
        }
        return null;
    }

    /** 增量字段类型是否可比较：日期/时间或数值类型 */
    private boolean isComparableType(String dataType) {
        if (isBlank(dataType)) {
            return false;
        }
        String type = dataType.toLowerCase();
        return type.contains("date") || type.contains("time")
                || type.contains("int") || type.contains("decimal") || type.contains("numeric")
                || type.contains("number") || type.contains("float") || type.contains("double")
                || type.contains("real") || type.contains("money") || type.contains("serial");
    }

    private Map<String, Object> selectTask(String inDbConfigId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "QuickGather.selectTaskById");
        param.put("in_db_config_id", inDbConfigId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private void save(Map<String, Object> data, String dataId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put("data", data);
        saveData.run(param);
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
