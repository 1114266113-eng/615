package com.sunsheen.hearken.hkbdst.dataimport;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportStorage;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportTargetResolver;
import com.sunsheen.hearken.hkbdst.dataimport.util.ExcelSheetReader;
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

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * Excel 导入 · 异步执行构件。
 *
 * 职责：按导入记录读取落盘文件 → 依据字段映射生成 INSERT → 分批写入目标表 →
 * 统计成功/失败数量并把失败行写入失败明细表 → 回写导入记录终态。
 *
 * 接口：POST /data/ExcelImportExecute.json {@code {"data_import_record_id":"xxx"}}
 * 用于把「已提交但未跑完/需要重跑」的记录再次异步执行（例如服务重启导致中断）。
 *
 * 写入策略：
 *   - full 全量覆盖：先 TRUNCATE 目标表（失败回退 DELETE FROM）
 *   - incr 增量导入：仅追加
 *   - 分批 500 行提交；某一批失败时回滚该批并逐行重试，从而定位到具体失败行，
 *       失败原因与原始行数据写入失败明细表，保证「部分成功」不会被整批吞掉
 *   - 目标表带平台自动主键列 <tableCode>_id（平台建表生成器追加，非空主键）且映射里没有该字段时，
 *       按行补 32 位 UUID，避免自动建表后导入因主键为空整批失败
 *
 * 状态码（bdst_data_import_record.import_state）：10 进行中 / 20 全部成功 /
 * 30 部分失败 / 40 失败；耗时按秒写入 duration_time。
 */
