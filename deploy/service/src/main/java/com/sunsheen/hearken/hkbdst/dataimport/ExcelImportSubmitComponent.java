package com.sunsheen.hearken.hkbdst.dataimport;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportStorage;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportTargetResolver;
import com.sunsheen.hearken.hkbdst.dataimport.util.ImportRecordState;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.hutool.json.JSONUtil;

/**
 * Excel 导入 · 提交接口。
 *
 * <p>请求：POST /data/ExcelImportSubmit.json（application/json）
 * <pre>
 * {
 *   "file_path": "/app/data/hkbdst2026/dataimport/xxx.xlsx",  // 解析接口返回的落盘路径
 *   "file_name": "OA工时明细_20260910.xlsx",
 *   "file_size": 12345,
 *   "sheet_name": "Sheet1",                      // 导入的工作表名称
 *   "header_row": 1,                             // 表头行号，从 1 开始
 *   "table_code": "oa_project_wkly_task_est",    // 目标数据表（物理表名）
 *   "table_name": "OA工时信息资料集",              // 目标数据表中文名
 *   "table_remark": "OA每日工时填报明细表",
 *   "table_source": "0",                         // 0 下拉选择 / 1 手动输入
 *   "rescatalog_id": "2093274981258821632",      // 资料集ID（页面选中行带出，可空）
 *   "rescatalog_code": "OA_PROJECT_WKLY_TASK_EST",
 *   "rescatalog_name": "OA工时信息资料集",
 *   "rescatalog_type_id": "分类节点ID",
 *   "import_mode": "full",                       // full 全量覆盖 / incr 增量导入
 *   "target_connect_id": "",                     // 可选，默认系统主库
 *   "data_count": 120,                           // 解析接口返回的数据行数
 *   "mapping": [ { "header": "日期", "field": "work_date", "type": "DATE", "length": "" } ]
 * }
 * </pre>
 *
 * <p>本接口只做校验与记录落库（状态置为 10 进行中），随后把任务交给异步执行构件
 * （ExcelImportExecuteComponent），立即返回导入记录ID，前端据此刷新导入记录列表查看进度与结果。
 */
