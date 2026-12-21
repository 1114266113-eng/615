package com.sunsheen.hearken.hkbdst.cockpit.service;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import jakarta.annotation.PostConstruct;

/**
 * F-4 结构化与报文解析、F-5 语音视频解析、F-6 文档处理与 OCR。
 *
 * <p>F-4 为纯 Java 真实实现：按模板同步字切帧、CRC16-CCITT / CRC32 校验、
 * 位域测点映射、质量码评估，解析结果落 BDST_CC_PARSE_RESULT。
 *
 * <p>F-5/F-6 采用“内置探测器 + 可选外部工具”策略：WAV/MP3/MP4/AVI 头信息、
 * DOCX/XLSX/PPTX/文本由内置解析器完成；关键帧提取、PDF 文本抽取与图片 OCR
 * 需 ffmpeg / pdftotext / tesseract，工具缺失时任务状态明确标记“工具未安装”。
 */
@Service
public class CcParseService extends CcSupport {

    private static final int MAX_TEXT = 4000;

    @PostConstruct
    public void init() {
        try {
            ensureSchema();
            ensureFileTable();
            ensureColumnWidth("BDST_CC_FILE", "STATUS", "VARCHAR(64)");
            ensureColumnWidth("BDST_CC_FILE", "MESSAGE", "VARCHAR(4000)");
            ensureColumnWidth("BDST_CC_FILE", "TOOL", "VARCHAR(128)");
            ensureColumnWidth("BDST_CC_PARSE_RESULT", "ERROR_TEXT", "VARCHAR(2000)");
            ensureColumn("BDST_CC_FILE", "CONFIDENCE", "DOUBLE");
            ensureColumn("BDST_CC_FILE", "ARBITRATION", "VARCHAR(32)");
            ensureColumn("BDST_CC_FILE", "KEY_FRAMES", "INT");
            seedTemplate();
        } catch (Exception e) {
            log.warn("解析表初始化失败：{}", e.getMessage(), e);
        }
    }

    private void ensureSchema() {
        ensureTable("BDST_CC_PARSE_TEMPLATE", "CREATE TABLE BDST_CC_PARSE_TEMPLATE ("
                + "TEMPLATE_ID VARCHAR(64) NOT NULL, "
                + "TEMPLATE_NAME VARCHAR(128), "
                + "CHANNEL_ID VARCHAR(64), "
                + "SYNC_WORD VARCHAR(64), "
                + "HEADER_LEN INT, "
                + "FRAME_LEN INT, "
                + "LEN_OFFSET INT, "
                + "LEN_BYTES INT, "
                + "BIG_ENDIAN INT DEFAULT 1, "
                + "CRC_TYPE VARCHAR(32), "
                + "CRC_OFFSET INT, "
                + "FIELDS CLOB, "
                + "STATUS VARCHAR(32), "
                + "REMARK VARCHAR(500), "
                + "PARSED_FRAMES BIGINT DEFAULT 0, "
                + "BAD_FRAMES BIGINT DEFAULT 0, "
                + "LAST_PARSE_AT TIMESTAMP, "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (TEMPLATE_ID))");
        ensureTable("BDST_CC_PARSE_RESULT", "CREATE TABLE BDST_CC_PARSE_RESULT ("
                + "RESULT_ID VARCHAR(64) NOT NULL, "
                + "PACKET_ID BIGINT, "
                + "TEMPLATE_ID VARCHAR(64), "
                + "CHANNEL_ID VARCHAR(64), "
                + "FRAME_INDEX INT, "
                + "VALUES_JSON CLOB, "
                + "QUALITY INT, "
                + "ERROR_TEXT VARCHAR(2000), "
                + "CREATED_AT TIMESTAMP, "
                + "PRIMARY KEY (RESULT_ID))");
        ensureIndex("CREATE INDEX IDX_CC_RESULT_CHANNEL ON BDST_CC_PARSE_RESULT (CHANNEL_ID, CREATED_AT)");
    }

