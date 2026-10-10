package com.sunsheen.hearken.hkbdst.dataimport;

import java.nio.file.Path;
import java.sql.Connection;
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
import com.sunsheen.hearken.hkbdst.common.db.ddl.DDLResult;
import com.sunsheen.hearken.hkbdst.common.db.ddl.JdialectsDDLGenerator;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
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

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;

/**
 * Excel 导入 · 提交接口。
 *
 * 请求：POST /data/ExcelImportSubmit.json（application/json）
 * {
 *   "file_id": "b1e0...c9.xlsx",                  // 解析接口返回的落盘文件标识（真实路径由后端解析）
 *   "file_name": "OA工时明细_20260910.xlsx",
 *   "file_size": 12345,
 *   "sheet_name": "Sheet1",                      // 导入的工作表名称
 *   "header_row": 1,                             // 表头行号，从 1 开始
 *   "table_code": "oa_project_wkly_task_est",    // 目标数据表（物理表名）
 *   "table_name": "OA工时信息资料集",              // 目标数据表中文名
 *   "table_source": "0",                         // 0 下拉选择 / 1 手动输入
 *   "rescatalog_id": "2093274981258821632",      // 关联资料集ID（目标表存在时按表带出，可空）
 *   "rescatalog_code": "OA_PROJECT_WKLY_TASK_EST",
 *   "rescatalog_name": "OA工时信息资料集",        // 关联资料集名称（未找到表时由用户手工输入）
 *   "rescatalog_type_id": "分类节点ID",
 *   "import_mode": "full",                       // full 全量覆盖 / incr 增量导入
 *   "target_connect_id": "",                     // 可选，留空按入口解析（「从 Excel 导入」固定系统 ODS 库）
 *   "data_count": 120,                           // 解析接口返回的数据行数
 *   "mapping": [ { "header": "日期", "field": "work_date", "type": "DATE", "length": "" } ]
 * }
 *
 * 本接口只做校验与记录落库（状态置为 10 进行中），随后把任务交给异步执行构件
 * （ExcelImportExecuteComponent），立即返回导入记录ID，前端据此刷新导入记录列表查看进度与结果。
 *
 * 目标库（target_connect_id）：空或具体的连接ID；「从 Excel 导入」手工输入表名时，
 * 目标库固定为系统 ODS 库（hearken.gather.ods.connect-id，与快速采集同一口径）——
 * 业务数据落 ODS 库，资料集 / 导入记录等平台元数据仍留在系统主库，两者不混；
 * ODS 库不可用时直接报错（不再退回系统主库，避免表建到错误的库后用户在 ODS 库里找不到）。
 *
 * 目标表处理：
 *   - table_source=0（资料集带入的绑定表）：目标表必须已存在，不存在时按统一提示
 *       {@link ImportRecordState#MSG_TABLE_MISSING} 让用户核对数据库表名称；
 *   - table_source=1（「从 Excel 导入」手工输入的表名）：目标库没有这张表时，按字段映射
 *       自动建表（create_table_flag=1）后再导入。建表复用平台建表生成器，与资料集发布 /
 *       快速采集同一套口径：自动追加主键列 <tableCode>_id，列注释取 Excel 表头；
 *       该主键列在导入执行阶段按行补 UUID；建表成功但导入记录落库失败时会删表补偿。
 *
 * 关联资料集自动创建（仅 table_source=1）：表建在 ODS 库后，库里还没有同名/同编码的资料集时
 * 一并创建（资料集记录 + 分类关系 + 已发布状态 + 字段元数据），让导入完的表在资料集列表 /
 * 数据查询里直接可用；已存在（含已绑定当前表）则不重复创建，只复用它的ID。
 * 资料集创建失败不阻断导入（表与数据已就绪），原因记日志并随提交结果返回。
 *
 * 关联资料集（页面「资料集名称/编码/分类」项，落入导入记录 rescatalog_*）：
 *   - table_source=0（资料集行带入）：资料集信息来自行数据，不做唯一性校验；
 *   - table_source=1（「从 Excel 导入」手工输入）：资料集名称/编码/分类由用户填写，
 *     提交前校验一个资料集只能对应一张表——若同名或同编码的资料集已绑定其他表则拒绝导入；
 *     未找到同名资料集时按名称/编码反查一次，查到就补齐 ID/编码/分类，查不到就只记名称（不影响导入）。
 *
 * 资料集分类回写（页面「资料集分类」项）：只要解析出了资料集与所选分类，就维护 bdst_catalog_type_rel
 * （平台存分类的唯一位置，资料集列表按它过滤并带出分类），让分类随「开始导入」同步到资料集列表，
 * 下次从列表行的「Excel 导入」打开弹框即可自动带出该分类；失败只记日志并随结果提示，不阻断导入。
 *
 * 表备注（table_remark）：页面已不采集，只在调用方显式传入时落库，不再按目标表注释兜底；
 * 自动建表也不再写表注释（列注释仍取 Excel 表头）。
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
        @ParamItem(type = "java.lang.String", name = "file_id", comment = "已落盘文件标识（解析接口返回，落盘文件名）"),
        @ParamItem(type = "java.lang.String", name = "file_name", comment = "原始文件名"),
        @ParamItem(type = "java.lang.Long", name = "file_size", comment = "文件大小（字节）"),
        @ParamItem(type = "java.lang.String", name = "sheet_name", comment = "导入的工作表名称"),
        @ParamItem(type = "java.lang.Integer", name = "header_row", comment = "表头行号，从 1 开始"),
        @ParamItem(type = "java.lang.String", name = "table_code", comment = "目标数据表（物理表名）"),
        @ParamItem(type = "java.lang.String", name = "table_name", comment = "目标数据表中文名"),
        @ParamItem(type = "java.lang.String", name = "table_remark", comment = "表备注（页面已不采集，可空，不再按目标表注释兜底）"),
        @ParamItem(type = "java.lang.String", name = "table_source", comment = "表来源：0 下拉选择 / 1 手动输入"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "关联资料集ID（表存在时按表带出）"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_code", comment = "关联资料集编码"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_name", comment = "关联资料集名称（未找到表时手工输入）"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_type_id", comment = "关联资料集分类节点ID"),
        @ParamItem(type = "java.lang.String", name = "import_mode", comment = "导入方式：full 全量覆盖 / incr 增量导入"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "目标库连接ID，留空时手工导入固定用系统 ODS 库"),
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
        String importMode = str(param.get("import_mode")).trim();
        if (importMode.isEmpty()) {
            importMode = ImportRecordState.MODE_FULL;
        }
        if (!ImportRecordState.MODE_FULL.equals(importMode) && !ImportRecordState.MODE_INCR.equals(importMode)) {
            throw new RuntimeException("导入方式不合法：" + importMode + "，仅支持 full / incr");
        }

        // 文件按标识解析：前端只回传 file_id，磁盘路径不下发也不回传（解析接口返回的同名标识）
        Path landedFile = storage.resolveLandedFileId(str(param.get("file_id")));

        // 2. 字段映射：先归一化，后续建表与字段校验都用它
        List<Map<String, Object>> mapping = normalizeMapping(param.get("mapping"));
        if (mapping.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空，请先在解析结果中完成字段映射");
        }

        // 3. 目标库与目标表：未显式指定目标库时按表名反查资料集绑定的连接（解析、校验、落库保持同一目标库口径）
        String connectId = str(param.get("target_connect_id")).trim();
        String tableSource = tableSource(param.get("table_source"));
        boolean manualTable = ImportRecordState.TABLE_SOURCE_MANUAL.equals(tableSource);

        // 3.1 资料集唯一性校验（仅「从 Excel 导入」手工输入场景）：
        //     一个资料集只能对应一张表。若同名/同编码的资料集已绑定其他表，则不允许再用该资料集导入新表。
        //     资料集行带入（table_source=0）时资料集与表的绑定关系已确定，无需校验。
        String rescatalogName = str(param.get("rescatalog_name")).trim();
        String rescatalogCode = str(param.get("rescatalog_code")).trim();
        if (manualTable) {
            String conflictTable = targetResolver.checkRescatalogTableConflict(
                    rescatalogName, rescatalogCode, tableCode);
            if (!conflictTable.isEmpty()) {
                throw new RuntimeException("资料集[" + (rescatalogName.isEmpty() ? rescatalogCode : rescatalogName)
                        + "]已绑定表[" + conflictTable + "]，一个资料集只能对应一张表，"
                        + "请修改资料集名称或使用已绑定表的「Excel 导入」入口");
            }
        }

        DataImportTargetResolver.Target target;
        Map<String, Object> tableDetail;
        boolean tableCreated = false;
        try {
            // 「从 Excel 导入」（手工输入表名）：目标库固定系统 ODS 库，与解析、执行阶段同一口径；
            // 资料集带入的绑定表仍按原规则解析（显式连接 / 按表名反查绑定库）
            target = manualTable
                    ? targetResolver.resolveForExcelImport(connectId, tableCode)
                    : targetResolver.resolveForTable(connectId, tableCode);
            tableDetail = targetResolver.loadTableDetail(target, tableCode);
        } catch (RuntimeException e) {
            if (!manualTable) {
                // 资料集带入的绑定表：不隐式建表，统一提示用户核对数据库表名称
                logger.warn("目标表[{}]不可用且为资料集绑定表，不做自动建表，按统一提示返回：{}", tableCode, e.getMessage());
                throw new RuntimeException(ImportRecordState.MSG_TABLE_MISSING, e);
            }
            // 「从 Excel 导入」手工输入的表名：目标库还没有这张表 → 按字段映射先建表，再向该表导入；
            // 建表库优先显式连接，否则固定系统 ODS 库（ODS 不可用时由 resolveOdsRequired 直接报错）
            target = targetResolver.resolveForExcelImportCreate(connectId, tableCode);
            // 表备注已不在页面采集：自动建表不再写表注释（列注释仍取 Excel 表头）
            tableCreated = createTable(target, tableCode, "", mapping);
            tableDetail = targetResolver.loadTableDetail(target, tableCode);
        }
        // 目标库的可读名称：提示文案里把「表建到了哪个库」说清楚，避免用户在一堆库里找不到新表
        String targetLabel = target.getPersistenceUnit().equalsIgnoreCase(targetResolver.getOdsConnectId())
                ? "系统 ODS 库[" + target.getPersistenceUnit() + "]"
                : "目标库[" + target.getPersistenceUnit() + "]";

        // 4. 字段映射校验：字段必须真实存在于目标表（刚自动建的表必然通过）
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

        // 5. 关联资料集（页面「关联资料集」项）：表存在时由表数据带出（前端已只读展示），
        //    未找到表时是用户手工输入的名称，这里按名称/编码反查一次，能查到就补齐 ID/编码/分类
        String rescatalogId = str(param.get("rescatalog_id")).trim();
        String rescatalogTypeId = str(param.get("rescatalog_type_id")).trim();
        if (rescatalogId.isEmpty() && !rescatalogName.isEmpty()) {
            Map<String, Object> rescatalogRow = targetResolver.loadRescatalogByName(rescatalogName);
            if (!rescatalogRow.isEmpty()) {
                rescatalogId = firstNonEmpty(rescatalogId, rescatalogRow.get("rescatalog_id"));
                rescatalogCode = firstNonEmpty(rescatalogCode, rescatalogRow.get("rescatalog_code"));
                rescatalogName = firstNonEmpty(rescatalogName, rescatalogRow.get("rescatalog_name"));
                rescatalogTypeId = firstNonEmpty(rescatalogTypeId, rescatalogRow.get("rescatalog_type_id"));
            }
        }

        // 6. 中文表名缺失时退回关联资料集名称 / 物理表名，避免列表出现空列；
        //    表备注页面已不采集：只在调用方显式传入时落库（不再按目标表注释兜底）
        String tableRemark = str(param.get("table_remark")).trim();
        String tableName = str(param.get("table_name")).trim();
        if (tableName.isEmpty()) {
            tableName = rescatalogName.isEmpty() ? tableCode : rescatalogName;
        }

        // 6.1 关联资料集自动创建（仅「从 Excel 导入」手工输入）：库里还没有这个资料集就一并创建，
        //     让新建的表在资料集列表 / 数据查询里直接可用；已存在则只复用它的ID，不重复创建。
        //     创建失败不阻断导入（表与数据已就绪），原因记日志并随提交结果返回。
        boolean rescatalogCreated = false;
        String rescatalogCreateError = "";
        if (manualTable) {
            try {
                Map<String, Object> ensured = ensureRescatalog(rescatalogCode, rescatalogName,
                        rescatalogTypeId, tableCode, tableName, target, mapping);
                rescatalogId = firstNonEmpty(rescatalogId, ensured.get("rescatalog_id"));
                rescatalogCreated = Boolean.TRUE.equals(ensured.get("created"));
            } catch (RuntimeException e) {
                rescatalogCreateError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                logger.error("自动创建关联资料集失败（导入继续）：资料集={}，表={}，原因={}",
                        rescatalogName.isEmpty() ? rescatalogCode : rescatalogName, tableCode, rescatalogCreateError);
            }
        }

        // 6.2 保存「资料集分类」：把弹框里选的分类回写到资料集的分类关系
        //     （bdst_catalog_type_rel，资料集列表就是按它过滤并带出分类的），
        //     这样点「开始导入」后列表立刻同步，下次从列表「Excel 导入」打开弹框即可自动带出。
        //     回写失败只记日志并随提交结果提示，不阻断导入（与自动创建资料集同一口径）。
        String rescatalogTypeSyncError = "";
        if (!rescatalogId.isEmpty() && !rescatalogTypeId.isEmpty()) {
            try {
                syncRescatalogType(rescatalogId, rescatalogTypeId);
            } catch (RuntimeException e) {
                rescatalogTypeSyncError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                logger.warn("回写资料集分类失败（导入继续）：资料集={}，分类={}，原因={}",
                        rescatalogId, rescatalogTypeId, rescatalogTypeSyncError);
            }
        }

        // 7. 落导入记录（状态：10 进行中，异步执行随即将接手）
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
        record.put("rescatalog_id", nullable(rescatalogId));
        record.put("rescatalog_code", nullable(rescatalogCode));
        record.put("rescatalog_name", nullable(rescatalogName));
        record.put("rescatalog_type_id", nullable(rescatalogTypeId));
        record.put("import_mode", importMode);
        record.put("table_source", tableSource);
        record.put("table_code", tableCode);
        record.put("table_name", tableName);
        record.put("table_remark", nullable(tableRemark));
        record.put("target_connect_id", target.getPersistenceUnit());
        record.put("create_table_flag", tableCreated ? ImportRecordState.CREATE_TABLE_YES : ImportRecordState.CREATE_TABLE_NO);
        // file_id 是前端可见的文件标识，file_path 只落库供异步执行阶段读取文件，不下发前端
        record.put("file_id", storage.landedFileId(landedFile));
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
        try {
            saveData.run(insertParam);
        } catch (RuntimeException e) {
            // 已经建好了表但导入记录没落库：删掉这张空表，避免留下没人管理的表
            dropCreatedTable(target, tableCode, tableCreated);
            throw e;
        }

        // 8. 交给异步执行构件，本接口立即返回
        importExecuteComponent.executeAsync(recordId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        result.put("import_state", ImportRecordState.RUNNING);
        result.put("file_name", fileName);
        result.put("table_code", tableCode);
        result.put("table_name", tableName);
        result.put("import_mode", importMode);
        result.put("mapping_count", mapping.size());
        result.put("create_table_flag", tableCreated ? ImportRecordState.CREATE_TABLE_YES : ImportRecordState.CREATE_TABLE_NO);
        result.put("target_connect_id", target.getPersistenceUnit());
        result.put("rescatalog_id", nullable(rescatalogId));
        result.put("rescatalog_created", rescatalogCreated ? "1" : "0");
        StringBuilder message = new StringBuilder();
        if (tableCreated) {
            message.append("目标表[").append(tableCode).append("]不存在，已在").append(targetLabel).append("新建该表");
        } else {
            message.append("已在").append(targetLabel).append("提交导入任务");
        }
        if (rescatalogCreated) {
            message.append("；已自动创建资料集[")
                    .append(rescatalogName.isEmpty() ? rescatalogCode : rescatalogName).append("]");
        } else if (!rescatalogCreateError.isEmpty()) {
            message.append("；资料集未自动创建：").append(rescatalogCreateError);
        }
        if (!rescatalogTypeSyncError.isEmpty()) {
            message.append("；资料集分类未保存：").append(rescatalogTypeSyncError);
        }
        message.append("；执行进度请在数据导入记录列表查看");
        result.put("msg", message.toString());
        logger.info("Excel 导入任务已提交：记录ID={}，文件={}，目标表={}，目标库={}，模式={}，映射列数={}，新建表={}，新建资料集={}",
                recordId, fileName, tableCode, target.getPersistenceUnit(), importMode, mapping.size(),
                tableCreated, rescatalogCreated);
        return result;
    }

    /**
     * 手工输入的表名在目标库不存在时，按字段映射建表。
     *
     * 复用平台建表生成器（JdialectsDDLGenerator，与资料集发布 / 快速采集同一套建表口径）：
     * 自动追加主键列 <tableCode>_id 作为主键（非空且是主键，因此导入执行阶段会按行补 UUID），
     * 列注释取 Excel 表头（MySQL 内联 COMMENT，其余库由方言生成 COMMENT 语句），
     * 这样建出来的表与平台其他入口建的表一致，后续再导入时表头也能按列注释对上；
     * 表注释（tableComment）页面已不再采集，调用方传空串时不写表注释。
     *
     * @return true 本次确实新建了表；false 表示并发情形下发现表已存在（直接继续导入）
     */
    private boolean createTable(DataImportTargetResolver.Target target, String tableCode, String tableComment,
                                List<Map<String, Object>> mapping) {
        // 生成器固定追加主键列 <tableCode>_id，映射里若已有同名列或字段名重复，建表语句必然失败，先给出可读提示
        String autoIdColumn = (tableCode + "_id").toLowerCase();
        Set<String> fields = new LinkedHashSet<>();
        for (Map<String, Object> item : mapping) {
            String field = str(item.get("field")).trim();
            if (autoIdColumn.equalsIgnoreCase(field)) {
                throw new RuntimeException("字段映射中包含自动主键列[" + tableCode + "_id]，无法自动建表，请改用其他字段名");
            }
            if (!fields.add(field.toLowerCase())) {
                throw new RuntimeException("字段映射中存在重复的表字段英文名称：" + field);
            }
        }

        List<Map<String, Object>> ddlFields = new ArrayList<>();
        for (Map<String, Object> item : mapping) {
            ddlFields.add(buildDdlField(item, target.getDatabaseType()));
        }

        try (Connection connection = target.getDataSource().getConnection()) {
            DDLResult ddl = JdialectsDDLGenerator.generate(tableCode, tableComment, ddlFields,
                    target.getDatabaseType(), connection);
            DatabaseUtil.executeBatch(connection, ddl.getAllSqls());
            logger.info("目标表[{}]不存在，已按字段映射自动建表：字段数={}，表备注={}",
                    tableCode, ddlFields.size(), tableComment);
            return true;
        } catch (Exception e) {
            // 并发建表等情形下“已存在”报错不代表导入不能继续：表可用就直接往下走
            if (targetResolver.tableExists(target, tableCode)) {
                logger.warn("新建目标表[{}]时发现表已存在（并发建表），直接继续导入：{}", tableCode, e.getMessage());
                return false;
            }
            throw new RuntimeException("新建目标表[" + tableCode + "]失败：" + e.getMessage(), e);
        }
    }

    /**
     * 映射行 → 建表生成器需要的字段描述。
     *
     * 类型取前端下拉值（VARCHAR / INT / BIGINT / DECIMAL / DATETIME / DATE / TEXT / BOOLEAN，未填时按 varchar），
     * 长度按方言归位：MySQL 分支按 "255" / "10,2" 原样透传，其余方言拆成精度 + 小数位；
     * 列注释取 Excel 表头（没有表头时退回字段英文名），便于导入后按注释识别字段含义。
     */
    private Map<String, Object> buildDdlField(Map<String, Object> item, DatabaseType dbType) {
        String field = str(item.get("field")).trim();
        String header = str(item.get("header")).trim();
        String type = str(item.get("type")).trim();
        if (type.isEmpty()) {
            type = "varchar";
        }
        String length = str(item.get("length")).trim().replaceAll("[^0-9,]", "");
        int comma = length.indexOf(',');
        if (!"decimal".equalsIgnoreCase(type) && comma >= 0) {
            // 非小数类型只保留整数部分，避免出现 VARCHAR(10,2) 这类非法长度
            length = length.substring(0, comma);
            comma = -1;
        }

        Map<String, Object> ddlField = new HashMap<>();
        ddlField.put("metadata_code", field);
        // 非 MySQL 方言的生成器按 name_item 取列名，与 metadata_code 保持一致
        ddlField.put("name_item", field);
        ddlField.put("data_type", type.toLowerCase());
        ddlField.put("data_length", dbType == DatabaseType.MYSQL || comma < 0
                ? length : length.substring(0, comma));
        ddlField.put("data_scale", comma < 0 ? "" : length.substring(comma + 1));
        // 列注释取 Excel 表头（没有表头时退回字段英文名），导入后能按注释识别字段含义
        ddlField.put("metadata_name", sanitizeComment(header.isEmpty() ? field : header));
        return ddlField;
    }

    /**
     * 注释文本无害化：建表生成器会把 DDL 按分号拆成多条语句执行，列注释里带分号会把建表语句截断；
     * 换行/制表符在单行 SQL 里也会把语句切坏，统一换成全角分号与空格。
     */
    private String sanitizeComment(String comment) {
        if (comment == null || comment.isEmpty()) {
            return "";
        }
        return comment.replace(";", "；").replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    /** 取第一个非空值：按反查结果补齐关联资料集信息时，避免把已有的值覆盖成空 */
    private String firstNonEmpty(String current, Object value) {
        if (current != null && !current.isEmpty()) {
            return current;
        }
        return str(value).trim();
    }

    /**
     * 回写资料集分类：把弹框里的「资料集分类」存到平台既有的分类关系表 bdst_catalog_type_rel。
     *
     * <p>资料集分类并没有独立字段（bdst_rescatalog_record 上没有 rescatalog_type_id 列），
     * 平台从新增 / 修改资料集开始就统一存在 bdst_catalog_type_rel 里，资料集列表的 SQL
     * （Rescatalog.selectRescatalog）也是内连接这张表才查得到行、带得出分类，
     * 所以不需要给资料集表加列，直接维护这份关系即可让列表与左侧分类树同步。
     *
     * <p>口径与平台「修改资料集」（UpdateRescatalogComponent）一致：先删后插。
     * 所选分类已经在关系里时什么都不做，避免误删资料集可能挂的其它分类。
     *
     * @param rescatalogId     资料集ID
     * @param rescatalogTypeId 所选分类节点ID（两者为空时调用方已跳过）
     */
    private void syncRescatalogType(String rescatalogId, String rescatalogTypeId) {
        List<String> currentTypeIds = targetResolver.loadRescatalogTypeIds(rescatalogId);
        if (currentTypeIds.contains(rescatalogTypeId)) {
            // 已经挂在所选分类下（资料集行带入的场景基本都是这种）：不动关系
            return;
        }
        Map<String, Object> deleteParam = new HashMap<>();
        deleteParam.put("rescatalog_record_id", rescatalogId);
        save(ImportRecordState.ID_DELETE_RESCATALOG_TYPE, deleteParam);

        Map<String, Object> typeRel = new HashMap<>();
        typeRel.put("id", rescatalogTypeId);
        typeRel.put("rescatalog_record_id", rescatalogId);
        save(ImportRecordState.ID_INSERT_RESCATALOG_TYPE, typeRel);
        logger.info("已回写资料集分类：资料集={}，分类={}（原分类={}）",
                rescatalogId, rescatalogTypeId, currentTypeIds);
    }

    /** 建表成功但导入记录没落库时的补偿：删掉刚建的空表，避免留下没有导入记录的表 */
    private void dropCreatedTable(DataImportTargetResolver.Target target, String tableCode, boolean tableCreated) {
        if (!tableCreated) {
            return;
        }
        try (Connection connection = target.getDataSource().getConnection()) {
            DatabaseUtil.dropTable(connection, tableCode, target.getDatabaseType());
            logger.warn("导入记录落库失败，已删除本次新建的目标表[{}]", tableCode);
        } catch (Exception e) {
            logger.error("导入记录落库失败后删除新建表[{}]异常：{}", tableCode, e.getMessage());
        }
    }

    /**
     * 「从 Excel 导入」自动创建关联资料集。
     *
     * 先按名称/编码查重（同名/同编码但绑定到其他表的情况已在提交入口拦下）：
     *   - 已存在 → 不重复创建，只把已有资料集ID回给调用方；
     *   - 不存在 → 依次落：资料集记录（bdst_rescatalog_record）→ 分类关系（bdst_catalog_type_rel）→
     *     已发布状态（rescatalog_state=20）→ 字段元数据（bdst_metadata）与资料集-元数据关系
     *     （bdst_catalog_metadata_rel）。
     *
     * 口径与「新增资料集」页面（InsertRescatalogComponent）及快速采集的「反向创建资料集」一致，
     * 保证导入完的资料集在资料集列表、数据查询与字段展示里都能直接使用，
     * 而不需要用户再手工建一遍资料集。
     *
     * @return {rescatalog_id, created}
     */
    private Map<String, Object> ensureRescatalog(String rescatalogCode, String rescatalogName,
            String rescatalogTypeId, String tableCode, String tableName,
            DataImportTargetResolver.Target target, List<Map<String, Object>> mapping) {
        Map<String, Object> result = new LinkedHashMap<>();
        String displayName = rescatalogName.isEmpty() ? rescatalogCode : rescatalogName;

        Map<String, Object> existing = targetResolver.loadRescatalogByNameOrCode(rescatalogName, rescatalogCode);
        if (!existing.isEmpty()) {
            String existedId = str(existing.get("rescatalog_record_id")).trim();
            logger.info("资料集[{}]已存在（ID={}，绑定表={}），本次不重复创建",
                    displayName, existedId, existing.get("table_code"));
            result.put("rescatalog_id", existedId);
            result.put("created", false);
            return result;
        }

        String newId = IdUtil.getSnowflakeNextIdStr();
        if (!rescatalogCode.isEmpty() && !rescatalogCode.equalsIgnoreCase(tableCode)) {
            // 新增资料集的映射用资料集编码作为物理表名（table_code = :rescatalog_code），
            // 两者不一致时资料集会指向另一张表，这里只提醒：页面「资料集编码」本就跟随表名联动
            logger.warn("资料集编码[{}]与目标表[{}]不一致，资料集的物理表名将按资料集编码落库",
                    rescatalogCode, tableCode);
        }
        // 1. 资料集记录：编码（页面与表名联动）即物理表名，数据表中文名一并落库
        Map<String, Object> data = new HashMap<>();
        data.put("rescatalog_record_id", newId);
        data.put("rescatalog_code", rescatalogCode.isEmpty() ? tableCode : rescatalogCode);
        data.put("rescatalog_name", rescatalogName.isEmpty() ? tableName : rescatalogName);
        data.put("memo", "Excel 导入自动创建");
        data.put("source_connect_id", "");
        data.put("target_connect_id", target.getPersistenceUnit());
        data.put("createtable", "1");
        save(ImportRecordState.ID_INSERT_RESCATALOG, data);

        // 2. 分类关系：资料集必须挂在分类节点下，资料集列表（内连接 bdst_catalog_type_rel）才查得到
        if (!rescatalogTypeId.isEmpty()) {
            Map<String, Object> typeRel = new HashMap<>();
            typeRel.put("id", rescatalogTypeId);
            typeRel.put("rescatalog_record_id", newId);
            save(ImportRecordState.ID_INSERT_RESCATALOG_TYPE, typeRel);
        } else {
            logger.warn("资料集[{}]未传分类节点，将无法在资料集列表中按分类查到", newId);
        }

        // 3. 置为已发布：与快速采集「创建即发布」口径一致，只读取已发布资料集的链路（数据查询 / 推送）才能用
        Map<String, Object> publish = new HashMap<>();
        publish.put("rescatalog_record_id", newId);
        save(ImportRecordState.ID_PUBLISH_RESCATALOG, publish);

        // 4. 字段元数据：字段编码/类型/长度取 Excel 字段映射，注释取 Excel 表头
        List<Map<String, Object>> metadataList = new ArrayList<>();
        List<Map<String, Object>> metadataRelList = new ArrayList<>();
        int seq = 1;
        for (Map<String, Object> item : mapping) {
            String field = str(item.get("field")).trim();
            if (field.isEmpty()) {
                continue;
            }
            String header = str(item.get("header")).trim();
            String metadataName = header.isEmpty() ? field : header;
            String fieldType = str(item.get("type")).trim().toLowerCase();
            // 长度 "255" / "10,2"：整数部分落 data_length，小数位落 data_scale（空值不写，避免 '' 进 NUMBER 列）
            String length = str(item.get("length")).trim();
            int comma = length.indexOf(',');
            Object dataLength = length.isEmpty() ? null : number(comma < 0 ? length : length.substring(0, comma));
            String scaleText = comma < 0 ? "" : length.substring(comma + 1).trim();
            Object dataScale = scaleText.isEmpty() ? null : number(scaleText);
            String metadataId = IdUtil.getSnowflakeNextIdStr();

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("metadata_id", metadataId);
            metadata.put("metadata_code", field);
            metadata.put("metadata_name", metadataName);
            metadata.put("metadata_name_en", field);
            metadata.put("name_item", field);
            metadata.put("metadata_type", fieldType);
            metadata.put("data_type", fieldType);
            metadata.put("data_length", dataLength);
            metadata.put("data_scale", dataScale);
            metadata.put("metadata_seq", seq);
            metadata.put("metadata_memo", metadataName);
            metadata.put("source_table", tableCode);
            metadata.put("source_system", "");
            metadataList.add(metadata);

            Map<String, Object> rel = new HashMap<>();
            rel.put("rescatalog_id", newId);
            rel.put("metadata_id", metadataId);
            rel.put("metadata_seq", seq);
            rel.put("data_type", fieldType);
            rel.put("data_length", dataLength);
            rel.put("memo", metadataName);
            metadataRelList.add(rel);
            seq++;
        }
        if (!metadataList.isEmpty()) {
            save(ImportRecordState.ID_INSERT_METADATA, metadataList);
            save(ImportRecordState.ID_INSERT_METADATA_REL, metadataRelList);
        }
        logger.info("已自动创建资料集[{}]：资料集ID={}，分类={}，目标库={}，字段数={}",
                displayName, newId, rescatalogTypeId, target.getPersistenceUnit(), metadataList.size());
        result.put("rescatalog_id", newId);
        result.put("created", true);
        return result;
    }

    /** 数字字符串转数字（列长度/小数位落库用），非法或空时按空处理 */
    private Object number(String value) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 保存数据（单条 Map 或 List<Map>）：dataId 指向平台数据映射 */
    private void save(String dataId, Object data) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put("data", data);
        saveData.run(param);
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