@Service("ExcelImportSubmitComponent")
@BixComponentPackage(dirname = "hkbdst/dataimport", type = "SYSTEM")
public class ExcelImportSubmitComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(ExcelImportSubmitComponent.class);

    /** 表名与字段名的安全校验：只允许字母/数字/下划线，杜绝 SQL 注入 */
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    @Autowired
    private DataImportStorage storage;

    @Autowired
    private DataImportTargetResolver targetResolver;

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Autowired
    @Qualifier("ExcelImportExecuteComponent")
    private ExcelImportExecuteComponent importExecuteComponent;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "ExcelImportSubmitComponent", memo = "Excel 导入提交：校验映射并异步执行入库", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "file_path", comment = "已落盘文件路径（解析接口返回）"),
        @ParamItem(type = "java.lang.String", name = "file_name", comment = "原始文件名"),
        @ParamItem(type = "java.lang.Long", name = "file_size", comment = "文件大小（字节）"),
        @ParamItem(type = "java.lang.String", name = "sheet_name", comment = "导入的工作表名称"),
        @ParamItem(type = "java.lang.Integer", name = "header_row", comment = "表头行号，从 1 开始"),
        @ParamItem(type = "java.lang.String", name = "table_code", comment = "目标数据表（物理表名）"),
        @ParamItem(type = "java.lang.String", name = "table_name", comment = "目标数据表中文名"),
        @ParamItem(type = "java.lang.String", name = "table_remark", comment = "表备注"),
        @ParamItem(type = "java.lang.String", name = "table_source", comment = "表来源：0 下拉选择 / 1 手动输入"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_code", comment = "资料集编码"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_name", comment = "资料集名称"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_type_id", comment = "资料集分类节点ID"),
        @ParamItem(type = "java.lang.String", name = "import_mode", comment = "导入方式：full 全量覆盖 / incr 增量导入"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "目标库连接ID，默认系统主库"),
        @ParamItem(type = "java.lang.Integer", name = "data_count", comment = "文件数据行数（解析接口返回）"),
        @ParamItem(type = "java.util.List", name = "mapping", comment = "字段映射：Excel 表头 -> 表字段")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "提交结果：data_import_record_id / import_state / msg")
    })
    public Object run(Map param) {
        // 1. 参数校验
        String tableCode = str(param.get("table_code")).trim();
        if (tableCode.isEmpty()) {
            throw new RuntimeException("参数 table_code 必传（目标数据表物理表名）");
        }
        if (!IDENTIFIER.matcher(tableCode).matches()) {
            throw new RuntimeException("表名不合法：" + tableCode + "（只允许字母/数字/下划线，且不能以数字开头）");
        }
        String createTableFlag = str(param.get("create_table_flag")).trim();
        if (ImportRecordState.CREATE_TABLE_YES.equals(createTableFlag)) {
            throw new RuntimeException("暂不支持「目标表不存在时自动建表」，请先在目标库创建目标表后再导入");
        }
        String importMode = str(param.get("import_mode")).trim();
        if (importMode.isEmpty()) {
            importMode = ImportRecordState.MODE_FULL;
        }
        if (!ImportRecordState.MODE_FULL.equals(importMode) && !ImportRecordState.MODE_INCR.equals(importMode)) {
            throw new RuntimeException("导入方式不合法：" + importMode + "，仅支持 full / incr");
        }

        Path landedFile = storage.resolveLandedFile(str(param.get("file_path")));

        String connectId = str(param.get("target_connect_id")).trim();
        // 未指定目标库时按表名反查资料集绑定的连接（解析、校验、落库保持同一目标库口径）
        DataImportTargetResolver.Target target = targetResolver.resolveForTable(connectId, tableCode);

        // 2. 字段映射校验：至少一列，且字段必须真实存在于目标表
        List<Map<String, Object>> mapping = normalizeMapping(param.get("mapping"));
        if (mapping.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空，请先在解析结果中完成字段映射");
        }
        Map<String, Object> tableDetail = targetResolver.loadTableDetail(target, tableCode);
        List<String> columnNames = targetResolver.columnNames(tableDetail);
        Set<String> unknown = new LinkedHashSet<>();
        for (Map<String, Object> item : mapping) {
            String field = str(item.get("field")).trim();
            if (!columnNames.contains(field.toLowerCase())) {
                unknown.add(field);
            }
        }
        if (!unknown.isEmpty()) {
            throw new RuntimeException("以下字段在目标表[" + tableCode + "]中不存在，请修正字段映射："
                    + String.join("、", unknown));
        }

        // 3. 表备注缺失时按目标表注释补齐；中文表名缺失时退回表备注/物理表名，避免列表出现空列
        String tableRemark = str(param.get("table_remark")).trim();
        if (tableRemark.isEmpty()) {
            tableRemark = str(tableDetail.get("tableComment")).trim();
        }
        String tableName = str(param.get("table_name")).trim();
        if (tableName.isEmpty()) {
            tableName = tableRemark.isEmpty() ? tableCode : tableRemark;
        }

        // 4. 落导入记录（状态：10 进行中，异步执行随即将接手）
        int headerRow = intValue(param.get("header_row"), 1);
        if (headerRow < 1) {
            headerRow = 1;
        }
        String fileName = str(param.get("file_name")).trim();
        if (fileName.isEmpty()) {
            fileName = landedFile.getFileName().toString();
        }
        String recordId = UUID.randomUUID().toString().replace("-", "");
        SysUser user = currentUser();

        Map<String, Object> record = new HashMap<>();
        record.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        record.put("rescatalog_id", nullable(param.get("rescatalog_id")));
        record.put("rescatalog_code", nullable(param.get("rescatalog_code")));
        record.put("rescatalog_name", nullable(param.get("rescatalog_name")));
        record.put("rescatalog_type_id", nullable(param.get("rescatalog_type_id")));
        record.put("import_mode", importMode);
        record.put("table_source", tableSource(param.get("table_source")));
        record.put("table_code", tableCode);
        record.put("table_name", tableName);
        record.put("table_remark", tableRemark);
        record.put("target_connect_id", target.getPersistenceUnit());
        record.put("create_table_flag", ImportRecordState.CREATE_TABLE_NO);
        record.put("file_name", fileName);
        record.put("file_path", landedFile.toString());
        record.put("file_size", longValue(param.get("file_size"), sizeOf(landedFile)));
        record.put("sheet_name", nullable(param.get("sheet_name")));
        record.put("header_row", headerRow);
        record.put("data_count", intValue(param.get("data_count"), 0));
        record.put("field_mapping", JSONUtil.toJsonStr(mapping));
        record.put("import_state", ImportRecordState.RUNNING);
        record.put("created_user_id", user == null ? null : user.getAccount());
        record.put("created_user_name", user == null ? null : user.getName());

        Map<String, Object> insertParam = new HashMap<>();
        insertParam.put("dataId", ImportRecordState.ID_INSERT_RECORD);
        insertParam.put("data", record);
        saveData.run(insertParam);

        // 5. 交给异步执行构件，本接口立即返回
        importExecuteComponent.executeAsync(recordId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        result.put("import_state", ImportRecordState.RUNNING);
        result.put("file_name", fileName);
        result.put("table_code", tableCode);
        result.put("table_name", tableName);
        result.put("import_mode", importMode);
        result.put("mapping_count", mapping.size());
        result.put("msg", "导入任务已提交，执行进度请在数据导入记录列表查看");
        logger.info("Excel 导入任务已提交：记录ID={}，文件={}，目标表={}，模式={}，映射列数={}",
                recordId, fileName, tableCode, importMode, mapping.size());
        return result;
    }

    /** 归一化字段映射，过滤空行 */
    private List<Map<String, Object>> normalizeMapping(Object raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (!(raw instanceof List)) {
            return result;
        }
        for (Object item : (List<?>) raw) {
            if (!(item instanceof Map)) {
                continue;
            }
            Map<?, ?> map = (Map<?, ?>) item;
            String header = str(map.get("header")).trim();
            String field = str(map.get("field")).trim();
            if (header.isEmpty() && field.isEmpty()) {
                continue;
            }
            if (field.isEmpty()) {
                throw new RuntimeException("字段映射中存在未填写表字段英文名称的行：Excel 表头[" + header + "]");
            }
            if (!IDENTIFIER.matcher(field).matches()) {
                throw new RuntimeException("字段英文名称不合法：" + field + "（只允许字母/数字/下划线，且不能以数字开头）");
            }
            Map<String, Object> normalized = new LinkedHashMap<>();
            normalized.put("header", header);
            normalized.put("field", field);
            normalized.put("type", str(map.get("type")).trim());
            normalized.put("length", str(map.get("length")).trim());
            result.add(normalized);
        }
        return result;
    }

    /** 表来源：默认按下拉选择记录，传入 1 记为手动输入 */
    private String tableSource(Object value) {
        return ImportRecordState.TABLE_SOURCE_MANUAL.equals(str(value).trim())
                ? ImportRecordState.TABLE_SOURCE_MANUAL : ImportRecordState.TABLE_SOURCE_SELECT;
    }

    private SysUser currentUser() {
        try {
            return ServiceContexts.getSystemAdapter().getCurrentUser();
        } catch (Exception e) {
            return null;
        }
    }

    private long sizeOf(Path path) {
        try {
            return java.nio.file.Files.size(path);
        } catch (Exception e) {
            return 0L;
        }
    }

    /** 空字符串统一按 null 落库，避免列表出现空串 */
    private String nullable(Object value) {
        String text = str(value).trim();
        return text.isEmpty() ? null : text;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private int intValue(Object value, int defaultValue) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return value == null ? defaultValue : Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private long longValue(Object value, long defaultValue) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return value == null ? defaultValue : Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