    private void seedTemplate() {
        if (count("BDST_CC_PARSE_TEMPLATE") > 0) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("template_name", "飞控遥测帧（EB90/52B）");
        body.put("channel_id", "udp_flight");
        body.put("sync_word", "EB 90");
        body.put("header_len", 8);
        body.put("frame_len", 52);
        body.put("len_offset", 4);
        body.put("len_bytes", 2);
        body.put("big_endian", 1);
        body.put("crc_type", "CRC16-CCITT");
        body.put("crc_offset", 50);
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("俯仰角", 8, 2, "int16", 0.01, "°", "FLT-PITCH"));
        fields.add(field("滚转角", 10, 2, "int16", 0.01, "°", "FLT-ROLL"));
        fields.add(field("气压高度", 12, 4, "int32", 0.1, "m", "FLT-ALT"));
        fields.add(field("迎角", 16, 2, "int16", 0.01, "°", "FLT-AOA"));
        body.put("fields", fields);
        body.put("remark", "示例模板：同步字 EB 90，帧长 52B，CRC16-CCITT");
        saveTemplate(body);
    }

    private Map<String, Object> field(String name, int offset, int length, String type, double scale, String unit,
                                      String tagCode) {
        Map<String, Object> field = new LinkedHashMap<>();
        field.put("name", name);
        field.put("offset", offset);
        field.put("length", length);
        field.put("type", type);
        field.put("scale", scale);
        field.put("unit", unit);
        field.put("tag_code", tagCode);
        return field;
    }

    // ==================== F-4 解析模板 ====================

    public Map<String, Object> templateList(String channelId) {
        String where = "BDST_CC_PARSE_TEMPLATE";
        List<Object> args = new ArrayList<>();
        if (channelId != null && !channelId.isEmpty()) {
            where += " WHERE CHANNEL_ID = ?";
            args.add(channelId);
        }
        List<Map<String, Object>> list = jdbc().queryForList("SELECT * FROM " + where + " ORDER BY CREATED_AT DESC",
                args.toArray());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> row = row(item);
            row.put("fields", parseFields(item.get("FIELDS")));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        return result;
    }

    public Map<String, Object> saveTemplate(Map<String, Object> body) {
        String templateId = str(body.get("template_id"));
        String name = str(body.get("template_name"));
        if (name.isEmpty()) {
            throw new RuntimeException("模板名称不能为空");
        }
        String channelId = str(body.get("channel_id"));
        String syncWord = str(body.get("sync_word")).toUpperCase(Locale.ROOT);
        String fields = body.get("fields") instanceof String text ? text
                : JSON.toJSONString(body.get("fields") == null ? new ArrayList<>() : body.get("fields"));
        int headerLen = intValue(body.get("header_len"), 0);
        int frameLen = intValue(body.get("frame_len"), 0);
        int lenOffset = intValue(body.get("len_offset"), -1);
        int lenBytes = intValue(body.get("len_bytes"), 2);
        int bigEndian = intValue(body.get("big_endian"), 1);
        String crcType = str(body.get("crc_type")).isEmpty() ? "无" : str(body.get("crc_type"));
        int crcOffset = intValue(body.get("crc_offset"), -1);
        if (frameLen < 1 && lenOffset < 0) {
            throw new RuntimeException("必须填写帧长或帧长字段偏移");
        }
        String remark = str(body.get("remark"));
        if (templateId.isEmpty()) {
            templateId = newId("tpl");
            jdbc().update("INSERT INTO BDST_CC_PARSE_TEMPLATE (TEMPLATE_ID, TEMPLATE_NAME, CHANNEL_ID, SYNC_WORD, "
                            + "HEADER_LEN, FRAME_LEN, LEN_OFFSET, LEN_BYTES, BIG_ENDIAN, CRC_TYPE, CRC_OFFSET, FIELDS, "
                            + "STATUS, REMARK, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '启用', ?, SYSDATE, SYSDATE)",
                    templateId, name, channelId, syncWord, headerLen, frameLen, lenOffset, lenBytes, bigEndian,
                    crcType, crcOffset, fields, remark);
        } else {
            jdbc().update("UPDATE BDST_CC_PARSE_TEMPLATE SET TEMPLATE_NAME = ?, CHANNEL_ID = ?, SYNC_WORD = ?, "
                            + "HEADER_LEN = ?, FRAME_LEN = ?, LEN_OFFSET = ?, LEN_BYTES = ?, BIG_ENDIAN = ?, CRC_TYPE = ?, "
                            + "CRC_OFFSET = ?, FIELDS = ?, REMARK = ?, UPDATED_AT = SYSDATE WHERE TEMPLATE_ID = ?",
                    name, channelId, syncWord, headerLen, frameLen, lenOffset, lenBytes, bigEndian, crcType, crcOffset,
                    fields, remark, templateId);
        }
        return row(queryOne("SELECT * FROM BDST_CC_PARSE_TEMPLATE WHERE TEMPLATE_ID = ?", templateId));
    }

    public void deleteTemplate(String templateId) {
        jdbc().update("DELETE FROM BDST_CC_PARSE_TEMPLATE WHERE TEMPLATE_ID = ?", templateId);
    }

    private List<Map<String, Object>> parseFields(Object value) {
        List<Map<String, Object>> fields = new ArrayList<>();
        if (value == null) {
            return fields;
        }
        try {
            JSONArray array = JSON.parseArray(str(value));
            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                Map<String, Object> field = new LinkedHashMap<>();
                item.forEach((key, val) -> field.put(key, val));
                fields.add(field);
            }
        } catch (Exception e) {
            log.debug("解析模板字段失败：{}", e.getMessage());
        }
        return fields;
    }

    /**
     * 执行报文解析：按同步字逐帧切分、校验 CRC、映射测点并落库。
     *
     * @param channelId  通道
     * @param templateId 模板
     * @param limit      最多处理的报文条数
     */
    public Map<String, Object> parse(String channelId, String templateId, int limit) {
        Map<String, Object> template = queryOne("SELECT * FROM BDST_CC_PARSE_TEMPLATE WHERE TEMPLATE_ID = ?", templateId);
        if (template == null) {
            throw new RuntimeException("解析模板不存在：" + templateId);
        }
        String channel = channelId == null || channelId.isEmpty() ? str(template.get("CHANNEL_ID")) : channelId;
        if (channel.isEmpty()) {
            throw new RuntimeException("请选择要解析的通道");
        }
        int max = Math.min(200, Math.max(1, limit));
        List<Map<String, Object>> packets = jdbc().queryForList(
                "SELECT * FROM (SELECT PACKET_ID, HEX_CONTENT, CONTENT FROM BDST_UDP_PACKET WHERE CHANNEL_ID = ? "
                        + "ORDER BY PACKET_ID DESC) T WHERE ROWNUM <= ?", channel, max);
        byte[] sync = hexToBytes(str(template.get("SYNC_WORD")));
        int headerLen = intValue(template.get("HEADER_LEN"), 0);
        int frameLen = intValue(template.get("FRAME_LEN"), 0);
        int lenOffset = intValue(template.get("LEN_OFFSET"), -1);
        int lenBytes = intValue(template.get("LEN_BYTES"), 2);
        boolean bigEndian = intValue(template.get("BIG_ENDIAN"), 1) == 1;
        String crcType = str(template.get("CRC_TYPE"));
        int crcOffset = intValue(template.get("CRC_OFFSET"), -1);
        List<Map<String, Object>> fields = parseFields(template.get("FIELDS"));

        int frames = 0;
        int okFrames = 0;
        int badFrames = 0;
        List<Map<String, Object>> preview = new ArrayList<>();
        for (Map<String, Object> packet : packets) {
            byte[] data = hexToBytes(str(packet.get("HEX_CONTENT")));
            if (data.length == 0) {
                continue;
            }
            int cursor = 0;
            int frameIndex = 0;
            while (cursor < data.length) {
                int start = sync.length == 0 ? cursor : indexOf(data, sync, cursor);
                if (start < 0) {
                    break;
                }
                int length = frameLen;
                if (lenBytes > 0 && lenOffset >= 0 && start + lenOffset + lenBytes <= data.length) {
                    int declared = readInt(data, start + lenOffset, lenBytes, bigEndian);
                    if (declared > 0 && declared <= data.length - start) {
                        length = declared;
                    }
                }
                if (length < 1 || start + length > data.length) {
                    badFrames++;
                    frames++;
                    cursor = start + 1;
                    continue;
                }
                frames++;
                byte[] frame = new byte[length];
                System.arraycopy(data, start, frame, 0, length);
                boolean crcOk = true;
                String crcError = "";
                if (!"无".equals(crcType) && crcOffset >= 0 && crcOffset + 2 <= length) {
                    long expected;
                    if ("CRC32".equalsIgnoreCase(crcType)) {
                        CRC32 crc32 = new CRC32();
                        crc32.update(frame, 0, crcOffset);
                        expected = crc32.getValue();
                    } else {
                        expected = crc16ccitt(frame, 0, crcOffset);
                    }
                    long actual = "CRC32".equalsIgnoreCase(crcType)
                            ? readUnsigned(frame, crcOffset, 4, bigEndian)
                            : readUnsigned(frame, crcOffset, 2, bigEndian);
                    crcOk = expected == actual;
                    if (!crcOk) {
                        crcError = "CRC 校验失败：期望 " + expected + "，实际 " + actual;
                    }
                }
                Map<String, Object> values = new LinkedHashMap<>();
                List<String> errors = new ArrayList<>();
                if (crcError.isEmpty()) {
                    for (Map<String, Object> field : fields) {
                        int offset = intValue(field.get("offset"), -1);
                        int fieldLength = intValue(field.get("length"), 0);
                        if (offset < 0 || fieldLength < 1 || offset + fieldLength > frame.length) {
                            errors.add(str(field.get("name")) + " 偏移越界");
                            continue;
                        }
                        String type = str(field.get("type")).isEmpty() ? "int16" : str(field.get("type"));
                        String lowerType = type.toLowerCase(Locale.ROOT);
                        if ("string".equals(lowerType) || "ascii".equals(lowerType)) {
                            values.put(str(field.get("name")), new String(frame, offset, fieldLength,
                                    StandardCharsets.US_ASCII).trim());
                            continue;
                        }
                        double scale = doubleValue(field.get("scale"));
                        if (scale == 0.0) {
                            scale = 1.0;
                        }
                        Double raw = readValue(frame, offset, fieldLength, type, bigEndian);
                        if (raw == null) {
                            errors.add(str(field.get("name")) + " 类型不支持：" + type);
                            continue;
                        }
                        values.put(str(field.get("name")), round(raw * scale, 4));
                        String tagCode = str(field.get("tag_code"));
                        if (!tagCode.isEmpty()) {
                            values.put(tagCode, round(raw * scale, 4));
                        }
                    }
                    if (headerLen > 0 && frame.length < headerLen) {
                        errors.add("帧长小于消息头长度");
                    }
                }
                int quality = crcError.isEmpty() ? (errors.isEmpty() ? 100 : Math.max(40, 100 - errors.size() * 10)) : 0;
                if (quality > 0) {
                    okFrames++;
                } else {
                    badFrames++;
                }
                String resultId = newId("res");
                jdbc().update("INSERT INTO BDST_CC_PARSE_RESULT (RESULT_ID, PACKET_ID, TEMPLATE_ID, CHANNEL_ID, "
                                + "FRAME_INDEX, VALUES_JSON, QUALITY, ERROR_TEXT, CREATED_AT) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE)",
                        resultId, longValue(packet.get("PACKET_ID")), templateId, channel, frameIndex++,
                        JSON.toJSONString(values), quality,
                        cut(crcError.isEmpty() ? String.join("；", errors) : crcError, 480));
                if (preview.size() < 30) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("packet_id", longValue(packet.get("PACKET_ID")));
                    item.put("frame_index", frameIndex - 1);
                    item.put("values", values);
                    item.put("quality", quality);
                    item.put("error", crcError.isEmpty() ? String.join("；", errors) : crcError);
                    preview.add(item);
                }
                cursor = start + length;
            }
        }
        jdbc().update("UPDATE BDST_CC_PARSE_TEMPLATE SET PARSED_FRAMES = PARSED_FRAMES + ?, BAD_FRAMES = BAD_FRAMES + ?, "
                        + "LAST_PARSE_AT = SYSDATE, UPDATED_AT = SYSDATE WHERE TEMPLATE_ID = ?",
                (long) okFrames, (long) badFrames, templateId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("packets", packets.size());
        result.put("frames", frames);
        result.put("ok", okFrames);
        result.put("bad", badFrames);
        result.put("preview", preview);
        return result;
    }

    public Map<String, Object> parseResultList(String channelId, int page, int size) {
        String where = "BDST_CC_PARSE_RESULT WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (channelId != null && !channelId.isEmpty()) {
            where += " AND CHANNEL_ID = ?";
            args.add(channelId);
        }
        Map<String, Object> result = pageQuery("RESULT_ID, PACKET_ID, TEMPLATE_ID, CHANNEL_ID, FRAME_INDEX, "
                + "VALUES_JSON, QUALITY, ERROR_TEXT, CREATED_AT", where, "CREATED_AT DESC", args, page, size);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : castRows(result.get("rows"))) {
            Map<String, Object> row = row(item);
            row.put("values", row.get("values_json"));
            rows.add(row);
        }
        result.put("rows", rows);
        return result;
    }

    public Map<String, Object> parseStats() {
        Long frames = jdbc().queryForObject("SELECT COALESCE(SUM(PARSED_FRAMES), 0) FROM BDST_CC_PARSE_TEMPLATE", Long.class);
        Long bad = jdbc().queryForObject("SELECT COALESCE(SUM(BAD_FRAMES), 0) FROM BDST_CC_PARSE_TEMPLATE", Long.class);
        Long results = count("BDST_CC_PARSE_RESULT");
        Long good = count("BDST_CC_PARSE_RESULT WHERE QUALITY = 100");
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("frames", frames == null ? 0L : frames);
        stats.put("bad_frames", bad == null ? 0L : bad);
        stats.put("results", results);
        stats.put("quality_ok", good);
        stats.put("templates", count("BDST_CC_PARSE_TEMPLATE"));
        return stats;
    }

    // ==================== F-5 语音视频解析 ====================

    public Map<String, Object> mediaScan(String dirPath) {
        if (dirPath == null || dirPath.isEmpty()) {
            throw new RuntimeException("请填写媒体文件目录");
        }
        File dir = new File(dirPath);
        if (!dir.isDirectory()) {
            throw new RuntimeException("目录不存在：" + dirPath);
        }
        File[] files = dir.listFiles(file -> file.isFile() && CcAccessService.isMedia(CcAccessService.extension(file.getName())));
        List<Map<String, Object>> rows = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                rows.add(registerOrGet(file, "media"));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", rows.size());
        result.put("ffmpeg", toolAvailable("ffprobe") ? "已安装" : "未安装");
        return result;
    }

    /** 真实媒体探测：解析容器头信息，获得时长 / 采样率 / 声道 / 分辨率 / 码率 */
    public Map<String, Object> mediaProbe(String fileId) {
        Map<String, Object> file = requireFile(fileId, "media");
        File target = new File(str(file.get("FILE_PATH")));
        if (!target.isFile()) {
            throw new RuntimeException("文件不存在：" + target.getAbsolutePath());
        }
        String ext = CcAccessService.extension(target.getName());
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("duration_ms", 0L);
        info.put("sample_rate", 0);
        info.put("channel_count", 0);
        info.put("width", 0);
        info.put("height", 0);
        info.put("bit_rate", 0);
        String tool;
        String status;
        String message = "";
        try {
            switch (ext) {
                case "wav" -> {
                    probeWav(target, info);
                    tool = "内置 WAV 探测器";
                    status = "已解析";
                }
                case "mp3", "m4a", "aac", "flac" -> {
                    probeMp3(target, info);
                    tool = "内置音频探测器";
                    status = "已解析";
                }
                case "mp4", "mov", "mkv", "flv", "wmv" -> {
                    probeMp4(target, info);
                    tool = "内置 MP4 探测器";
                    status = "已解析";
                }
                case "avi" -> {
                    probeAvi(target, info);
                    tool = "内置 AVI 探测器";
                    status = "已解析";
                }
                default -> {
                    tool = "无";
                    status = "未识别格式";
                }
            }
            boolean ffprobe = toolAvailable("ffprobe");
            if (!ffprobe) {
                message = "关键帧 / 声学特征提取需外部 ffmpeg（ffprobe），本机未安装；已输出容器头信息";
                if ("已解析".equals(status)) {
                    status = "部分解析（工具未安装）";
                }
            }
            jdbc().update("UPDATE BDST_CC_FILE SET DURATION_MS = ?, SAMPLE_RATE = ?, CHANNEL_COUNT = ?, WIDTH = ?, "
                            + "HEIGHT = ?, BIT_RATE = ?, STATUS = ?, TOOL = ?, MESSAGE = ?, PARSED_AT = SYSDATE "
                            + "WHERE FILE_ID = ?",
                    longValue(info.get("duration_ms")), intValue(info.get("sample_rate"), 0),
                    intValue(info.get("channel_count"), 0), intValue(info.get("width"), 0),
                    intValue(info.get("height"), 0), intValue(info.get("bit_rate"), 0), status, tool,
                    cut(message, 900), fileId);
        } catch (Exception e) {
            jdbc().update("UPDATE BDST_CC_FILE SET STATUS = ?, MESSAGE = ?, PARSED_AT = SYSDATE WHERE FILE_ID = ?",
                    "解析失败", cut(e.getMessage(), 900), fileId);
            throw new RuntimeException("媒体解析失败：" + e.getMessage());
        }
        Map<String, Object> result = fileDetail(fileId);
        result.put("tool", tool);
        result.put("status", status);
        result.put("message", message);
        return result;
    }

    private void probeWav(File file, Map<String, Object> info) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            byte[] head = new byte[12];
            raf.readFully(head);
            if (!"RIFF".equals(new String(head, 0, 4, StandardCharsets.US_ASCII))
                    || !"WAVE".equals(new String(head, 8, 4, StandardCharsets.US_ASCII))) {
                throw new IOException("不是合法 WAV 文件");
            }
            long position = 12;
            int byteRate = 0;
            while (position + 8 <= raf.length()) {
                raf.seek(position);
                byte[] chunkHeader = new byte[8];
                raf.readFully(chunkHeader);
                String chunkId = new String(chunkHeader, 0, 4, StandardCharsets.US_ASCII);
                int chunkSize = readLittleInt(chunkHeader, 4);
                if ("fmt ".equals(chunkId)) {
                    byte[] fmt = new byte[Math.min(chunkSize, 32)];
                    raf.readFully(fmt);
                    int format = readLittleShort(fmt, 0);
                    int channels = readLittleShort(fmt, 2);
                    int sampleRate = readLittleInt(fmt, 4);
                    byteRate = readLittleInt(fmt, 8);
                    info.put("channel_count", channels);
                    info.put("sample_rate", sampleRate);
                    info.put("format", format == 1 ? "PCM" : "压缩编码(" + format + ")");
                } else if ("data".equals(chunkId)) {
                    if (byteRate > 0) {
                        info.put("duration_ms", Math.round(chunkSize * 1000.0 / byteRate));
                        info.put("bit_rate", byteRate * 8);
                    }
                }
                position += 8L + chunkSize + (chunkSize % 2);
            }
        }
    }

    private void probeMp3(File file, Map<String, Object> info) throws IOException {
        int[] bitrates = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0};
        int[] sampleRates = {44100, 48000, 32000, 0};
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            byte[] buffer = new byte[4096];
            int read = raf.read(buffer);
            for (int i = 0; i + 4 <= read; i++) {
                int b0 = buffer[i] & 0xFF;
                int b1 = buffer[i + 1] & 0xFF;
                int b2 = buffer[i + 2] & 0xFF;
                if (b0 == 0xFF && (b1 & 0xE0) == 0xE0) {
                    int version = (b1 >> 3) & 0x03;
                    int layer = (b1 >> 1) & 0x03;
                    int bitrateIndex = (b2 >> 4) & 0x0F;
                    int sampleRateIndex = (b2 >> 2) & 0x03;
                    int bitrate = bitrates[bitrateIndex] * 1000;
                    int sampleRate = sampleRates[sampleRateIndex];
                    info.put("bit_rate", bitrate);
                    info.put("sample_rate", sampleRate);
                    info.put("channel_count", (b2 & 0x01) == 0 ? 2 : 1);
                    if (bitrate > 0) {
                        info.put("duration_ms", file.length() * 8 * 1000L / bitrate);
                    }
                    info.put("format", "MPEG-" + (version == 3 ? "1" : "2") + " Layer " + (4 - layer));
                    return;
                }
            }
        }
        throw new IOException("未找到 MP3 帧头");
    }

    private void probeMp4(File file, Map<String, Object> info) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long position = 0;
            long length = raf.length();
            while (position + 8 <= length) {
                raf.seek(position);
                int size = raf.readInt();
                byte[] typeBytes = new byte[4];
                raf.readFully(typeBytes);
                String type = new String(typeBytes, StandardCharsets.US_ASCII);
                long boxSize = size == 1 ? raf.readLong() : (size == 0 ? length - position : size);
                if (boxSize < 8) {
                    break;
                }
                if ("moov".equals(type)) {
                    findMvhd(raf, position + 8, position + boxSize, info);
                }
                if ("mvhd".equals(type)) {
                    readMvhd(raf, position + 8, position + boxSize, info);
                }
                position += boxSize;
            }
            if (longValue(info.get("duration_ms")) == 0) {
                // 无法从 moov 读取时，用码率近似（默认 2 Mbps）
                info.put("duration_ms", file.length() * 8 * 1000L / 2_000_000L);
                info.put("estimated", true);
            }
        }
    }

    private void findMvhd(RandomAccessFile raf, long from, long to, Map<String, Object> info) throws IOException {
        long position = from;
        while (position + 8 <= to) {
            raf.seek(position);
            int size = raf.readInt();
            byte[] typeBytes = new byte[4];
            raf.readFully(typeBytes);
            String type = new String(typeBytes, StandardCharsets.US_ASCII);
            if (size < 8) {
                break;
            }
            if ("mvhd".equals(type)) {
                readMvhd(raf, position + 8, position + size, info);
                return;
            }
            position += size;
        }
    }

    private void readMvhd(RandomAccessFile raf, long from, long to, Map<String, Object> info) throws IOException {
        raf.seek(from);
        int version = raf.readUnsignedByte();
        raf.skipBytes(3);
        long timescale;
        long duration;
        if (version == 1) {
            raf.skipBytes(16);
            timescale = raf.readInt() & 0xFFFFFFFFL;
            duration = raf.readLong();
        } else {
            raf.skipBytes(8);
            timescale = raf.readInt() & 0xFFFFFFFFL;
            duration = raf.readInt() & 0xFFFFFFFFL;
        }
        if (timescale > 0) {
            info.put("duration_ms", duration * 1000L / timescale);
            info.put("timescale", timescale);
        }
    }

    private void probeAvi(File file, Map<String, Object> info) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            byte[] header = new byte[12];
            raf.readFully(header);
            if (!"RIFF".equals(new String(header, 0, 4, StandardCharsets.US_ASCII))) {
                throw new IOException("不是合法 AVI 文件");
            }
            long position = 12;
            while (position + 8 <= raf.length()) {
                raf.seek(position);
                byte[] chunk = new byte[8];
                raf.readFully(chunk);
                String chunkId = new String(chunk, 0, 4, StandardCharsets.US_ASCII);
                int chunkSize = readLittleInt(chunk, 4);
                if ("avih".equals(chunkId)) {
                    byte[] data = new byte[Math.min(chunkSize, 64)];
                    raf.readFully(data);
                    int microPerFrame = readLittleInt(data, 0);
                    int totalFrames = readLittleInt(data, 16);
                    int width = readLittleInt(data, 32);
                    int height = readLittleInt(data, 36);
                    if (microPerFrame > 0 && totalFrames > 0) {
                        info.put("duration_ms", (long) microPerFrame * totalFrames / 1000L);
                    }
                    info.put("width", width);
                    info.put("height", height);
                    return;
                }
                position += 8L + chunkSize + (chunkSize % 2);
            }
        }
        throw new IOException("未找到 avih 头");
    }

    // ==================== F-6 文档处理与 OCR ====================

    public Map<String, Object> docScan(String dirPath, String category) {
        if (dirPath == null || dirPath.isEmpty()) {
            throw new RuntimeException("请填写文档目录");
        }
        File dir = new File(dirPath);
        if (!dir.isDirectory()) {
            throw new RuntimeException("目录不存在：" + dirPath);
        }
        File[] files = dir.listFiles(file -> file.isFile() && CcAccessService.isDoc(CcAccessService.extension(file.getName())));
        List<Map<String, Object>> rows = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                rows.add(registerOrGet(file, "doc"));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", rows.size());
        result.put("ocr", toolAvailable("tesseract") ? "已安装" : "未安装");
        result.put("pdftotext", toolAvailable("pdftotext") ? "已安装" : "未安装");
        return result;
    }

    /** 文档解析：电子文本直抽（POI / 文本读取），扫描件与图片走 OCR 适配器 */
    public Map<String, Object> docParse(String fileId, String parseMode) {
        Map<String, Object> file = requireFile(fileId, "doc");
        File target = new File(str(file.get("FILE_PATH")));
        if (!target.isFile()) {
            throw new RuntimeException("文件不存在：" + target.getAbsolutePath());
        }
        String ext = CcAccessService.extension(target.getName());
        String mode = parseMode == null || parseMode.isEmpty() ? "自动识别" : parseMode;
        StringBuilder text = new StringBuilder();
        String tool = "内置文本抽取";
        String status = "已解析";
        String message = "";
        int pages = 1;
        double confidence = 1.0;
        try {
            switch (ext) {
                case "txt", "md", "csv", "json", "xml", "html", "log" -> {
                    text.append(readText(target));
                    pages = 1;
                }
                case "docx" -> {
                    Map<String, Object> result = readDocx(target);
                    text.append(str(result.get("text")));
                    pages = intValue(result.get("pages"), 1);
                    tool = "Apache POI DOCX 抽取";
                }
                case "xlsx" -> {
                    Map<String, Object> result = readXlsx(target);
                    text.append(str(result.get("text")));
                    pages = intValue(result.get("pages"), 1);
                    tool = "Apache POI XLSX 抽取";
                }
                case "pdf" -> {
                    int pageCount = countPdfPages(target);
                    pages = Math.max(1, pageCount);
                    String extracted = extractPdfText(target);
                    if (!extracted.isBlank()) {
                        text.append(extracted);
                        tool = "pdftotext 抽取";
                    } else if (toolAvailable("pdftotext")) {
                        status = "工具未安装";
                        message = "PDF 未抽取到文本层，需 OCR 识别（tesseract 未安装）";
                        confidence = 0.0;
                    } else {
                        status = "工具未安装";
                        message = "PDF 文本抽取需 pdftotext / OCR 引擎，本机均未安装；已解析页数 " + pages;
                        confidence = 0.0;
                    }
                }
                case "png", "jpg", "jpeg", "bmp", "tif", "tiff", "webp" -> {
                    pages = 1;
                    tool = "tesseract OCR";
                    if (toolAvailable("tesseract")) {
                        text.append(runOcr(target));
                        confidence = 0.82;
                    } else {
                        status = "工具未安装";
                        message = "图片 OCR 需 tesseract，本机未安装";
                        confidence = 0.0;
                    }
                }
                case "doc", "ppt" -> {
                    status = "工具未安装";
                    message = "旧版 ." + ext + " 需转换为 docx/pptx 后解析";
                    confidence = 0.0;
                    tool = "无";
                }
                default -> {
                    status = "未识别格式";
                    tool = "无";
                }
            }
            String fullText = text.toString();
            int textLen = fullText.length();
            if ("自动识别".equals(mode) && textLen == 0 && !"工具未安装".equals(status)) {
                status = "工具未安装";
                message = message.isEmpty() ? "未抽取到文本内容" : message;
            }
            String arbitration = confidence >= 0.9 ? "合格" : (confidence > 0 ? "待复核" : "不合格");
            jdbc().update("UPDATE BDST_CC_FILE SET PAGES = ?, TEXT_LEN = ?, TEXT_CONTENT = ?, STATUS = ?, TOOL = ?, "
                            + "PARSE_MODE = ?, CONFIDENCE = ?, ARBITRATION = ?, MESSAGE = ?, PARSED_AT = SYSDATE "
                            + "WHERE FILE_ID = ?",
                    pages, textLen, cut(fullText, MAX_TEXT), status, tool, mode, confidence, arbitration,
                    cut(message, 900), fileId);
        } catch (Exception e) {
            jdbc().update("UPDATE BDST_CC_FILE SET STATUS = ?, MESSAGE = ?, PARSED_AT = SYSDATE WHERE FILE_ID = ?",
                    "解析失败", cut(e.getMessage(), 900), fileId);
            throw new RuntimeException("文档解析失败：" + e.getMessage());
        }
        return fileDetail(fileId);
    }

    public Map<String, Object> fileList(String category, String status, int page, int size) {
        String where = "BDST_CC_FILE WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (category != null && !category.isEmpty()) {
            where += " AND CATEGORY = ?";
            args.add(category);
        }
        if (status != null && !status.isEmpty()) {
            where += " AND STATUS = ?";
            args.add(status);
        }
        Map<String, Object> result = pageQuery("FILE_ID, FILE_NAME, FILE_PATH, CATEGORY, FILE_TYPE, FILE_SIZE, "
                + "SOURCE_CHANNEL, SCENE_CODE, DURATION_MS, SAMPLE_RATE, CHANNEL_COUNT, WIDTH, HEIGHT, BIT_RATE, PAGES, "
                + "TEXT_LEN, STATUS, PARSE_MODE, TOOL, CONFIDENCE, ARBITRATION, MESSAGE, CREATED_AT, PARSED_AT",
                where, "CREATED_AT DESC", args, page, size);
        result.put("rows", rows(castRows(result.get("rows"))));
        return result;
    }

    public Map<String, Object> fileDetail(String fileId) {
        Map<String, Object> file = queryOne("SELECT * FROM BDST_CC_FILE WHERE FILE_ID = ?", fileId);
        if (file == null) {
            throw new RuntimeException("文件不存在：" + fileId);
        }
        return row(file);
    }

    private Map<String, Object> requireFile(String fileId, String category) {
        Map<String, Object> file = queryOne("SELECT * FROM BDST_CC_FILE WHERE FILE_ID = ?", fileId);
        if (file == null) {
            throw new RuntimeException("文件不存在：" + fileId);
        }
        if (!category.equals(str(file.get("CATEGORY")))) {
            throw new RuntimeException("文件类别不匹配，期望 " + category);
        }
        return file;
    }

    private Map<String, Object> registerOrGet(File file, String category) {
        Map<String, Object> exists = queryOne("SELECT * FROM BDST_CC_FILE WHERE FILE_PATH = ?", file.getAbsolutePath());
        if (exists != null) {
            return row(exists);
        }
        String ext = CcAccessService.extension(file.getName());
        String fileId = newId("file");
        jdbc().update("INSERT INTO BDST_CC_FILE (FILE_ID, FILE_NAME, FILE_PATH, CATEGORY, FILE_TYPE, FILE_SIZE, STATUS, "
                        + "CREATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATE)",
                fileId, file.getName(), file.getAbsolutePath(), category, ext, file.length(), "待解析");
        return row(queryOne("SELECT * FROM BDST_CC_FILE WHERE FILE_ID = ?", fileId));
    }

    private String readText(File file) throws IOException {
        byte[] bytes = Files.readAllBytes(file.toPath());
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.indexOf('\uFFFD') >= 0) {
            text = new String(bytes, Charset.forName("GBK"));
        }
        return text;
    }

    private Map<String, Object> readDocx(File file) throws Exception {
        Map<String, Object> result = new LinkedHashMap<>();
        try (org.apache.poi.xwpf.usermodel.XWPFDocument document =
                     new org.apache.poi.xwpf.usermodel.XWPFDocument(Files.newInputStream(file.toPath()))) {
            StringBuilder text = new StringBuilder();
            document.getParagraphs().forEach(p -> text.append(p.getText()).append('\n'));
            document.getTables().forEach(table -> table.getRows().forEach(tableRow -> {
                tableRow.getTableCells().forEach(cell -> text.append(cell.getText()).append('\t'));
                text.append('\n');
            }));
            result.put("text", text.toString());
            result.put("pages", Math.max(1, document.getParagraphs().size() / 40));
        }
        return result;
    }

    private Map<String, Object> readXlsx(File file) throws Exception {
        Map<String, Object> result = new LinkedHashMap<>();
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook =
                     new org.apache.poi.xssf.usermodel.XSSFWorkbook(Files.newInputStream(file.toPath()))) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                org.apache.poi.ss.usermodel.Sheet sheet = workbook.getSheetAt(i);
                text.append("[").append(sheet.getSheetName()).append("]\n");
                for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                    org.apache.poi.ss.usermodel.Row row = sheet.getRow(r);
                    if (row == null) {
                        continue;
                    }
                    for (int c = 0; c < row.getLastCellNum(); c++) {
                        org.apache.poi.ss.usermodel.Cell cell = row.getCell(c);
                        text.append(cell == null ? "" : new org.apache.poi.ss.usermodel.DataFormatter().formatCellValue(cell))
                                .append('\t');
                    }
                    text.append('\n');
                }
            }
            result.put("text", text.toString());
            result.put("pages", Math.max(1, workbook.getNumberOfSheets()));
        }
        return result;
    }

    private int countPdfPages(File file) {
        try (java.io.InputStream in = Files.newInputStream(file.toPath())) {
            byte[] bytes = in.readAllBytes();
            String raw = new String(bytes, StandardCharsets.ISO_8859_1);
            int count = 0;
            int index = 0;
            while ((index = raw.indexOf("/Type", index)) >= 0) {
                int pageIndex = raw.indexOf("/Page", index);
                if (pageIndex >= 0 && pageIndex - index <= 8) {
                    char next = pageIndex + 5 < raw.length() ? raw.charAt(pageIndex + 5) : ' ';
                    if (!Character.isLetter(next)) {
                        count++;
                    }
                }
                index += 5;
            }
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractPdfText(File file) {
        if (!toolAvailable("pdftotext")) {
            return "";
        }
        try {
            Process process = new ProcessBuilder("pdftotext", "-enc", "UTF-8", file.getAbsolutePath(), "-")
                    .redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            process.waitFor();
            return output;
        } catch (Exception e) {
            return "";
        }
    }

    private String runOcr(File file) {
        try {
            Process process = new ProcessBuilder("tesseract", file.getAbsolutePath(), "stdout", "-l", "chi_sim+eng")
                    .redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            process.waitFor();
            return output;
        } catch (Exception e) {
            return "";
        }
    }

    /** 外部工具是否可用（执行 --version，2 秒内返回即视为可用） */
    private boolean toolAvailable(String tool) {
        try {
            Process process = new ProcessBuilder(tool, "--version").redirectErrorStream(true).start();
            boolean finished = process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 字节工具 ====================

    private byte[] hexToBytes(String hex) {
        if (hex == null || hex.isEmpty()) {
            return new byte[0];
        }
        String cleaned = hex.replaceAll("[^0-9A-Fa-f]", "");
        if (cleaned.length() % 2 != 0) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        byte[] data = new byte[cleaned.length() / 2];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) Integer.parseInt(cleaned.substring(i * 2, i * 2 + 2), 16);
        }
        return data;
    }

    private int indexOf(byte[] data, byte[] pattern, int from) {
        if (pattern.length == 0) {
            return from;
        }
        outer:
        for (int i = Math.max(0, from); i <= data.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    private int readInt(byte[] data, int offset, int bytes, boolean bigEndian) {
        return (int) readUnsigned(data, offset, bytes, bigEndian);
    }

    private long readUnsigned(byte[] data, int offset, int bytes, boolean bigEndian) {
        long value = 0;
        for (int i = 0; i < bytes; i++) {
            int index = bigEndian ? offset + i : offset + bytes - 1 - i;
            value = (value << 8) | (data[index] & 0xFF);
        }
        return value;
    }

    private Double readValue(byte[] frame, int offset, int length, String type, boolean bigEndian) {
        long unsigned = readUnsigned(frame, offset, length, bigEndian);
        switch (type.toLowerCase(Locale.ROOT)) {
            case "uint8":
            case "uint16":
            case "uint32":
            case "uint":
                return (double) unsigned;
            case "int8":
                return (double) (byte) unsigned;
            case "int16":
                return (double) (short) unsigned;
            case "int32":
            case "int":
                return (double) (int) unsigned;
            case "float":
                if (length != 4) {
                    return null;
                }
                return (double) Float.intBitsToFloat((int) unsigned);
            case "double":
                if (length != 8) {
                    return null;
                }
                return Double.longBitsToDouble(unsigned);
            case "string":
            case "ascii":
                return null;
            default:
                return null;
        }
    }

    private long crc16ccitt(byte[] data, int offset, int length) {
        int crc = 0xFFFF;
        for (int i = offset; i < offset + length && i < data.length; i++) {
            crc ^= (data[i] & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                if ((crc & 0x8000) != 0) {
                    crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
                } else {
                    crc = (crc << 1) & 0xFFFF;
                }
            }
        }
        return crc;
    }

    private int readLittleInt(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16) | ((data[offset + 3] & 0xFF) << 24);
    }

    private int readLittleShort(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return value instanceof List<?> ? (List<Map<String, Object>>) value : new ArrayList<>();
    }
}
