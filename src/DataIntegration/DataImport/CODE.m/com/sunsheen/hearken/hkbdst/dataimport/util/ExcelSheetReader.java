package com.sunsheen.hearken.hkbdst.dataimport.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

/**
 * Excel / CSV 读取工具（零第三方依赖）。
 *
 * <p>项目 pom 未引入 POI，因此直接按 OOXML（xlsx = zip + xml）规范解析：
 * <ul>
 *   <li>xl/workbook.xml + xl/_rels/workbook.xml.rels：工作表名称、顺序与部件路径</li>
 *   <li>xl/sharedStrings.xml：共享字符串</li>
 *   <li>xl/styles.xml：识别日期样式，把 Excel 日期序列号还原成 yyyy-MM-dd HH:mm:ss</li>
 *   <li>xl/worksheets/sheetN.xml：单元格值（含 t="s" 共享串、t="inlineStr" 内联串、t="str" 公式串）</li>
 * </ul>
 * .csv 先按 UTF-8 严格解码，失败回退 GBK（与中文 Windows 下 Excel 另存 CSV 的口径一致）。
 * .xls（BIFF 二进制）在无依赖前提下无法解析，直接给出可操作的提示。
 *
 * <p>本类为纯工具类，全部方法无共享可变状态，可安全地在异步线程池中调用。
 */
public final class ExcelSheetReader {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Excel 1900 日期系统基准日（已补偿 1900 非闰年导致的偏移） */
    private static final LocalDate EXCEL_EPOCH = LocalDate.of(1899, 12, 30);

    /** 内置的日期/时间数字格式 id */
    private static final Set<Integer> BUILTIN_DATE_FORMAT_IDS = new HashSet<>();

    static {
        for (int id = 14; id <= 22; id++) {
            BUILTIN_DATE_FORMAT_IDS.add(id);
        }
        for (int id = 27; id <= 36; id++) {
            BUILTIN_DATE_FORMAT_IDS.add(id);
        }
        for (int id = 45; id <= 47; id++) {
            BUILTIN_DATE_FORMAT_IDS.add(id);
        }
        for (int id = 50; id <= 58; id++) {
            BUILTIN_DATE_FORMAT_IDS.add(id);
        }
    }

    private ExcelSheetReader() {
    }

    /** 读取结果：工作表清单 + 实际读取的工作表名 + 全部行（含表头行） */
    public static class SheetResult {
        private final List<String> sheetNames;
        private final String sheetName;
        private final List<List<String>> rows;

        public SheetResult(List<String> sheetNames, String sheetName, List<List<String>> rows) {
            this.sheetNames = sheetNames;
            this.sheetName = sheetName;
            this.rows = rows;
        }

        public List<String> getSheetNames() {
            return sheetNames;
        }

        public String getSheetName() {
            return sheetName;
        }

        public List<List<String>> getRows() {
            return rows;
        }
    }

