package com.sunsheen.hearken.hkbdst.dataimport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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

/**
 * Excel 导入 · 解析接口。
 *
 * 请求（三种入口，构件内部分支一致）：
 *   上传并解析      POST /file/ExcelImportParse.json   multipart/form-data
 *                   files=Excel / CSV 文件（文件分片名固定为 files，平台文件路由只认这个名字）
 *                   data={"sheet_index":0,"header_row":1,"table_code":"","target_connect_id":""}（JSON 字符串）
 *   复用已落盘文件  POST /data/ExcelImportParse.json   application/json，参数即请求体
 *   仅查表字段      GET  /data/ExcelImportParse.json?table_code=xxx&header_row=1
 *
 * 参数说明：
 *   file              上传的 Excel / CSV 文件（multipart，与 file_id 二选一）
 *   file_id           已落盘文件标识（可选，用于重新解析已上传的文件；真实路径由后端解析）
 *   sheet_index       工作表下标，从 0 开始，默认 0
 *   header_row        表头所在行号，从 1 开始，默认 1
 *   table_code        目标数据表（物理表名，可选，传入后按表头自动匹配表字段/类型/长度）
 *   table_name        目标数据表中文名（兼容旧参数，table_code 为空时按它取表名）
 *   target_connect_id 目标库连接ID（可选；留空时手工导入固定用系统 ODS 库）
 *
 * 处理流程：文件落盘 → 读取工作表 → 解析表头与预览行 → （可选）读取目标表结构并按
 * 「字段中文注释 / 字段英文名」匹配出字段映射建议。前端据此生成字段映射配置，无需在浏览器内解析 Excel。
 *
 * 返回：
 *   file_name/file_id/file_size（只有落盘标识，不下发服务器磁盘路径）
 *   sheet_names/sheet_index/sheet_name/header_row
 *   headers: [{ index, header, field, type, length, matched }]
 *   total_rows/preview_rows/matched_count/table_columns/msg
 *   rescatalog_id/rescatalog_code/rescatalog_name/rescatalog_type_id（目标表存在且已绑定资料集时才有，
 *      前端「关联资料集」由此带出并只读展示）
 *
 * 未传 file/file_id（只填了目标表）时进入「仅表结构」模式：不落盘、不读文件，
 * 直接返回 table_code 的字段清单（table_only=true，header 取字段注释、comment 另带回字段注释）。
 *
 * 目标表不存在 / 无权限时不抛异常：字段清单返回空（table_missing=true + table_msg），
 * 上传文件时也照常返回表头，只是不做字段自动匹配（字段列留空由用户填写），
 * 真正校验目标表的时间点是「开始导入」提交。
 *
 * 字段清单：平台建表生成器会固定追加主键列 <tableCode>_id（且在第一列），
 * 该列在 Excel 里没有对应列、且由执行端按行自动补 UUID，因此不列入字段清单，
 * 避免表头按顺序对齐时整体错位（详见 {@link #dropAutoIdColumn}）。
 *
 * 关联资料集：目标表存在时按 table_code 反查 bdst_rescatalog_record，随响应一并返回资料集信息，
 * 前端「关联资料集」项由此带出并置为只读；表不存在或未绑定时不返回，前端放开手工输入。
 */
