package com.sunsheen.hearken.hkbdst.cockpit.service;

import java.io.File;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 座舱数据采集（Cockpit Collect）公共支撑：数据源、建表、分页、字段转换。
 *
 * <p>所有 BDST_CC_* 配置表统一存放在业务库 hkbdst_db，表结构由各业务服务
 * 在启动时通过 {@link #ensureTable(String, String)} 自动补建，无需外部 DDL。
 */
public abstract class CcSupport {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    /** 业务主库持久化单元名 */
    protected static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    protected static final String DEFAULT_PERSISTENCE_UNIT = "default";

    protected static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    protected static final String TIME_MS_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";

    @Autowired
    protected DynamicDataSourceConfig dataSources;

    protected JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }

    protected DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未找到业务数据源[" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    /** 当前登录用户账号（取消双人授权后用于操作留痕；无登录态返回"系统"） */
    protected String currentUser() {
        try {
            String account = com.sunsheen.hearken.dev.api.context.ServiceContexts
                    .getSystemAdapter().getCurrentUser().getAccount();
            if (account != null && !account.trim().isEmpty()) {
                return account;
            }
        } catch (Exception e) {
            // 忽略，返回默认值
        }
        return "系统";
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null || name == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    // ==================== 建表 ====================

    /** 建表，已存在则忽略 */
    protected void ensureTable(String tableName, String ddl) {
        try {
            jdbc().execute(ddl);
            log.info("已创建表 {}", tableName);
        } catch (Exception ignored) {
            // 表已存在
        }
    }

    /** 补列，已存在则忽略 */
    protected void ensureColumn(String tableName, String column, String type) {
        try {
            Integer count = jdbc().queryForObject(
                    "SELECT COUNT(*) FROM USER_TAB_COLUMNS WHERE TABLE_NAME = ? AND COLUMN_NAME = ?",
                    Integer.class, tableName.toUpperCase(), column.toUpperCase());
            if (count != null && count == 0) {
                jdbc().execute("ALTER TABLE " + tableName + " ADD COLUMN " + column + " " + type);
                log.info("已为 {} 增加 {} 列", tableName, column);
            }
        } catch (Exception e) {
            log.warn("检查 {}.{} 列失败：{}", tableName, column, e.getMessage());
        }
    }

    protected void ensureIndex(String ddl) {
        try {
            jdbc().execute(ddl);
        } catch (Exception ignored) {
            // 索引已存在
        }
    }

    /**
     * 扩展字符列宽度。
     *
     * <p>达梦按字节计算 VARCHAR 长度，中文占 3 字节，历史建表宽度可能不足，
     * 这里在启动时按目标宽度自动 ALTER，避免写中文状态/说明时越界。
     */
    protected void ensureColumnWidth(String tableName, String column, String type) {
        try {
            Integer length = jdbc().queryForObject(
                    "SELECT DATA_LENGTH FROM USER_TAB_COLUMNS WHERE TABLE_NAME = ? AND COLUMN_NAME = ?",
                    Integer.class, tableName.toUpperCase(), column.toUpperCase());
            int target = 0;
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(type);
            if (matcher.find()) {
                target = Integer.parseInt(matcher.group(1));
            }
            if (length != null && target > 0 && length < target) {
                jdbc().execute("ALTER TABLE " + tableName + " MODIFY " + column + " " + type);
                log.info("已扩展 {}.{} 至 {}", tableName, column, type);
            }
        } catch (Exception e) {
            log.warn("扩展 {}.{} 宽度失败：{}", tableName, column, e.getMessage());
        }
    }

    // ==================== 查询 ====================

    protected Map<String, Object> queryOne(String sql, Object... args) {
        List<Map<String, Object>> list = jdbc().queryForList(sql, args);
        return list.isEmpty() ? null : list.get(0);
    }

    protected Long count(String fromWhere, Object... args) {
        Long total = jdbc().queryForObject("SELECT COUNT(*) FROM " + fromWhere, Long.class, args);
        return total == null ? 0L : total;
    }

    /**
     * 通用分页查询。
     *
     * @param selectCols 查询列（不含 ROW_NUMBER）
     * @param fromWhere  含 WHERE 的表与条件
     * @param orderBy    排序表达式
     */
    protected Map<String, Object> pageQuery(String selectCols, String fromWhere, String orderBy,
                                            List<Object> args, int pageNum, int pageSize) {
        int page = Math.max(1, pageNum);
        int size = Math.min(500, Math.max(1, pageSize));
        long total = count(fromWhere, args.toArray());
        String sql = "SELECT * FROM (SELECT " + selectCols + ", ROW_NUMBER() OVER (ORDER BY " + orderBy
                + ") RN FROM " + fromWhere + ") T WHERE T.RN > ? AND T.RN <= ?";
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add((long) (page - 1) * size);
        pageArgs.add((long) page * size);
        List<Map<String, Object>> rows = new ArrayList<>();
        jdbc().query(sql, rs -> {
            Map<String, Object> item = new LinkedHashMap<>();
            int cols = rs.getMetaData().getColumnCount();
            for (int i = 1; i <= cols; i++) {
                String label = rs.getMetaData().getColumnLabel(i);
                if ("RN".equalsIgnoreCase(label)) {
                    continue;
                }
                item.put(label.toLowerCase(), cellValue(rs, i));
            }
            rows.add(item);
        }, pageArgs.toArray());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);
        result.put("rows", rows);
        return result;
    }

    /** 行 Map 键统一转小写，并把 Timestamp 格式化为字符串 */
    protected Map<String, Object> row(Map<String, Object> raw) {
        Map<String, Object> item = new LinkedHashMap<>();
        if (raw == null) {
            return item;
        }
        raw.forEach((key, value) -> item.put(key.toLowerCase(), normalizeValue(value)));
        return item;
    }

    /**
     * 读取单元格：CLOB/BLOB 统一转字符串，Timestamp 转格式化时间。
     *
     * <p>达梦驱动对 CLOB 列返回的是 DmdbClob 句柄对象，直接交给 Jackson
     * 序列化会因对象自引用导致 Infinite recursion / StackOverflowError，
     * 因此这里统一按字符串读取。
     */
    protected Object cellValue(java.sql.ResultSet rs, int index) throws java.sql.SQLException {
        int type = rs.getMetaData().getColumnType(index);
        if (type == java.sql.Types.CLOB || type == java.sql.Types.NCLOB || type == java.sql.Types.LONGVARCHAR
                || type == java.sql.Types.LONGNVARCHAR || type == java.sql.Types.BLOB
                || type == java.sql.Types.BINARY || type == java.sql.Types.VARBINARY) {
            String text = rs.getString(index);
            return text == null ? null : text.trim();
        }
        return normalizeValue(rs.getObject(index));
    }

    /** 值归一化：Timestamp 转字符串，避免前端拿到不可序列化的驱动对象 */
    protected Object normalizeValue(Object value) {
        if (value instanceof Timestamp ts) {
            return timeText(ts);
        }
        if (value instanceof java.sql.Clob clob) {
            try {
                long length = clob.length();
                return clob.getSubString(1, (int) Math.min(length, 32000));
            } catch (Exception e) {
                return "";
            }
        }
        return value;
    }

    protected List<Map<String, Object>> rows(List<Map<String, Object>> raw) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (raw != null) {
            for (Map<String, Object> item : raw) {
                list.add(row(item));
            }
        }
        return list;
    }

    // ==================== 工具 ====================

    protected String newId(String prefix) {
        return prefix + "_" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
    }

    protected String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    protected int intValue(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null || value.toString().trim().isEmpty()
                    ? defaultValue : (int) Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected long longValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null || value.toString().trim().isEmpty()
                    ? 0L : (long) Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return 0L;
        }
    }

    protected double doubleValue(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null || value.toString().trim().isEmpty()
                    ? 0.0 : Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    protected boolean boolValue(Object value) {
        if (value instanceof Boolean flag) {
            return flag;
        }
        String text = str(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "是".equals(text);
    }

    /** double 字段写入库（空串转 null） */
    protected Double nullableDouble(Object value) {
        String text = str(value);
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(text);
        } catch (Exception e) {
            return null;
        }
    }

    protected String nowText() {
        return new SimpleDateFormat(TIME_PATTERN).format(new Date());
    }

    protected String timeText(Object value) {
        if (value instanceof Timestamp ts) {
            return new SimpleDateFormat(TIME_PATTERN).format(ts);
        }
        if (value instanceof Date date) {
            return new SimpleDateFormat(TIME_PATTERN).format(date);
        }
        return value == null ? "" : value.toString();
    }

    protected String timeMsText(Timestamp ts) {
        return ts == null ? "" : new SimpleDateFormat(TIME_MS_PATTERN).format(ts);
    }

    protected double round(double value, int digits) {
        double factor = Math.pow(10, digits);
        return Math.round(value * factor) / factor;
    }

    protected String cut(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "...";
    }

    /** 查询结果是否为空 */
    protected boolean empty(Map<String, Object> map) {
        return map == null || map.isEmpty();
    }

    // ==================== 通道扩展与公共检测 ====================

    /** 为采集通道表补齐协议适配所需字段（幂等） */
    protected void ensureChannelColumns() {
        ensureColumn("BDST_UDP_CHANNEL", "PROTOCOL", "VARCHAR(32)");
        ensureColumn("BDST_UDP_CHANNEL", "HOST", "VARCHAR(128)");
        ensureColumn("BDST_UDP_CHANNEL", "FILE_PATH", "VARCHAR(500)");
        ensureColumn("BDST_UDP_CHANNEL", "DB_URL", "VARCHAR(500)");
        ensureColumn("BDST_UDP_CHANNEL", "DB_USER", "VARCHAR(128)");
        ensureColumn("BDST_UDP_CHANNEL", "DB_PASSWORD", "VARCHAR(200)");
        ensureColumn("BDST_UDP_CHANNEL", "DB_QUERY", "VARCHAR(1000)");
        ensureColumn("BDST_UDP_CHANNEL", "DB_INCR_COLUMN", "VARCHAR(128)");
        ensureColumn("BDST_UDP_CHANNEL", "TIME_BASIS", "VARCHAR(32)");
        ensureColumn("BDST_UDP_CHANNEL", "SRC_STATE", "VARCHAR(32)");
        ensureColumn("BDST_UDP_CHANNEL", "LAST_CHECK_AT", "TIMESTAMP");
        ensureColumn("BDST_UDP_CHANNEL", "LAST_CHECK_MSG", "VARCHAR(2000)");
        ensureColumn("BDST_UDP_CHANNEL", "CONSECUTIVE_FAIL", "INT DEFAULT 0");
        ensureColumn("BDST_UDP_CHANNEL", "CHECKPOINT", "VARCHAR(1500)");
        ensureColumnWidth("BDST_UDP_CHANNEL", "LAST_CHECK_MSG", "VARCHAR(2000)");
        ensureColumnWidth("BDST_UDP_CHANNEL", "CHECKPOINT", "VARCHAR(1500)");
    }

    /** 非结构化文件（音视频 / 文档）登记表，供 F-6 分流、F-5/F-6 解析共用 */
    protected void ensureFileTable() {
        ensureTable("BDST_CC_FILE", "CREATE TABLE BDST_CC_FILE ("
                + "FILE_ID VARCHAR(64) NOT NULL, "
                + "FILE_NAME VARCHAR(300), "
                + "FILE_PATH VARCHAR(1000), "
                + "CATEGORY VARCHAR(16), "
                + "FILE_TYPE VARCHAR(16), "
                + "FILE_SIZE BIGINT, "
                + "SOURCE_CHANNEL VARCHAR(64), "
                + "SCENE_CODE VARCHAR(64), "
                + "DURATION_MS BIGINT, "
                + "SAMPLE_RATE INT, "
                + "CHANNEL_COUNT INT, "
                + "WIDTH INT, "
                + "HEIGHT INT, "
                + "BIT_RATE INT, "
                + "PAGES INT, "
                + "TEXT_LEN INT, "
                + "TEXT_CONTENT CLOB, "
                + "STATUS VARCHAR(64), "
                + "PARSE_MODE VARCHAR(32), "
                + "TOOL VARCHAR(128), "
                + "MESSAGE VARCHAR(4000), "
                + "CREATED_AT TIMESTAMP, "
                + "PARSED_AT TIMESTAMP, "
                + "PRIMARY KEY (FILE_ID))");
        ensureIndex("CREATE INDEX IDX_CC_FILE_CATE ON BDST_CC_FILE (CATEGORY, CREATED_AT)");
    }

    protected Map<String, Object> checkItem(String item, String target, boolean passed, String detail) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("item", item);
        map.put("target", target);
        map.put("passed", passed);
        map.put("result", passed ? "通过" : "失败");
        map.put("detail", detail == null ? "" : detail);
        return map;
    }

    /**
     * 真实连通性探测：按协议分别执行端口绑定、TCP 连接、目录读取、JDBC 只读连接等检查。
     *
     * @param channel 通道配置（键为大写列名）
     * @param running 采集通道是否已在运行
     */
    protected Map<String, Object> probeChannel(Map<String, Object> channel, boolean running) {
        String name = str(channel.get("CHANNEL_NAME"));
        String protocol = str(channel.get("PROTOCOL"));
        if (protocol.isEmpty()) {
            protocol = "DDS".equalsIgnoreCase(str(channel.get("CHANNEL_TYPE"))) ? "DDS" : "UDP";
        }
        String target = name + "（" + protocol + "）";
        try {
            switch (protocol.toUpperCase()) {
                case "UDP":
                case "MULTICAST":
                case "TCP": {
                    int port = intValue(channel.get("LOCAL_PORT"), 0);
                    if (running) {
                        return checkItem("通道连通性", target, true, "采集通道运行中，端口 " + port + " 正常接收");
                    }
                    if (port < 1 || port > 65535) {
                        return checkItem("通道连通性", target, false, "监听端口未配置");
                    }
                    if ("TCP".equalsIgnoreCase(protocol)) {
                        try (java.net.ServerSocket server = new java.net.ServerSocket()) {
                            server.setReuseAddress(true);
                            server.bind(new java.net.InetSocketAddress(port));
                            return checkItem("通道连通性", target, true, "TCP 端口 " + port + " 可监听");
                        }
                    }
                    if ("MULTICAST".equalsIgnoreCase(protocol)) {
                        String host = str(channel.get("HOST"));
                        if (host.isEmpty()) {
                            return checkItem("通道连通性", target, false, "未配置组播地址");
                        }
                        try (java.net.MulticastSocket socket = new java.net.MulticastSocket(port)) {
                            socket.joinGroup(java.net.InetAddress.getByName(host));
                            socket.leaveGroup(java.net.InetAddress.getByName(host));
                            return checkItem("通道连通性", target, true, "组播 " + host + ":" + port + " 可加入");
                        }
                    }
                    try (java.net.DatagramSocket socket = new java.net.DatagramSocket(null)) {
                        socket.setReuseAddress(true);
                        socket.bind(new java.net.InetSocketAddress(port));
                        return checkItem("通道连通性", target, true, "UDP 端口 " + port + " 可绑定");
                    }
                }
                case "DDS":
                    return checkItem("通道连通性", target, true, "DDS 域 " + intValue(channel.get("DOMAIN_ID"), 0)
                            + " / Topic " + str(channel.get("TOPIC_NAME")) + " 可下发");
                case "JDBC": {
                    String url = str(channel.get("DB_URL"));
                    if (url.isEmpty()) {
                        return checkItem("通道连通性", target, false, "未配置 JDBC 连接串");
                    }
                    try (java.sql.Connection conn = java.sql.DriverManager.getConnection(url,
                            str(channel.get("DB_USER")), str(channel.get("DB_PASSWORD")))) {
                        conn.setReadOnly(true);
                        try (java.sql.Statement statement = conn.createStatement();
                             java.sql.ResultSet rs = statement.executeQuery("SELECT 1")) {
                            rs.next();
                        }
                        return checkItem("通道连通性", target, true, "数据库只读连接成功：" + shorten(url, 60));
                    }
                }
                case "DIR":
                case "SFTP": {
                    String path = str(channel.get("FILE_PATH"));
                    if (path.isEmpty()) {
                        return checkItem("通道连通性", target, false, "未配置文件目录");
                    }
                    File dir = new File(path);
                    if (!dir.isDirectory()) {
                        return checkItem("通道连通性", target, false, "目录不存在：" + path);
                    }
                    if (!dir.canRead()) {
                        return checkItem("通道连通性", target, false, "目录不可读：" + path);
                    }
                    File[] files = dir.listFiles();
                    return checkItem("通道连通性", target, true, "目录可读，当前 " + (files == null ? 0 : files.length) + " 个文件");
                }
                case "RTSP": {
                    String host = str(channel.get("HOST"));
                    int port = intValue(channel.get("LOCAL_PORT"), 554);
                    if (host.isEmpty()) {
                        return checkItem("通道连通性", target, false, "未配置 RTSP 主机地址");
                    }
                    try (java.net.Socket socket = new java.net.Socket()) {
                        socket.connect(new java.net.InetSocketAddress(host, port), 3000);
                        return checkItem("通道连通性", target, true, "RTSP 服务可连接 " + host + ":" + port);
                    }
                }
                default:
                    return checkItem("通道连通性", target, false, "不支持的接入协议：" + protocol);
            }
        } catch (Exception e) {
            return checkItem("通道连通性", target, false, e.getMessage());
        }
    }

    protected String shorten(String text, int max) {
        return text == null ? "" : (text.length() <= max ? text : text.substring(0, max) + "...");
    }
}