    /**
     * 读取指定工作表的全部行。
     *
     * @param path       文件绝对路径
     * @param sheetIndex 工作表下标（从 0 开始），越界时回退到第一个工作表
     */
    public static SheetResult read(Path path, int sheetIndex) throws IOException {
        String fileName = path.getFileName().toString();
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".xls")) {
            throw new RuntimeException("暂不支持 .xls（BIFF 二进制）格式，请用 Excel 另存为 .xlsx 或 .csv 后重新导入");
        }
        if (lower.endsWith(".csv") || lower.endsWith(".txt")) {
            List<List<String>> rows = readCsv(path);
            List<String> names = new ArrayList<>();
            names.add(fileName);
            return new SheetResult(names, fileName, rows);
        }
        if (!lower.endsWith(".xlsx")) {
            throw new RuntimeException("不支持的文件格式：" + fileName + "，仅支持 .xlsx / .csv");
        }
        return readXlsx(path, sheetIndex);
    }

    /**
     * 按工作表名称读取全部行。
     *
     * <p>导入记录表只保存 sheet_name（不保存下标），异步执行时用它定位工作表；
     * 名称缺失或对不上（文件被替换/改名）时回退到第一个工作表，避免整单失败。
     *
     * @param path       文件绝对路径
     * @param sheetName  工作表名称，可空
     */
    public static SheetResult readBySheetName(Path path, String sheetName) throws IOException {
        String lower = path.getFileName().toString().toLowerCase();
        String wanted = sheetName == null ? "" : sheetName.trim();
        // csv/txt 只有一个工作表，无需按名称定位
        if (wanted.isEmpty() || !lower.endsWith(".xlsx")) {
            return read(path, 0);
        }
        int index = 0;
        try (ZipFile zip = new ZipFile(path.toFile())) {
            List<String> names = readWorkbook(zip).names;
            int found = names.indexOf(wanted);
            if (found >= 0) {
                index = found;
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析 Excel 文件失败：" + e.getMessage(), e);
        }
        return read(path, index);
    }

    // ==================== xlsx ====================

    private static SheetResult readXlsx(Path path, int sheetIndex) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            Workbook workbook = readWorkbook(zip);
            if (workbook.names.isEmpty()) {
                throw new RuntimeException("Excel 文件中未找到工作表");
            }
            int index = sheetIndex < 0 || sheetIndex >= workbook.names.size() ? 0 : sheetIndex;
            String sheetName = workbook.names.get(index);
            String target = workbook.targets.get(index);
            if (target == null) {
                throw new RuntimeException("未定位到工作表[" + sheetName + "]的 XML 内容");
            }
            List<String> sharedStrings = readSharedStrings(zip);
            boolean[] dateStyles = readDateStyles(zip);
            List<List<String>> rows = readSheetRows(zip, normalizePartPath(target), sharedStrings, dateStyles);
            return new SheetResult(workbook.names, sheetName, rows);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析 Excel 文件失败：" + e.getMessage(), e);
        }
    }

    private static class Workbook {
        private final List<String> names = new ArrayList<>();
        private final List<String> targets = new ArrayList<>();
    }

    private static Workbook readWorkbook(ZipFile zip) throws Exception {
        Workbook workbook = new Workbook();
        InputStream in = openEntry(zip, "xl/workbook.xml");
        if (in == null) {
            throw new RuntimeException("不是有效的 .xlsx 文件（缺少 xl/workbook.xml）");
        }
        Map<String, String> relMap = new HashMap<>();
        InputStream relIn = openEntry(zip, "xl/_rels/workbook.xml.rels");
        if (relIn != null) {
            XMLStreamReader reader = xmlReader(relIn);
            while (reader.hasNext()) {
                if (reader.next() == XMLStreamConstants.START_ELEMENT
                        && "Relationship".equals(reader.getLocalName())) {
                    relMap.put(attr(reader, "Id"), attr(reader, "Target"));
                }
            }
            reader.close();
        }
        XMLStreamReader reader = xmlReader(in);
        while (reader.hasNext()) {
            if (reader.next() == XMLStreamConstants.START_ELEMENT && "sheet".equals(reader.getLocalName())) {
                workbook.names.add(attr(reader, "name"));
                workbook.targets.add(relMap.get(attr(reader, "id")));
            }
        }
        reader.close();
        return workbook;
    }

    /** xl/worksheets/sheet1.xml 之类的相对路径统一成 zip 内条目名 */
    private static String normalizePartPath(String target) {
        String path = target.replace('\\', '/');
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (!path.startsWith("xl/")) {
            path = "xl/" + path;
        }
        return path;
    }

    private static List<String> readSharedStrings(ZipFile zip) throws Exception {
        List<String> result = new ArrayList<>();
        InputStream in = openEntry(zip, "xl/sharedStrings.xml");
        if (in == null) {
            return result;
        }
        XMLStreamReader reader = xmlReader(in);
        StringBuilder text = new StringBuilder();
        int phoneticDepth = 0;
        boolean inItem = false;
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String local = reader.getLocalName();
                if ("si".equals(local)) {
                    inItem = true;
                    text.setLength(0);
                } else if (inItem && ("rPh".equals(local) || "phoneticPr".equals(local))) {
                    phoneticDepth++;
                }
            } else if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) {
                if (inItem && phoneticDepth == 0) {
                    text.append(reader.getText());
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                String local = reader.getLocalName();
                if (inItem && ("rPh".equals(local) || "phoneticPr".equals(local)) && phoneticDepth > 0) {
                    phoneticDepth--;
                } else if ("si".equals(local)) {
                    inItem = false;
                    result.add(text.toString());
                }
            }
        }
        reader.close();
        return result;
    }

    /** 每个单元格样式下标是否为日期格式 */
    private static boolean[] readDateStyles(ZipFile zip) throws Exception {
        InputStream in = openEntry(zip, "xl/styles.xml");
        if (in == null) {
            return new boolean[0];
        }
        Map<Integer, String> customFormats = new HashMap<>();
        List<Integer> xfNumFmtIds = new ArrayList<>();
        XMLStreamReader reader = xmlReader(in);
        boolean inCellXfs = false;
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String local = reader.getLocalName();
                if ("numFmt".equals(local)) {
                    customFormats.put(intAttr(reader, "numFmtId"), attr(reader, "formatCode"));
                } else if ("cellXfs".equals(local)) {
                    inCellXfs = true;
                } else if (inCellXfs && "xf".equals(local)) {
                    xfNumFmtIds.add(intAttr(reader, "numFmtId"));
                }
            } else if (event == XMLStreamConstants.END_ELEMENT && "cellXfs".equals(reader.getLocalName())) {
                inCellXfs = false;
            }
        }
        reader.close();

        boolean[] result = new boolean[xfNumFmtIds.size()];
        for (int i = 0; i < xfNumFmtIds.size(); i++) {
            int numFmtId = xfNumFmtIds.get(i);
            if (BUILTIN_DATE_FORMAT_IDS.contains(numFmtId)) {
                result[i] = true;
            } else {
                result[i] = isDateFormatCode(customFormats.get(numFmtId));
            }
        }
        return result;
    }

    /** 自定义格式串是否表示日期时间（忽略引号内字面量，需出现日期或时间组合） */
    private static boolean isDateFormatCode(String code) {
        if (code == null) {
            return false;
        }
        StringBuilder token = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '"') {
                inQuote = !inQuote;
                continue;
            }
            if (inQuote) {
                continue;
            }
            char lower = Character.toLowerCase(c);
            if (lower == 'y' || lower == 'm' || lower == 'd' || lower == 'h' || lower == 's') {
                token.append(lower);
            }
        }
        String value = token.toString();
        return (value.indexOf('y') >= 0 && value.indexOf('d') >= 0)
                || value.indexOf('h') >= 0
                || value.indexOf('s') >= 0;
    }

    private static List<List<String>> readSheetRows(ZipFile zip, String partPath, List<String> sharedStrings,
                                                    boolean[] dateStyles) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        InputStream in = openEntry(zip, partPath);
        if (in == null) {
            return rows;
        }
        XMLStreamReader reader = xmlReader(in);
        Map<Integer, String> currentRow = new LinkedHashMap<>();
        int maxColumn = -1;
        boolean inCell = false;
        boolean inValue = false;
        String cellType = "";
        int styleIndex = -1;
        int columnOfCell = -1;
        StringBuilder cellText = new StringBuilder();

        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String local = reader.getLocalName();
                if ("row".equals(local)) {
                    currentRow = new LinkedHashMap<>();
                    maxColumn = -1;
                } else if ("c".equals(local)) {
                    inCell = true;
                    cellType = attr(reader, "t");
                    styleIndex = intAttr(reader, "s");
                    cellText.setLength(0);
                    columnOfCell = columnIndex(attr(reader, "r"));
                    if (columnOfCell > maxColumn) {
                        maxColumn = columnOfCell;
                    }
                } else if (inCell && ("v".equals(local) || "t".equals(local))) {
                    inValue = true;
                }
            } else if ((event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) && inValue) {
                cellText.append(reader.getText());
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                String local = reader.getLocalName();
                if (inCell && ("v".equals(local) || "t".equals(local))) {
                    inValue = false;
                } else if ("c".equals(local)) {
                    inCell = false;
                    if (columnOfCell >= 0) {
                        currentRow.put(columnOfCell, convertCell(cellType, cellText.toString(), styleIndex,
                                sharedStrings, dateStyles));
                    }
                } else if ("row".equals(local)) {
                    List<String> line = new ArrayList<>();
                    for (int i = 0; i <= maxColumn; i++) {
                        String value = currentRow.get(i);
                        line.add(value == null ? "" : value);
                    }
                    rows.add(line);
                    currentRow = new LinkedHashMap<>();
                    maxColumn = -1;
                }
            }
        }
        reader.close();
        return rows;
    }

    /** A1 / BC12 -> 0 基列下标 */
    private static int columnIndex(String ref) {
        if (ref == null) {
            return -1;
        }
        int value = 0;
        boolean hasLetter = false;
        for (int i = 0; i < ref.length(); i++) {
            char c = ref.charAt(i);
            if (c >= 'A' && c <= 'Z') {
                value = value * 26 + (c - 'A' + 1);
                hasLetter = true;
            } else if (c >= 'a' && c <= 'z') {
                value = value * 26 + (c - 'a' + 1);
                hasLetter = true;
            } else {
                break;
            }
        }
        return hasLetter ? value - 1 : -1;
    }

    private static String convertCell(String type, String raw, int styleIndex, List<String> sharedStrings,
                                      boolean[] dateStyles) {
        if (raw == null) {
            return "";
        }
        String text = raw;
        if ("s".equals(type)) {
            int index = parseIntSafely(text);
            if (index >= 0 && index < sharedStrings.size()) {
                return sharedStrings.get(index);
            }
            return "";
        }
        if ("inlineStr".equals(type) || "str".equals(type) || "d".equals(type)) {
            return text;
        }
        if ("b".equals(type)) {
            return "1".equals(text.trim()) ? "true" : "false";
        }
        if ("e".equals(type)) {
            return text;
        }
        if (text.isEmpty()) {
            return "";
        }
        if (styleIndex >= 0 && styleIndex < dateStyles.length && dateStyles[styleIndex]) {
            try {
                return excelDate(Double.parseDouble(text.trim()));
            } catch (NumberFormatException ignored) {
                return text;
            }
        }
        return numberText(text);
    }

    private static int parseIntSafely(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** 去掉数值型单元格多余小数（1.0 -> 1），避免写入目标库时出现精度噪音 */
    private static String numberText(String raw) {
        String value = raw.trim();
        try {
            BigDecimal stripped = new BigDecimal(value).stripTrailingZeros();
            if (stripped.scale() <= 0) {
                return stripped.toBigInteger().toString();
            }
            return stripped.toPlainString();
        } catch (NumberFormatException e) {
            return raw;
        }
    }

    /** Excel 日期序列号 -> yyyy-MM-dd / yyyy-MM-dd HH:mm:ss */
    private static String excelDate(double serial) {
        long days = (long) Math.floor(serial);
        double fraction = serial - days;
        LocalDateTime dateTime = EXCEL_EPOCH.plusDays(days).atStartOfDay();
        long seconds = Math.round(fraction * 86400d);
        if (seconds <= 0) {
            return dateTime.toLocalDate().toString();
        }
        return dateTime.plusSeconds(seconds).format(DATE_TIME);
    }

    // ==================== csv ====================

    private static List<List<String>> readCsv(Path path) throws IOException {
        byte[] bytes = Files.readAllBytes(path);
        return parseCsv(decode(bytes));
    }

    /** UTF-8（可带 BOM）优先，失败回退 GBK */
    private static String decode(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB
                && (bytes[2] & 0xFF) == 0xBF) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (Exception e) {
            try {
                return new String(bytes, Charset.forName("GBK"));
            } catch (Exception ignored) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
        }
    }

    /** 标准 CSV 解析：双引号包裹、引号内换行、双引号转义；仅当首行没有逗号时才按分号分隔 */
    private static List<List<String>> parseCsv(String text) {
        int lineEnd = text.indexOf('\n');
        String firstLine = lineEnd < 0 ? text : text.substring(0, lineEnd);
        boolean semicolonSeparated = firstLine.indexOf(';') >= 0 && firstLine.indexOf(',') < 0;

        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuote = false;
        boolean rowStarted = false;
        int index = 0;
        int length = text.length();
        while (index < length) {
            char c = text.charAt(index);
            if (inQuote) {
                if (c == '"') {
                    if (index + 1 < length && text.charAt(index + 1) == '"') {
                        field.append('"');
                        index += 2;
                        continue;
                    }
                    inQuote = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuote = true;
                rowStarted = true;
            } else if (c == ',' || (semicolonSeparated && c == ';')) {
                row.add(field.toString());
                field.setLength(0);
                rowStarted = true;
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && index + 1 < length && text.charAt(index + 1) == '\n') {
                    index++;
                }
                if (rowStarted || field.length() > 0 || !row.isEmpty()) {
                    row.add(field.toString());
                    rows.add(row);
                }
                row = new ArrayList<>();
                field.setLength(0);
                rowStarted = false;
            } else {
                field.append(c);
                rowStarted = true;
            }
            index++;
        }
        if (rowStarted || field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    // ==================== xml 基础设施 ====================

    private static InputStream openEntry(ZipFile zip, String entryName) throws IOException {
        ZipEntry entry = zip.getEntry(entryName);
        if (entry == null) {
            return null;
        }
        return zip.getInputStream(entry);
    }

    /** 关闭 DTD / 外部实体，避免 XXE */
    private static XMLStreamReader xmlReader(InputStream in) throws Exception {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        setPropertyQuietly(factory, XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
        setPropertyQuietly(factory, XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
        return factory.createXMLStreamReader(new ByteArrayInputStream(readAll(in)));
    }

    private static void setPropertyQuietly(XMLInputFactory factory, String name, Object value) {
        try {
            factory.setProperty(name, value);
        } catch (IllegalArgumentException ignored) {
            // 部分实现不支持该属性，忽略即可（解析内容来自受控的上传目录）
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        in.close();
        return out.toByteArray();
    }

    private static String attr(XMLStreamReader reader, String localName) {
        for (int i = 0; i < reader.getAttributeCount(); i++) {
            if (localName.equals(reader.getAttributeLocalName(i))) {
                return reader.getAttributeValue(i);
            }
        }
        return null;
    }

    private static int intAttr(XMLStreamReader reader, String localName) {
        String value = attr(reader, localName);
        if (value == null || value.trim().isEmpty()) {
            return -1;
        }
        return parseIntSafely(value);
    }
}