@Service("ExcelImportParseComponent")
@BixComponentPackage(dirname = "hkbdst/dataimport", type = "SYSTEM")
public class ExcelImportParseComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(ExcelImportParseComponent.class);

    /** 预览行数上限 */
    private static final int PREVIEW_ROW_LIMIT = 5;

    @Autowired
    private DataImportStorage storage;

    @Autowired
    private DataImportTargetResolver targetResolver;

    @Override
    // data=query/表单参数（仅查表结构时走 GET query），json=JSON 请求体，file=multipart 上传文件
    @WebRemote(paramsType = { "data", "json", "file" })
    @Component(name = "ExcelImportParseComponent", memo = "Excel 解析：读取表头并匹配目标表字段，未传文件时按表列出字段", type = "data")
    @Params({
        @ParamItem(type = "org.springframework.web.multipart.MultipartFile", name = "file", comment = "上传的 Excel / CSV 文件"),
        @ParamItem(type = "java.util.List", name = "files", comment = "/file 路由的文件分片名（取第一个文件，兼容 file）"),
        @ParamItem(type = "java.util.Map", name = "data", comment = "/file 路由下普通参数的 JSON 字符串，构件内会摊平到顶层"),
        @ParamItem(type = "java.lang.String", name = "file_id", comment = "已落盘文件标识（落盘文件名），与 file 二选一"),
        @ParamItem(type = "java.lang.Integer", name = "sheet_index", comment = "工作表下标，从 0 开始，默认 0"),
        @ParamItem(type = "java.lang.Integer", name = "header_row", comment = "表头行号，从 1 开始，默认 1"),
        @ParamItem(type = "java.lang.String", name = "table_code", comment = "目标数据表（物理表名），传入后自动匹配字段（可选）"),
        @ParamItem(type = "java.lang.String", name = "table_name", comment = "目标数据表中文名（兼容旧参数，可选）"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "目标库连接ID，留空时手工导入固定用系统 ODS 库（可选）"),
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "解析结果：工作表、表头、字段匹配建议与预览数据")
    })
    public Object run(Map param) {
        // 上传文件走平台文件路由（/file/...，见 FileRestComponent）：普通参数被包在 data 子 Map 里，
        // 这里先摊平，使 /file 与 /data 两种入口的取值口径一致
        param = flattenCallParam(param);
        // 目标数据表：优先物理表名 table_code（table_name 仅作旧参数兼容）
        String tableCode = str(param.get("table_code")).trim();
        if (tableCode.isEmpty()) {
            tableCode = str(param.get("table_name")).trim();
        }
        MultipartFile uploadFile = pickUploadFile(param);

        // 0. 未上传文件：按目标表返回可映射的字段清单，前端选表后立即能看到字段
        if (uploadFile == null && str(param.get("file_id")).trim().isEmpty()) {
            if (tableCode.isEmpty()) {
                throw new RuntimeException("请先上传 Excel 文件，或传入 table_code 以查看目标表字段");
            }
            return tableFieldsOnly(param, tableCode);
        }

        // 1. 文件落地（上传的文件重命名落盘，保证后续提交/异步执行阶段仍可读取）
        //    对外只返回落盘标识 file_id：前端只回传该标识，服务器磁盘路径既不下发也不回传
        String filePath;
        String fileId;
        String fileName;
        long fileSize;
        MultipartFile upload = uploadFile;
        if (upload != null) {
            Path landed = storage.land(upload);
            filePath = landed.toString();
            fileId = storage.landedFileId(landed);
            fileName = upload.getOriginalFilename() == null ? fileId : upload.getOriginalFilename();
            fileSize = upload.getSize();
        } else {
            Path landed = storage.resolveLandedFileId(str(param.get("file_id")));
            filePath = landed.toString();
            fileId = storage.landedFileId(landed);
            fileName = fileId;
            fileSize = sizeOf(landed);
        }

        int sheetIndex = intValue(param.get("sheet_index"), 0);
        int headerRow = intValue(param.get("header_row"), 1);
        if (headerRow < 1) {
            throw new RuntimeException("表头行号 header_row 必须从 1 开始");
        }

        // 2. 解析工作表
        ExcelSheetReader.SheetResult sheet;
        try {
            sheet = ExcelSheetReader.read(Paths.get(filePath), sheetIndex);
        } catch (IOException e) {
            throw new RuntimeException("读取文件失败：" + e.getMessage(), e);
        }
        List<List<String>> rows = sheet.getRows();
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("文件中没有可解析的数据行");
        }
        if (headerRow > rows.size()) {
            throw new RuntimeException("表头行号 " + headerRow + " 超出文件行数 " + rows.size());
        }

        // 3. 表头（去掉末尾空表头列，中间空列保留以对齐 Excel 的列顺序）
        List<String> headerCells = rows.get(headerRow - 1);
        List<String> headers = normalizeHeaders(headerCells);
        if (headers.isEmpty()) {
            throw new RuntimeException("未在文件第 " + headerRow + " 行解析到表头，请确认表头行号是否正确");
        }

        // 4. 目标表字段匹配（可选）
        String connectId = str(param.get("target_connect_id"));
        Map<String, Map<String, Object>> tableColumns = new LinkedHashMap<>();
        int tableColumnCount = 0;
        boolean tableMissing = false;
        String tableMessage = "";
        // 目标表绑定的资料集：表存在时一并带给前端（「关联资料集」按表带出）
        Map<String, Object> rescatalog = new LinkedHashMap<>();
        if (!tableCode.isEmpty()) {
            try {
                // 与提交同口径：手工导入的表默认在系统 ODS 库，表已在 ODS 时才能自动匹配到字段
                DataImportTargetResolver.Target target = targetResolver.resolveForExcelImport(connectId, tableCode);
                Map<String, Object> detail = targetResolver.loadTableDetail(target, tableCode);
                tableColumns = targetResolver.columnIndex(detail);
                // 平台自动主键列不参与表头顺序对齐（见 dropAutoIdColumn）
                dropAutoIdColumn(tableColumns, tableCode);
                tableColumnCount = tableColumns.size();
                rescatalog = targetResolver.loadRescatalogByTable(tableCode);
            } catch (RuntimeException e) {
                // 目标表不存在 / 无权限 / 连接不可用：不阻断解析，只让字段匹配为空，
                // 前端仍能拿到 Excel 表头（字段列留空由用户手工填写），提交时再统一校验目标表
                tableMissing = true;
                tableMessage = message(e);
                logger.warn("目标表[{}]字段不可用，本次仅解析文件表头：{}", tableCode, tableMessage);
            }
        }

        List<Map<String, Object>> headerItems = new ArrayList<>();
        int matchedCount = 0;
        for (int i = 0; i < headers.size(); i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            String header = headers.get(i);
            item.put("index", i);
            item.put("header", header);
            Map<String, Object> column = matchColumn(tableColumns, header);
            if (column != null) {
                matchedCount++;
                item.put("field", str(column.get("columnName")));
                item.put("type", normalizeType(str(column.get("dataType"))));
                item.put("length", buildLength(column));
                item.put("matched", true);
            } else {
                item.put("field", "");
                item.put("type", "");
                item.put("length", "");
                item.put("matched", false);
            }
            headerItems.add(item);
        }

        // 5. 数据行与预览
        List<List<String>> dataRows = new ArrayList<>();
        for (int i = headerRow; i < rows.size(); i++) {
            List<String> row = trimTo(headers.size(), rows.get(i));
            if (isEmptyRow(row)) {
                continue;
            }
            dataRows.add(row);
        }
        List<List<String>> previewRows = new ArrayList<>();
        for (int i = 0; i < dataRows.size() && i < PREVIEW_ROW_LIMIT; i++) {
            previewRows.add(dataRows.get(i));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("file_name", fileName);
        // 复用已落盘文件（重新解析 / 提交）认的是 file_id，不是磁盘路径
        result.put("file_id", fileId);
        result.put("file_size", fileSize);
        result.put("sheet_names", sheet.getSheetNames());
        result.put("sheet_index", sheetIndex);
        result.put("sheet_name", sheet.getSheetName());
        result.put("header_row", headerRow);
        result.put("headers", headerItems);
        result.put("total_rows", dataRows.size());
        result.put("preview_rows", previewRows);
        result.put("matched_count", matchedCount);
        result.put("table_code", tableCode);
        result.put("table_column_count", tableColumnCount);
        // 关联资料集：只有表存在且已绑定时才有值，前端查不到就放开手工输入
        result.putAll(rescatalog);
        result.put("table_missing", tableMissing);
        if (tableMissing) {
            // 统一提示：表不存在的具体原因（表名/权限/连接）只落日志，避免长串异常信息淹没提示
            result.put("table_msg", ImportRecordState.MSG_TABLE_MISSING);
        }
        result.put("msg", tableMissing
                ? "已解析表头 " + headers.size() + " 列；目标表[" + tableCode + "]不可用，字段匹配已跳过"
                : matchedCount > 0
                        ? "已解析表头 " + headers.size() + " 列，自动匹配目标表字段 " + matchedCount + " 个"
                        : "已解析表头 " + headers.size() + " 列");
        logger.info("Excel 解析完成：file={}，工作表={}，表头列数={}，数据行数={}，匹配字段={}",
                fileName, sheet.getSheetName(), headers.size(), dataRows.size(), matchedCount);
        return result;
    }

    /**
     * 未上传文件时只返回目标表字段清单。
     *
     * 前端在“输入数据库表名称”后（失焦 / 回车）即可列出可映射的字段，不必先传文件；
     * 一旦上传文件，仍按文件表头逐列匹配（字段名/字段注释命中）。
     *
     * 目标表不存在 / 无权限时不报错，返回空字段清单（table_missing=true）并给出提示，
     * 由前端提示用户，避免边输入表名边弹出红色错误。
     */
    private Map<String, Object> tableFieldsOnly(Map param, String tableCode) {
        String connectId = str(param.get("target_connect_id"));
        Map<String, Map<String, Object>> tableColumns = new LinkedHashMap<>();
        boolean tableMissing = false;
        String tableMessage = "";
        // 目标表绑定的资料集：表存在时一并返回（「关联资料集」按表带出）
        Map<String, Object> rescatalog = new LinkedHashMap<>();
        try {
            // 与提交同口径：手工导入的表固定看系统 ODS 库（不再回退主库 / 绑定库）
            DataImportTargetResolver.Target target = targetResolver.resolveForExcelImport(connectId, tableCode);
            Map<String, Object> detail = targetResolver.loadTableDetail(target, tableCode);
            tableColumns = targetResolver.columnIndex(detail);
            // 平台自动主键列不参与表头顺序对齐（见 dropAutoIdColumn）
            dropAutoIdColumn(tableColumns, tableCode);
            rescatalog = targetResolver.loadRescatalogByTable(tableCode);
        } catch (RuntimeException e) {
            tableMissing = true;
            tableMessage = message(e);
            logger.warn("查询目标表[{}]字段失败，按空字段清单返回：{}", tableCode, tableMessage);
        }

        List<Map<String, Object>> headers = new ArrayList<>();
        int index = 0;
        for (Map<String, Object> column : tableColumns.values()) {
            String columnName = str(column.get("columnName"));
            String comment = str(column.get("columnComment")).trim();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("index", index++);
            // 字段注释优先作为 Excel 表头预填值，无注释时用字段名
            item.put("header", comment.isEmpty() ? columnName : comment);
            // 字段注释单独返回：前端把它作为“Excel 表头”列的占位提示，不当作已映射的表头
            item.put("comment", comment);
            item.put("field", columnName);
            item.put("type", normalizeType(str(column.get("dataType"))));
            item.put("length", buildLength(column));
            item.put("matched", false);
            headers.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("table_code", tableCode);
        result.put("table_only", true);
        result.put("table_missing", tableMissing);
        result.put("sheet_names", new ArrayList<>());
        result.put("sheet_name", "");
        result.put("header_row", 1);
        result.put("headers", headers);
        result.put("total_rows", 0);
        result.put("preview_rows", new ArrayList<>());
        result.put("matched_count", 0);
        result.put("table_column_count", tableColumns.size());
        // 关联资料集：只有表存在且已绑定时才有值，前端查不到就放开手工输入
        result.putAll(rescatalog);
        if (tableMissing) {
            result.put("table_msg", ImportRecordState.MSG_TABLE_MISSING);
        }
        result.put("msg", tableMissing
                ? ImportRecordState.MSG_TABLE_MISSING
                : "已列出目标表[" + tableCode + "]字段 " + tableColumns.size()
                        + " 个，上传 Excel 文件后按表头自动匹配");
        logger.info("Excel 解析（仅表结构）：table_code={}，字段数={}，表是否存在={}",
                tableCode, tableColumns.size(), !tableMissing);
        return result;
    }

    /**
     * 摊平平台文件路由传入的 data 子 Map。
     *
     * /file/{componentName}.{responseType}（FileRestComponent）只把文件分片放进 param["files"]，
     * 并把普通参数（JSON 字符串）解析成 Map 放在 param["data"] 下，顶层只有 path 变量；
     * 而 /data 路由会把普通参数直接放在顶层。这里统一摊平，后续取值只认顶层键。
     */
    private Map flattenCallParam(Map param) {
        if (param == null) {
            return new LinkedHashMap();
        }
        Object data = param.get("data");
        if (!(data instanceof Map)) {
            return param;
        }
        Map merged = new LinkedHashMap();
        merged.putAll((Map) data);
        for (Object key : param.keySet()) {
            // files（文件分片）与顶层参数优先于 data 内的同名键
            if (!"data".equals(key)) {
                merged.put(key, param.get(key));
            }
        }
        return merged;
    }

    /**
     * 去掉平台建表生成器固定追加的主键列 <tableCode>_id。
     *
     * 「目标表不存在时自动建表」用的是平台建表生成器，它固定追加主键列 <tableCode>_id 且放在第一列。
     * 该列在 Excel 中没有对应列、导入执行时由执行端按行补 UUID，若仍出现在字段清单里，
     * 会让后面的字段在按顺序对齐表头时整体错位一格，因此这里把它从字段清单中移除；
     * 确实需要导入该列时，可在映射列表中手工新增一行填写该字段。
     */
    private void dropAutoIdColumn(Map<String, Map<String, Object>> tableColumns, String tableCode) {
        if (tableColumns.isEmpty() || tableCode == null || tableCode.trim().isEmpty()) {
            return;
        }
        tableColumns.remove((tableCode.trim() + "_id").toLowerCase());
    }

    /** 取上传文件：兼容单文件 file 与多文件 files */
    private MultipartFile pickUploadFile(Map param) {
        Object single = param.get("file");
        if (single instanceof MultipartFile) {
            return (MultipartFile) single;
        }
        Object list = param.get("files");
        if (list instanceof List && !((List<?>) list).isEmpty()) {
            Object first = ((List<?>) list).get(0);
            if (first instanceof MultipartFile) {
                return (MultipartFile) first;
            }
        }
        return null;
    }

    private List<String> normalizeHeaders(List<String> headerCells) {
        List<String> headers = new ArrayList<>();
        int lastNonEmpty = -1;
        for (int i = 0; i < headerCells.size(); i++) {
            if (headerCells.get(i) != null && !headerCells.get(i).trim().isEmpty()) {
                lastNonEmpty = i;
            }
        }
        for (int i = 0; i <= lastNonEmpty; i++) {
            String cell = headerCells.get(i);
            headers.add(cell == null ? "" : cell.trim());
        }
        return headers;
    }

    /** 表头匹配目标表字段：字段中文注释或字段英文名命中均可（忽略大小写） */
    private Map<String, Object> matchColumn(Map<String, Map<String, Object>> tableColumns, String header) {
        String key = header == null ? "" : header.trim().toLowerCase();
        if (key.isEmpty() || tableColumns.isEmpty()) {
            return null;
        }
        Map<String, Object> direct = tableColumns.get(key);
        if (direct != null) {
            return direct;
        }
        for (Map<String, Object> column : tableColumns.values()) {
            String comment = str(column.get("columnComment")).trim().toLowerCase();
            if (!comment.isEmpty() && comment.equals(key)) {
                return column;
            }
        }
        return null;
    }

    /** JDBC 类型名归一化成前端下拉可识别的类型 */
    private String normalizeType(String dataType) {
        String type = dataType == null ? "" : dataType.trim().toUpperCase();
        int space = type.indexOf(' ');
        if (space > 0) {
            type = type.substring(0, space);
        }
        if (type.contains("CHAR") || type.contains("VARCHAR")) {
            return "VARCHAR";
        }
        if (type.contains("BIGINT")) {
            return "BIGINT";
        }
        if (type.contains("INT")) {
            return "INT";
        }
        if (type.contains("DECIMAL") || type.contains("NUMERIC") || type.contains("NUMBER")) {
            return "DECIMAL";
        }
        if (type.contains("TIMESTAMP") || type.contains("DATETIME")) {
            return "DATETIME";
        }
        if (type.contains("DATE")) {
            return "DATE";
        }
        if (type.contains("TEXT") || type.contains("CLOB")) {
            return "TEXT";
        }
        if (type.contains("BOOL") || type.contains("BIT")) {
            return "BOOLEAN";
        }
        return type;
    }

    private String buildLength(Map<String, Object> column) {
        Object size = column.get("columnSize");
        int columnSize = size == null ? 0 : intValue(size, 0);
        String type = normalizeType(str(column.get("dataType")));
        if ("DECIMAL".equals(type)) {
            Object digits = column.get("decimalDigits");
            int decimalDigits = digits == null ? 0 : intValue(digits, 0);
            return columnSize + "," + decimalDigits;
        }
        if ("DATE".equals(type) || "DATETIME".equals(type) || "TEXT".equals(type)) {
            return "";
        }
        return columnSize <= 0 ? "" : String.valueOf(columnSize);
    }

    private List<String> trimTo(int size, List<String> row) {
        List<String> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            String value = i < row.size() ? row.get(i) : null;
            result.add(value == null ? "" : value);
        }
        return result;
    }

    private boolean isEmptyRow(List<String> row) {
        for (String value : row) {
            if (value != null && !value.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    /** 异常链上的关键消息（取根因，超长截断），用于把“表不存在 / 无权限 / 连接不可用”说清楚 */
    private String message(Throwable e) {
        if (e == null) {
            return "";
        }
        Throwable root = e;
        int depth = 0;
        while (root.getCause() != null && depth++ < 10) {
            root = root.getCause();
        }
        String message = root.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = e.getMessage() == null ? root.getClass().getSimpleName() : e.getMessage();
        }
        message = message == null ? "" : message.trim();
        return message.length() > 300 ? message.substring(0, 300) + "..." : message;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private int intValue(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