@Service("ExcelImportExecuteComponent")
@BixComponentPackage(dirname = "hkbdst/dataimport", type = "SYSTEM")
public class ExcelImportExecuteComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(ExcelImportExecuteComponent.class);

    @Autowired
    private DataImportStorage storage;

    @Autowired
    private DataImportTargetResolver targetResolver;

    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "ExcelImportExecuteComponent", memo = "Excel 导入异步执行：分批入库并记录失败明细", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "data_import_record_id", comment = "导入记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "提交结果")
    })
    public Object run(Map param) {
        Object rawRecordId = param.get(ImportRecordState.FIELD_RECORD_ID);
        if (rawRecordId == null) {
            // 兼容旧参数名
            rawRecordId = param.get("import_record_id");
        }
        String recordId = str(rawRecordId).trim();
        if (recordId.isEmpty()) {
            throw new RuntimeException("参数 data_import_record_id 必传");
        }
        executeAsync(recordId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        result.put("msg", "导入任务已提交异步执行");
        return result;
    }

    /** 提交异步执行（提交接口与重跑接口共用） */
    public void executeAsync(String recordId) {
        taskExecutor.execute(() -> {
            try {
                execute(recordId);
            } catch (Exception e) {
                logger.error("Excel 导入异步执行异常，记录ID={}", recordId, e);
            }
        });
    }

    /**
     * 同步执行一次导入（异步任务体）。
     *
     * @return 执行摘要
     */
    public Map<String, Object> execute(String recordId) {
        long startMillis = System.currentTimeMillis();
        Map<String, Object> record = loadRecord(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在：" + recordId);
        }

        String tableCode = str(record.get("table_code")).trim();
        if (tableCode.isEmpty()) {
            throw new RuntimeException("导入记录[" + recordId + "]未配置目标数据表（table_code）");
        }
        String importMode = str(record.get("import_mode")).trim();
        String mappingJson = str(record.get("field_mapping"));
        String fileName = str(record.get("file_name"));
        String sheetName = str(record.get("sheet_name"));
        int headerRow = intValue(record.get("header_row"), 1);
        if (headerRow < 1) {
            headerRow = 1;
        }

        long total = 0L;
        long success = 0L;
        long fail = 0L;
        try {
            // 1. 读取文件（按工作表名称定位，解析阶段已把名称落库）
            Path file = storage.resolveLandedFile(str(record.get("file_path")));
            ExcelSheetReader.SheetResult sheet = ExcelSheetReader.readBySheetName(file, sheetName);
            List<List<String>> rows = sheet.getRows();
            if (rows == null || rows.size() < headerRow) {
                throw new RuntimeException("文件中没有第 " + headerRow + " 行表头，无法执行导入");
            }
            List<String> headerCells = rows.get(headerRow - 1);
            List<Map<String, String>> mapping = parseMapping(mappingJson);

            // 3. 把映射中的 Excel 表头解析成列下标
            List<ColumnBinding> bindings = resolveBindings(mapping, headerCells);
            List<List<String>> dataRows = new ArrayList<>();
            for (int i = headerRow; i < rows.size(); i++) {
                List<String> row = rows.get(i);
                if (isBlankRow(row)) {
                    continue;
                }
                dataRows.add(row);
            }
            total = dataRows.size();

            // 2. 置为进行中并记录数据量，便于列表展示进度
            saveRecordStart(recordId, total);

            // 4. 目标库与目标表校验
            // 记录里的目标库可能已失效（绑定关系变更/连接被删/驱动包丢失），按表名重新解析并回写修正值；
            // 「从 Excel 导入」手工输入的表固定 ODS 库（与提交、解析同一口径），不允许重解析回退系统主库
            String recordedConnectId = str(record.get(ImportRecordState.FIELD_TARGET_CONNECT_ID)).trim();
            boolean manualTable = ImportRecordState.TABLE_SOURCE_MANUAL
                    .equals(str(record.get("table_source")).trim());
            DataImportTargetResolver.Target target = manualTable
                    ? targetResolver.resolveForExcelImport(recordedConnectId, tableCode)
                    : targetResolver.resolveForRecord(recordedConnectId, tableCode);
            if (!recordedConnectId.isEmpty()
                    && !recordedConnectId.equalsIgnoreCase(target.getPersistenceUnit())) {
                saveRecordTargetConnect(recordId, target.getPersistenceUnit());
            }
            Map<String, Object> tableDetail = targetResolver.loadTableDetail(target, tableCode);
            List<String> columnNames = targetResolver.columnNames(tableDetail);
            Set<String> unknown = new LinkedHashSet<>();
            for (ColumnBinding binding : bindings) {
                if (!columnNames.contains(binding.field.toLowerCase())) {
                    unknown.add(binding.field);
                }
            }
            if (!unknown.isEmpty()) {
                throw new RuntimeException("以下字段在目标表[" + tableCode + "]中不存在：" + String.join("、", unknown));
            }
            // 目标表若带平台自动主键列 <tableCode>_id（且映射里没有它），按行补 UUID，见 addGeneratedPrimaryKey
            addGeneratedPrimaryKey(bindings, tableCode, columnNames);

            if (total == 0) {
                saveRecordFinish(recordId, ImportRecordState.SUCCESS, 0L, 0L, 0L,
                        "文件中没有可导入的数据行", startMillis);
                logger.info("Excel 导入完成（无数据行）：记录ID={}，文件={}", recordId, fileName);
                return summary(recordId, tableCode, 0L, 0L, 0L, startMillis);
            }

            // 5. 全量覆盖先清空目标表
            List<String> fields = new ArrayList<>();
            for (ColumnBinding binding : bindings) {
                fields.add(binding.field);
            }
            String insertSql = DatabaseDialect.generateInsertSql(tableCode, fields, target.getDatabaseType());

            try (Connection connection = target.getDataSource().getConnection()) {
                if (ImportRecordState.MODE_FULL.equals(importMode)) {
                    truncateTable(connection, tableCode, target);
                }
                connection.setAutoCommit(false);
                WriteResult writeResult = writeRows(connection, insertSql, bindings, dataRows, headerRow, recordId, record);
                success = writeResult.success;
                fail = writeResult.fail;
                connection.commit();
            }

            // 6. 回写终态：30 部分失败 / 20 全部成功 / 40 全部失败
            if (success == 0 && fail > 0) {
                saveRecordFail(recordId, total, success, fail, "全部数据行导入失败，失败原因见导入失败明细", startMillis);
            } else {
                saveRecordFinish(recordId, fail > 0 ? ImportRecordState.PARTIAL : ImportRecordState.SUCCESS,
                        total, success, fail,
                        fail > 0 ? "存在导入失败的数据行，详见导入失败明细" : null, startMillis);
            }
            logger.info("Excel 导入完成：记录ID={}，文件={}，目标表={}，总行数={}，成功={}，失败={}",
                    recordId, fileName, tableCode, total, success, fail);
            return summary(recordId, tableCode, total, success, fail, startMillis);
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            logger.error("Excel 导入失败：记录ID={}，文件={}", recordId, fileName, e);
            saveRecordFail(recordId, total, success, fail, truncateMessage(message), startMillis);
            throw e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(message, e);
        }
    }

    /**
     * 分批写入。
     * 批内出现失败时回滚该批并逐行重试，从而拿到具体失败行与失败原因（写入失败明细表）。
     */
    private WriteResult writeRows(Connection connection, String insertSql, List<ColumnBinding> bindings,
                                  List<List<String>> dataRows, int headerRow, String recordId,
                                  Map<String, Object> record) {
        WriteResult result = new WriteResult();
        long rowNo = headerRow;
        int errorRecorded = 0;
        List<List<String>> chunk = new ArrayList<>(ImportRecordState.BATCH_SIZE);
        List<Long> chunkRowNos = new ArrayList<>(ImportRecordState.BATCH_SIZE);

        for (List<String> row : dataRows) {
            rowNo++;
            chunk.add(row);
            chunkRowNos.add(rowNo);
            if (chunk.size() >= ImportRecordState.BATCH_SIZE) {
                errorRecorded = flushChunk(connection, insertSql, bindings, chunk, chunkRowNos, recordId, record,
                        result, errorRecorded);
                chunk = new ArrayList<>(ImportRecordState.BATCH_SIZE);
                chunkRowNos = new ArrayList<>(ImportRecordState.BATCH_SIZE);
            }
        }
        if (!chunk.isEmpty()) {
            flushChunk(connection, insertSql, bindings, chunk, chunkRowNos, recordId, record, result, errorRecorded);
        }
        return result;
    }

    private int flushChunk(Connection connection, String insertSql, List<ColumnBinding> bindings,
                           List<List<String>> chunk, List<Long> rowNos, String recordId,
                           Map<String, Object> record, WriteResult result, int errorRecorded) {
        boolean batchOk = false;
        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
            for (List<String> row : chunk) {
                bindRow(statement, bindings, row);
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
            result.success += chunk.size();
            batchOk = true;
        } catch (SQLException e) {
            logger.warn("批量写入失败，回退为逐行写入以定位失败行：{}", e.getMessage());
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                logger.error("回滚失败批次异常", rollbackError);
            }
        }
        if (batchOk) {
            return errorRecorded;
        }
        for (int i = 0; i < chunk.size(); i++) {
            List<String> row = chunk.get(i);
            long rowNo = rowNos.get(i);
            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                bindRow(statement, bindings, row);
                statement.executeUpdate();
                connection.commit();
                result.success++;
            } catch (SQLException e) {
                result.fail++;
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    logger.error("回滚失败行异常", rollbackError);
                }
                if (errorRecorded < ImportRecordState.MAX_ERROR_ROWS) {
                    errorRecorded++;
                    saveError(recordId, rowNo, row, bindings, truncateMessage(e.getMessage()), record);
                } else if (errorRecorded == ImportRecordState.MAX_ERROR_ROWS) {
                    errorRecorded++;
                    saveError(recordId, rowNo, null, bindings,
                            "失败明细已达上限 " + ImportRecordState.MAX_ERROR_ROWS + " 条，后续失败行不再记录", record);
                }
            }
        }
        return errorRecorded;
    }

    /**
     * 目标表带平台自动主键列 <tableCode>_id 且字段映射里没有它时，追加一个“按行生成 UUID”的绑定。
     *
     * 该列由平台建表生成器（资料集发布 / 快速采集 / 本模块的自动建表）固定追加，是 NOT NULL 主键，
     * 而 Excel 里没有对应列，不补值会让整批插入因主键为空而失败（与资料集发布、快速采集、
     * StructuredDataPushComponent 的做法一致，值统一用 32 位 UUID）；用户确实要自己导入该列时
     * （映射里已包含该字段）则不覆盖用户的值。
     */
    private void addGeneratedPrimaryKey(List<ColumnBinding> bindings, String tableCode, List<String> columnNames) {
        String pkColumn = tableCode + "_id";
        String key = pkColumn.toLowerCase();
        if (!columnNames.contains(key)) {
            return;
        }
        for (ColumnBinding binding : bindings) {
            if (binding.field != null && binding.field.toLowerCase().equals(key)) {
                return;
            }
        }
        bindings.add(new ColumnBinding("", pkColumn, -1, true));
    }

    /** 绑定参数：空字符串按 NULL 处理，避免写入数值/日期列时触发严格模式报错 */
    private void bindRow(PreparedStatement statement, List<ColumnBinding> bindings, List<String> row)
            throws SQLException {
        for (int i = 0; i < bindings.size(); i++) {
            ColumnBinding binding = bindings.get(i);
            if (binding.generated) {
                // 平台自动主键：Excel 里没有这一列，按行生成 32 位 UUID（表结构里该列是 varchar(32)）
                statement.setObject(i + 1, UUID.randomUUID().toString().replace("-", ""));
                continue;
            }
            int columnIndex = binding.columnIndex;
            String value = columnIndex >= 0 && columnIndex < row.size() ? row.get(columnIndex) : null;
            if (value == null || value.trim().isEmpty()) {
                statement.setNull(i + 1, Types.VARCHAR);
            } else {
                statement.setObject(i + 1, value.trim());
            }
        }
    }

    /** 全量覆盖清表：TRUNCATE 优先，失败回退 DELETE（部分授权账号无 DROP 权限） */
    private void truncateTable(Connection connection, String tableCode, DataImportTargetResolver.Target target)
            throws SQLException {
        String quoted = targetResolver.quote(tableCode, target);
        try (Statement statement = connection.createStatement()) {
            statement.execute("TRUNCATE TABLE " + quoted);
            logger.info("全量覆盖：已清空目标表[{}]", tableCode);
        } catch (SQLException e) {
            logger.warn("TRUNCATE 目标表[{}]失败，回退 DELETE：{}", tableCode, e.getMessage());
            try (Statement statement = connection.createStatement()) {
                statement.execute("DELETE FROM " + quoted);
                logger.info("全量覆盖：已用 DELETE 清空目标表[{}]", tableCode);
            }
        }
    }

    private void saveError(String recordId, long rowNo, List<String> row, List<ColumnBinding> bindings,
                           String errorMessage, Map<String, Object> record) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put(ImportRecordState.FIELD_ERROR_ID, UUID.randomUUID().toString().replace("-", ""));
            data.put(ImportRecordState.FIELD_RECORD_ID, recordId);
            data.put("row_no", rowNo);
            data.put("error_msg", truncateMessage(errorMessage));
            data.put("row_data", buildRowData(row, bindings, errorMessage));
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", ImportRecordState.ID_INSERT_ERROR);
            param.put("data", data);
            saveData.run(param);
        } catch (Exception e) {
            // 记录失败明细本身失败不能影响主流程
            logger.error("写入导入失败明细异常，记录ID={}，行号={}", recordId, rowNo, e);
        }
    }

    /**
     * 失败行的原始数据（JSON：{"日期":"2026-09-10", ...}），超长截断。
     * 表结构里 row_data 为 text，前端按原文展示，便于直接对照 Excel 排查。
     */
    private String buildRowData(List<String> row, List<ColumnBinding> bindings, String errorMessage) {
        if (row == null) {
            return null;
        }
        JSONObject json = JSONUtil.createObj();
        for (int i = 0; i < bindings.size(); i++) {
            ColumnBinding binding = bindings.get(i);
            if (binding.generated) {
                // 自动生成的主键不是 Excel 里的数据，失败明细不展示
                continue;
            }
            String value = binding.columnIndex >= 0 && binding.columnIndex < row.size()
                    ? row.get(binding.columnIndex) : "";
            json.set(binding.header == null || binding.header.isEmpty() ? binding.field : binding.header,
                    value == null ? "" : value);
        }
        if (errorMessage != null && !errorMessage.isEmpty()) {
            json.set("__error__", truncateMessage(errorMessage));
        }
        String text = json.toString();
        if (text.length() > ImportRecordState.MAX_ERROR_ROW_DATA_LENGTH) {
            return text.substring(0, ImportRecordState.MAX_ERROR_ROW_DATA_LENGTH) + "...";
        }
        return text;
    }

    /** 字段映射：定位每个目标字段对应 Excel 的列下标 */
    private List<ColumnBinding> resolveBindings(List<Map<String, String>> mapping, List<String> headerCells) {
        List<ColumnBinding> bindings = new ArrayList<>();
        for (Map<String, String> item : mapping) {
            String header = item.get("header");
            String field = item.get("field");
            int columnIndex = indexOfHeader(headerCells, header);
            if (columnIndex < 0) {
                throw new RuntimeException("文件中未找到表头[" + header + "]，请重新解析文件后再提交导入");
            }
            bindings.add(new ColumnBinding(header, field, columnIndex));
        }
        return bindings;
    }

    private int indexOfHeader(List<String> headerCells, String header) {
        String key = header == null ? "" : header.trim().toLowerCase();
        for (int i = 0; i < headerCells.size(); i++) {
            String cell = headerCells.get(i);
            if (cell != null && cell.trim().toLowerCase().equals(key) && !key.isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private List<Map<String, String>> parseMapping(String mappingJson) {
        List<Map<String, String>> mapping = new ArrayList<>();
        if (mappingJson == null || mappingJson.trim().isEmpty()) {
            throw new RuntimeException("导入记录的字段映射为空，无法执行导入");
        }
        JSONArray array = JSONUtil.parseArray(mappingJson);
        for (Object item : array) {
            if (!(item instanceof JSONObject)) {
                continue;
            }
            JSONObject json = (JSONObject) item;
            String header = json.getStr("header", "");
            String field = json.getStr("field", "");
            if (field == null || field.trim().isEmpty()) {
                continue;
            }
            Map<String, String> one = new HashMap<>();
            one.put("header", header == null ? "" : header.trim());
            one.put("field", field.trim());
            mapping.add(one);
        }
        if (mapping.isEmpty()) {
            throw new RuntimeException("导入记录的字段映射为空，无法执行导入");
        }
        return mapping;
    }

    private Map<String, Object> loadRecord(String recordId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", ImportRecordState.ID_SELECT_RECORD_BY_ID);
        param.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private void saveRecordStart(String recordId, long dataCount) {        Map<String, Object> data = new HashMap<>();
        data.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        data.put("data_count", dataCount);
        save(ImportRecordState.ID_UPDATE_RECORD_START, data);
    }

    /**
     * 目标库自愈：把按表名重新解析出的目标库连接ID回写导入记录。
     *
     * 避免记录里始终保存着一个失效连接，使这条记录每次重跑都要重新解析（也会让列表显示的目标库与真实写入库不一致）。
     */
    private void saveRecordTargetConnect(String recordId, String connectId) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put(ImportRecordState.FIELD_RECORD_ID, recordId);
            data.put(ImportRecordState.FIELD_TARGET_CONNECT_ID, connectId);
            save(ImportRecordState.ID_UPDATE_RECORD_TARGET, data);
            logger.info("已回写导入记录目标库：记录ID={}，target_connect_id={}", recordId, connectId);
        } catch (Exception e) {
            // 回写失败不影响本次导入结果
            logger.error("回写导入记录目标库失败，记录ID={}", recordId, e);
        }
    }

    private void saveRecordFinish(String recordId, String state, long dataCount, long success, long fail,
                                  String errorMessage, long startMillis) {
        Map<String, Object> data = new HashMap<>();
        data.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        data.put("import_state", state);
        data.put("data_count", dataCount);
        data.put("success_count", success);
        data.put("fail_count", fail);
        data.put("duration_time", durationSeconds(startMillis));
        data.put("error_msg", errorMessage);
        save(ImportRecordState.ID_UPDATE_RECORD_FINISH, data);
    }

    private void saveRecordFail(String recordId, long dataCount, long success, long fail,
                                String errorMessage, long startMillis) {
        Map<String, Object> data = new HashMap<>();
        data.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        data.put("data_count", dataCount);
        data.put("success_count", success);
        data.put("fail_count", fail);
        data.put("duration_time", durationSeconds(startMillis));
        data.put("error_msg", truncateMessage(errorMessage));
        save(ImportRecordState.ID_UPDATE_RECORD_FAIL, data);
    }

    private void save(String dataId, Map<String, Object> data) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put("data", data);
        saveData.run(param);
    }

    /** 耗时按秒落库（bdst_data_import_record.duration_time 为 int，单位秒） */
    private long durationSeconds(long startMillis) {
        return Math.max(0L, (System.currentTimeMillis() - startMillis) / 1000L);
    }

    private Map<String, Object> summary(String recordId, String tableCode, long total, long success, long fail,
                                        long startMillis) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        result.put("table_code", tableCode);
        result.put("data_count", total);
        result.put("success_count", success);
        result.put("fail_count", fail);
        result.put("duration_time", durationSeconds(startMillis));
        result.put("msg", "导入执行完成");
        return result;
    }

    private boolean isBlankRow(List<String> row) {
        if (row == null) {
            return true;
        }
        for (String value : row) {
            if (value != null && !value.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String truncateMessage(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 900 ? message.substring(0, 900) + "..." : message;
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

    /** 字段绑定：Excel 表头 / 目标表字段 / Excel 列下标 */
    private static class ColumnBinding {
        private final String header;
        private final String field;
        private final int columnIndex;
        /** true 表示 Excel 里没有对应列，值由导入端按行生成（平台自动主键列） */
        private final boolean generated;

        ColumnBinding(String header, String field, int columnIndex) {
            this(header, field, columnIndex, false);
        }

        ColumnBinding(String header, String field, int columnIndex, boolean generated) {
            this.header = header;
            this.field = field;
            this.columnIndex = columnIndex;
            this.generated = generated;
        }
    }

    /** 写入统计 */
    private static class WriteResult {
        private long success;
        private long fail;
    }
}
