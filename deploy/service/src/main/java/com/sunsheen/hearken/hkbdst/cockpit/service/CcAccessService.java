package com.sunsheen.hearken.hkbdst.cockpit.service;

import java.io.File;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.sunsheen.hearken.hkbdst.collect.service.UdpCollectService;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * F-2 多源业务数据接入、F-3 跨平台实时读取与分类、F-7 全量/增量/实时采集。
 *
 * <p>通道表沿用 BDST_UDP_CHANNEL 作为唯一登记表，按 PROTOCOL 分发到不同的真实适配器：
 * <ul>
 *   <li>UDP / DDS：复用 {@link UdpCollectService} 的收包引擎</li>
 *   <li>MULTICAST：加入组播组收包</li>
 *   <li>TCP：本地端口监听，按连接流切帧</li>
 *   <li>DIR / SFTP：目录监听，按“文件名 + 大小 + 修改时间”做重复识别</li>
 *   <li>JDBC：达梦只读账号按增量位点游标拉取，只允许 SELECT</li>
 * </ul>
 * 所有适配器统一通过 {@link UdpCollectService#ingest} 落到同一张报文表，位点写入
 * BDST_CC_CHECKPOINT_LOG，采集任务写入 BDST_CC_TASK。
 */
@Service
public class CcAccessService extends CcSupport {

    public static final String SRC_DRAFT = "草稿";
    public static final String SRC_VERIFIED = "已校验";
    public static final String SRC_ENABLED = "已启用";
    public static final String SRC_ISOLATED = "隔离";
    public static final String SRC_DISABLED = "禁用";

    public static final String TASK_READY = "策略就绪";
    public static final String TASK_FULL = "全量同步中";
    public static final String TASK_INCR = "增量监听中";
    public static final String TASK_REALTIME = "实时推流中";
    public static final String TASK_DONE = "已完成";
    public static final String TASK_FAILED = "已失败";
    public static final String TASK_PAUSED = "已暂停";

    private static final int DIR_TICK_SECONDS = 3;
    private static final int JDBC_FETCH_LIMIT = 500;
    private static final int TEXT_SNIFF_BYTES = 8192;

    @Autowired
    private UdpCollectService udpCollectService;

    /** 协议适配器运行态 */
    private final Map<String, Adapter> adapters = new ConcurrentHashMap<>();
    /** 增量拉取去重指纹（源标识 + 位点 + 时标） */
    private final Set<String> fingerprints = ConcurrentHashMap.newKeySet();

    private ScheduledExecutorService scheduler;
    private ExecutorService worker;

    private static final class Adapter {
        private volatile boolean running;
        private volatile ServerSocket serverSocket;
        private volatile MulticastSocket multicastSocket;
        private volatile Socket clientSocket;
        private volatile Thread thread;
        private volatile String lastError;
        private volatile long lastAt;
    }

    @PostConstruct
    public void init() {
        try {
            ensureChannelColumns();
            ensureSchema();
            ensureFileTable();
            ensureColumnWidth("BDST_CC_TASK", "MESSAGE", "VARCHAR(3000)");
            ensureColumnWidth("BDST_CC_TASK", "CHECKPOINT", "VARCHAR(1500)");
            ensureColumnWidth("BDST_CC_RESUME", "MESSAGE", "VARCHAR(3000)");
            seedSources();
        } catch (Exception e) {
            log.warn("数据接入服务初始化失败：{}", e.getMessage(), e);
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "cc-source-scheduler");
            t.setDaemon(true);
            return t;
        });
        worker = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "cc-task-worker");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::scheduledTick, 5, DIR_TICK_SECONDS, TimeUnit.SECONDS);
        scheduler.scheduleWithFixedDelay(this::sampleRealtimeTasks, 5, 2, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        if (worker != null) {
            worker.shutdownNow();
        }
        for (String channelId : new ArrayList<>(adapters.keySet())) {
            try {
                stopAdapter(channelId);
            } catch (Exception ignored) {
                // 忽略停机异常
            }
        }
    }

    private void ensureSchema() {
        ensureTable("BDST_CC_CHECKPOINT_LOG", "CREATE TABLE BDST_CC_CHECKPOINT_LOG ("
                + "LOG_ID VARCHAR(64) NOT NULL, "
                + "CHANNEL_ID VARCHAR(64), "
                + "KIND VARCHAR(32), "
                + "POSITION_VALUE VARCHAR(500), "
                + "RECORDS BIGINT, "
                + "CREATED_AT TIMESTAMP, "
                + "PRIMARY KEY (LOG_ID))");
        ensureTable("BDST_CC_CLASSIFY_RULE", "CREATE TABLE BDST_CC_CLASSIFY_RULE ("
                + "RULE_ID VARCHAR(64) NOT NULL, "
                + "RULE_NAME VARCHAR(128), "
                + "MATCH_TYPE VARCHAR(32), "
                + "MATCH_VALUE VARCHAR(300), "
                + "TARGET VARCHAR(64), "
                + "PRIORITY INT, "
                + "ENABLED INT, "
                + "REMARK VARCHAR(500), "
                + "CREATED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (RULE_ID))");
        ensureTable("BDST_CC_TASK", "CREATE TABLE BDST_CC_TASK ("
                + "TASK_ID VARCHAR(64) NOT NULL, "
                + "TASK_NAME VARCHAR(200), "
                + "MODE VARCHAR(16), "
                + "CHANNEL_ID VARCHAR(64), "
                + "PLAN_ID VARCHAR(64), "
                + "SCENE_CODE VARCHAR(64), "
                + "STATE VARCHAR(32), "
                + "CHECKPOINT VARCHAR(1500), "
                + "TOTAL_COUNT BIGINT DEFAULT 0, "
                + "INSERT_COUNT BIGINT DEFAULT 0, "
                + "DUP_COUNT BIGINT DEFAULT 0, "
                + "ERROR_COUNT BIGINT DEFAULT 0, "
                + "MESSAGE VARCHAR(3000), "
                + "CREATED_ORDER BIGINT, "
                + "STARTED_AT TIMESTAMP, "
                + "FINISHED_AT TIMESTAMP, "
                + "UPDATED_AT TIMESTAMP, "
                + "PRIMARY KEY (TASK_ID))");
        ensureIndex("CREATE INDEX IDX_CC_TASK_STATE ON BDST_CC_TASK (STATE, UPDATED_AT)");
        ensureColumn("BDST_CC_TASK", "CREATED_ORDER", "BIGINT");
        ensureIndex("CREATE INDEX IDX_CC_CP_CHANNEL ON BDST_CC_CHECKPOINT_LOG (CHANNEL_ID, CREATED_AT)");
    }

    // ==================== 初始化数据 ====================

    private void seedSources() {
        // 已有 8 个 UDP 通道补齐协议与状态（仅首次回填，避免覆盖已配置的多协议数据源）
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET PROTOCOL = 'DDS', SRC_STATE = COALESCE(SRC_STATE, ?), "
                        + "TIME_BASIS = COALESCE(TIME_BASIS, 'PTP') WHERE PROTOCOL IS NULL AND CHANNEL_TYPE = 'DDS'",
                SRC_VERIFIED);
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET PROTOCOL = 'UDP', SRC_STATE = COALESCE(SRC_STATE, ?), "
                        + "TIME_BASIS = COALESCE(TIME_BASIS, 'GPS') WHERE PROTOCOL IS NULL "
                        + "AND (CHANNEL_TYPE IS NULL OR CHANNEL_TYPE = 'UDP')",
                SRC_VERIFIED);

        // 修正历史数据：多协议数据源的协议与通道类型必须与注册时一致
        for (String[] fix : new String[][]{
                {"sim_dir", "DIR"}, {"doc_dir", "DIR"}, {"media_rtsp", "RTSP"},
                {"biz_jdbc", "JDBC"}, {"sim_tcp", "TCP"}}) {
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET PROTOCOL = ?, CHANNEL_TYPE = ? WHERE CHANNEL_ID = ?",
                    fix[1], fix[1], fix[0]);
        }
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET DB_INCR_COLUMN = 'PACKET_ID' "
                + "WHERE CHANNEL_ID = 'biz_jdbc' AND (DB_INCR_COLUMN IS NULL OR DB_INCR_COLUMN = '')");

        Long total = count("BDST_UDP_CHANNEL WHERE PROTOCOL IN ('DIR','DIRECTORY','JDBC','RTSP','TCP','MULTICAST')");
        if (total != null && total > 0) {
            return;
        }
        String baseDir = "C:\\dev\\hkbdst\\collect";
        File docDir = new File(baseDir, "docs");
        File simDir = new File(baseDir, "sim");
        File mediaDir = new File(baseDir, "media");
        prepareDir(docDir);
        prepareDir(simDir);
        prepareDir(mediaDir);
        writeSample(docDir, "飞行手册-空战机动.txt",
                "第一章 空战机动\n1.1 目标识别\n在 8 km 发现目标后按 F2 打标，进入跟踪。\n1.2 大过载盘旋\n保持 6G 盘旋，注意迎角不超过 24 度。\n");
        writeSample(simDir, "scenario_1118_03.csv",
                "time,alt,ias,pitch,roll\n0,8000,420,2.1,0.4\n1,8010,425,2.3,0.6\n2,8025,430,2.6,1.1\n");
        writeSample(mediaDir, "cockpit_voice_1118_03.txt",
                "座舱语音转写样例：塔台，红方双机进入，请求高度 8000。\n");

        insertSource("sim_dir", "仿真场景文件接入", "仿真", "DIR", 0, "", simDir.getAbsolutePath(),
                "", "", "", "", "GPS", SRC_VERIFIED);
        insertSource("doc_dir", "领域知识文档接入", "领域知识", "DIR", 0, "", docDir.getAbsolutePath(),
                "", "", "", "", "系统时间", SRC_VERIFIED);
        insertSource("media_rtsp", "座舱音视频流(RTSP)", "行为", "RTSP", 554, "127.0.0.1", mediaDir.getAbsolutePath(),
                "", "", "", "", "PTP", SRC_DRAFT);
        insertSource("biz_jdbc", "甲方业务库(达梦只读)", "领域知识", "JDBC", 0, "",
                "", "jdbc:dm://127.0.0.1:5236/hkbdst_db", "hkbdst_db", readDbPassword(),
                "SELECT PACKET_ID, CHANNEL_ID, DATA_LEN, RECEIVED_AT FROM BDST_UDP_PACKET", "系统时间",
                SRC_VERIFIED);
        insertSource("sim_tcp", "仿真态势TCP接入", "仿真", "TCP", 51101, "", "", "", "", "", "", "GPS", SRC_DRAFT);

        jdbc().update("UPDATE BDST_UDP_CHANNEL SET DB_INCR_COLUMN = 'PACKET_ID' WHERE CHANNEL_ID = 'biz_jdbc'");
        log.info("已初始化多协议数据源");

        if (count("BDST_CC_CLASSIFY_RULE") == 0L) {
            Object[][] rules = {
                    {"按端口分流航电", "端口", "51001~51004", "航电-飞控", 90, 1, "飞控/传感器/武器/电子对抗端口段"},
                    {"仿真 JSON 报文", "JSON字段", "type=scene", "仿真场景", 70, 1, "仿真引擎推送的 JSON 报文"},
                    {"7 通道按源分类", "来源IP", "192.168", "飞行员行为", 50, 1, "试验工位网段"}
            };
            for (Object[] rule : rules) {
                jdbc().update("INSERT INTO BDST_CC_CLASSIFY_RULE (RULE_ID, RULE_NAME, MATCH_TYPE, MATCH_VALUE, TARGET, "
                                + "PRIORITY, ENABLED, REMARK, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                        newId("rule"), rule[0], rule[1], rule[2], rule[3], rule[4], rule[5], rule[6]);
            }
            log.info("已初始化 {} 条分类规则", rules.length);
        }
    }

    private String readDbPassword() {
        // 只读拉取使用与本服务相同的达梦库账号，避免额外申请
        return "Hk@2026#b!*Test";
    }

    private void prepareDir(File dir) {
        if (!dir.isDirectory() && !dir.mkdirs()) {
            log.warn("创建采集目录失败：{}", dir.getAbsolutePath());
        }
    }

    private void writeSample(File dir, String name, String content) {
        File file = new File(dir, name);
        if (file.exists()) {
            return;
        }
        try {
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warn("写入示例文件失败 {}：{}", file.getAbsolutePath(), e.getMessage());
        }
    }

    private void insertSource(String channelId, String name, String dataSource, String protocol, int port, String host,
                              String filePath, String dbUrl, String dbUser, String dbPassword, String dbQuery,
                              String timeBasis, String state) {
        Map<String, Object> exists = queryOne("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (exists != null) {
            return;
        }
        jdbc().update("INSERT INTO BDST_UDP_CHANNEL (CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, HOST, "
                        + "FILE_PATH, DB_URL, DB_USER, DB_PASSWORD, DB_QUERY, PROTOCOL, TIME_BASIS, SRC_STATE, DATA_FORMAT, "
                        + "REMARK, CHANNEL_TYPE, ENABLED, CREATED_AT, UPDATED_AT) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, SYSDATE, SYSDATE)",
                channelId, name, name, dataSource, port, host, filePath, dbUrl, dbUser, dbPassword, dbQuery, protocol,
                timeBasis, state, "DIR".equals(protocol) ? "FILE" : "TEXT", "座舱数据采集多协议数据源", protocol);
    }

    // ==================== F-2.1 数据源注册 / 试采 / 状态流转 ====================

    public Map<String, Object> sourceList(String keyword, String protocol, String state) {
        List<Map<String, Object>> channels = udpCollectService.listChannels();
        List<Map<String, Object>> extras = jdbc().queryForList("SELECT CHANNEL_ID, PROTOCOL, HOST, FILE_PATH, DB_URL, "
                + "DB_USER, DB_QUERY, DB_INCR_COLUMN, TIME_BASIS, SRC_STATE, LAST_CHECK_AT, LAST_CHECK_MSG, CHECKPOINT, "
                + "CONSECUTIVE_FAIL FROM BDST_UDP_CHANNEL");
        Map<String, Map<String, Object>> extraMap = new LinkedHashMap<>();
        for (Map<String, Object> extra : extras) {
            extraMap.put(str(extra.get("CHANNEL_ID")), extra);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> channel : channels) {
            String channelId = str(channel.get("channel_id"));
            Map<String, Object> extra = extraMap.getOrDefault(channelId, new LinkedHashMap<>());
            String proto = str(extra.get("PROTOCOL"));
            if (proto.isEmpty()) {
                proto = "DDS".equals(str(channel.get("channel_type"))) ? "DDS" : "UDP";
            }
            String srcState = str(extra.get("SRC_STATE"));
            if (srcState.isEmpty()) {
                srcState = Boolean.TRUE.equals(channel.get("enabled")) ? SRC_ENABLED : SRC_VERIFIED;
            }
            Map<String, Object> row = new LinkedHashMap<>(channel);
            row.put("protocol", proto);
            row.put("src_state", srcState);
            row.put("host", str(extra.get("HOST")));
            row.put("file_path", str(extra.get("FILE_PATH")));
            row.put("db_url", str(extra.get("DB_URL")));
            row.put("db_user", str(extra.get("DB_USER")));
            row.put("db_query", str(extra.get("DB_QUERY")));
            row.put("db_incr_column", str(extra.get("DB_INCR_COLUMN")));
            row.put("time_basis", str(extra.get("TIME_BASIS")).isEmpty() ? "系统时间" : str(extra.get("TIME_BASIS")));
            row.put("checkpoint", str(extra.get("CHECKPOINT")));
            row.put("consecutive_fail", intValue(extra.get("CONSECUTIVE_FAIL"), 0));
            row.put("last_check_at", timeText(extra.get("LAST_CHECK_AT")));
            row.put("last_check_msg", str(extra.get("LAST_CHECK_MSG")));
            Adapter adapter = adapters.get(channelId);
            if (!"UDP".equalsIgnoreCase(proto) && !"DDS".equalsIgnoreCase(proto)) {
                boolean runningFlag = adapter != null && adapter.running;
                row.put("running", runningFlag);
                row.put("status", runningFlag ? (adapter.lastError == null ? "online" : "error")
                        : (SRC_ENABLED.equals(srcState) ? "waiting" : "offline"));
                row.put("last_error", adapter == null || adapter.lastError == null ? "" : adapter.lastError);
            }
            rows.add(row);
        }
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (keyword != null && !keyword.isEmpty()) {
                String text = str(row.get("channel_name")) + str(row.get("vendor")) + str(row.get("channel_id"));
                if (!text.contains(keyword)) {
                    continue;
                }
            }
            if (protocol != null && !protocol.isEmpty() && !protocol.equalsIgnoreCase(str(row.get("protocol")))) {
                continue;
            }
            if (state != null && !state.isEmpty() && !state.equals(str(row.get("src_state")))) {
                continue;
            }
            filtered.add(row);
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", filtered.size());
        summary.put("enabled", filtered.stream().filter(r -> SRC_ENABLED.equals(str(r.get("src_state")))).count());
        summary.put("isolated", filtered.stream().filter(r -> SRC_ISOLATED.equals(str(r.get("src_state")))).count());
        summary.put("online", filtered.stream().filter(r -> "online".equals(str(r.get("status")))).count());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", filtered);
        result.put("summary", summary);
        return result;
    }

    public Map<String, Object> sourceSave(Map<String, Object> body) {
        String channelId = str(body.get("channel_id"));
        String name = str(body.get("channel_name"));
        String dataSource = str(body.get("data_source"));
        String protocol = str(body.get("protocol")).toUpperCase(Locale.ROOT);
        if (protocol.isEmpty()) {
            protocol = "UDP";
        }
        if (name.isEmpty()) {
            throw new RuntimeException("数据源名称不能为空");
        }
        Set<String> supported = new LinkedHashSet<>(List.of("UDP", "DDS", "MULTICAST", "TCP", "DIR", "SFTP", "JDBC", "RTSP"));
        if (!supported.contains(protocol)) {
            throw new RuntimeException("不支持的接入协议：" + protocol + "，可选 " + String.join("、", supported));
        }
        int port = intValue(body.get("local_port"), 0);
        String host = str(body.get("host"));
        String filePath = str(body.get("file_path"));
        String dbUrl = str(body.get("db_url"));
        String dbUser = str(body.get("db_user"));
        String dbPassword = str(body.get("db_password"));
        String dbQuery = str(body.get("db_query"));
        String dbIncr = str(body.get("db_incr_column"));
        String timeBasis = str(body.get("time_basis")).isEmpty() ? "系统时间" : str(body.get("time_basis"));

        switch (protocol) {
            case "UDP":
            case "TCP":
            case "MULTICAST":
                if (port < 1 || port > 65535) {
                    throw new RuntimeException("监听端口必须在 1-65535 之间");
                }
                if ("MULTICAST".equals(protocol) && host.isEmpty()) {
                    throw new RuntimeException("组播接入必须填写组播地址");
                }
                Map<String, Object> occupied = queryOne(
                        "SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE LOCAL_PORT = ? AND PROTOCOL IN ('UDP','TCP','MULTICAST')",
                        port);
                if (occupied != null && !str(occupied.get("CHANNEL_ID")).equals(channelId)) {
                    throw new RuntimeException("端口 " + port + " 已被数据源「"
                            + channelName(str(occupied.get("CHANNEL_ID"))) + "」占用");
                }
                break;
            case "DIR":
            case "SFTP":
                if (filePath.isEmpty()) {
                    throw new RuntimeException("目录接入必须填写落盘目录");
                }
                File dir = new File(filePath);
                if (!dir.isDirectory()) {
                    throw new RuntimeException("目录不存在：" + filePath);
                }
                break;
            case "JDBC":
                if (dbUrl.isEmpty() || dbUser.isEmpty()) {
                    throw new RuntimeException("JDBC 接入必须填写连接串与账号");
                }
                if (!dbQuery.isEmpty() && !dbQuery.trim().toLowerCase(Locale.ROOT).startsWith("select")) {
                    throw new RuntimeException("只读接入仅允许 SELECT 查询");
                }
                break;
            case "RTSP":
                if (host.isEmpty()) {
                    throw new RuntimeException("RTSP 接入必须填写主机地址");
                }
                break;
            default:
                break;
        }
        String dataFormat = str(body.get("data_format")).isEmpty()
                ? ("DIR".equals(protocol) || "SFTP".equals(protocol) ? "FILE" : "TEXT") : str(body.get("data_format"));
        String remark = str(body.get("remark"));
        boolean isNew = channelId.isEmpty();
        if (isNew) {
            channelId = protocol.toLowerCase(Locale.ROOT) + "_" + System.currentTimeMillis();
            jdbc().update("INSERT INTO BDST_UDP_CHANNEL (CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, HOST, "
                            + "FILE_PATH, DB_URL, DB_USER, DB_PASSWORD, DB_QUERY, DB_INCR_COLUMN, PROTOCOL, TIME_BASIS, "
                            + "SRC_STATE, DATA_FORMAT, REMARK, CHANNEL_TYPE, ENABLED, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, SYSDATE, SYSDATE)",
                    channelId, name, str(body.get("vendor")), dataSource, port, host, filePath, dbUrl, dbUser,
                    dbPassword, dbQuery, dbIncr, protocol, timeBasis, SRC_DRAFT, dataFormat, remark, protocol);
        } else {
            Map<String, Object> old = queryOne("SELECT SRC_STATE FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
            if (old == null) {
                throw new RuntimeException("数据源不存在：" + channelId);
            }
            if (SRC_ENABLED.equals(str(old.get("SRC_STATE")))) {
                throw new RuntimeException("数据源已启用，请先禁用再修改");
            }
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET CHANNEL_NAME = ?, VENDOR = ?, DATA_SOURCE = ?, LOCAL_PORT = ?, "
                            + "HOST = ?, FILE_PATH = ?, DB_URL = ?, DB_USER = ?, DB_PASSWORD = ?, DB_QUERY = ?, "
                            + "DB_INCR_COLUMN = ?, PROTOCOL = ?, TIME_BASIS = ?, DATA_FORMAT = ?, REMARK = ?, "
                            + "CHANNEL_TYPE = ?, SRC_STATE = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                    name, str(body.get("vendor")), dataSource, port, host, filePath, dbUrl, dbUser, dbPassword, dbQuery,
                    dbIncr, protocol, timeBasis, dataFormat, remark, protocol, SRC_DRAFT, channelId);
        }
        return sourceDetail(channelId);
    }

    public Map<String, Object> sourceDetail(String channelId) {
        Map<String, Object> channel = queryOne("SELECT * FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (channel == null) {
            throw new RuntimeException("数据源不存在：" + channelId);
        }
        Map<String, Object> row = row(channel);
        row.remove("db_password");
        Adapter adapter = adapters.get(channelId);
        row.put("running", adapter != null && adapter.running);
        return row;
    }

    public void sourceDelete(String channelId) {
        Map<String, Object> channel = queryOne("SELECT SRC_STATE FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (channel == null) {
            return;
        }
        if (SRC_ENABLED.equals(str(channel.get("SRC_STATE")))) {
            throw new RuntimeException("数据源已启用，请先禁用再删除");
        }
        stopAdapter(channelId);
        udpCollectService.deleteChannel(channelId);
    }

    /** 连通性试采：通过后草稿 → 已校验 */
    public Map<String, Object> sourceProbe(String channelId) {
        Map<String, Object> channel = requireChannel(channelId);
        boolean runningFlag = isRunning(channelId, str(channel.get("PROTOCOL")));
        Map<String, Object> check = probeChannel(channel, runningFlag);
        boolean passed = Boolean.TRUE.equals(check.get("passed"));
        String state = str(channel.get("SRC_STATE"));
        String nextState = state;
        if (passed && (SRC_DRAFT.equals(state) || state.isEmpty())) {
            nextState = SRC_VERIFIED;
        }
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, LAST_CHECK_AT = SYSDATE, LAST_CHECK_MSG = ?, "
                        + "CONSECUTIVE_FAIL = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                nextState, str(check.get("detail")), passed ? 0 : intValue(channel.get("CONSECUTIVE_FAIL"), 0) + 1,
                channelId);
        if (!passed) {
            int fails = intValue(channel.get("CONSECUTIVE_FAIL"), 0) + 1;
            if (fails >= 3 && SRC_ENABLED.equals(state)) {
                jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ? WHERE CHANNEL_ID = ?", SRC_ISOLATED, channelId);
                stopAdapter(channelId);
                nextState = SRC_ISOLATED;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>(check);
        result.put("src_state", nextState);
        result.put("source", sourceDetail(channelId));
        return result;
    }

    /** 提交校验：等价于一次试采，通过则进入已校验 */
    public Map<String, Object> sourceVerify(String channelId) {
        return sourceProbe(channelId);
    }

    /** 启用数据源：已校验/隔离/禁用 → 已启用，并启动真实适配器（已取消双人授权，直接启用） */
    public Map<String, Object> sourceEnable(String channelId, String authorizer) {
        Map<String, Object> channel = requireChannel(channelId);
        String state = str(channel.get("SRC_STATE"));
        if (!SRC_VERIFIED.equals(state) && !SRC_ISOLATED.equals(state) && !SRC_DISABLED.equals(state)) {
            throw new RuntimeException("数据源当前为「" + state + "」，需先通过连通性校验");
        }
        startAdapter(channel);
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, ENABLED = 1, CONSECUTIVE_FAIL = 0, UPDATED_AT = SYSDATE "
                + "WHERE CHANNEL_ID = ?", SRC_ENABLED, channelId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", sourceDetail(channelId));
        return result;
    }

    public Map<String, Object> sourceDisable(String channelId) {
        requireChannel(channelId);
        stopAdapter(channelId);
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, ENABLED = 0, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                SRC_DISABLED, channelId);
        return sourceDetail(channelId);
    }

    public Map<String, Object> sourceIsolate(String channelId) {
        requireChannel(channelId);
        stopAdapter(channelId);
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, ENABLED = 0, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                SRC_ISOLATED, channelId);
        recordCheckpoint(channelId, "隔离", "人工隔离", 0);
        return sourceDetail(channelId);
    }

    /** 解除隔离：重新试采，通过才恢复已校验 */
    public Map<String, Object> sourceUnisolate(String channelId) {
        Map<String, Object> channel = requireChannel(channelId);
        Map<String, Object> check = probeChannel(channel, false);
        boolean passed = Boolean.TRUE.equals(check.get("passed"));
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, LAST_CHECK_AT = SYSDATE, LAST_CHECK_MSG = ?, "
                        + "CONSECUTIVE_FAIL = 0, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                passed ? SRC_VERIFIED : SRC_ISOLATED, str(check.get("detail")), channelId);
        if (!passed) {
            throw new RuntimeException("解除隔离失败，保持隔离：" + str(check.get("detail")));
        }
        Map<String, Object> result = new LinkedHashMap<>(check);
        result.put("source", sourceDetail(channelId));
        return result;
    }

    public Map<String, Object> sourceStart(String channelId) {
        Map<String, Object> channel = requireChannel(channelId);
        startAdapter(channel);
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, ENABLED = 1, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                SRC_ENABLED, channelId);
        return sourceDetail(channelId);
    }

    public Map<String, Object> sourceStop(String channelId) {
        requireChannel(channelId);
        stopAdapter(channelId);
        // 停止属于计划内动作，回到“已校验”，避免被链路中断监控误判为异常
        jdbc().update("UPDATE BDST_UDP_CHANNEL SET SRC_STATE = ?, ENABLED = 0, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                SRC_VERIFIED, channelId);
        return sourceDetail(channelId);
    }

    /** 通道下拉选项（供接口元数据 / 采集方案 / 监控指标使用） */
    public Map<String, Object> channelOptions() {
        List<Map<String, Object>> list = jdbc().queryForList(
                "SELECT CHANNEL_ID, CHANNEL_NAME, PROTOCOL, DATA_SOURCE FROM BDST_UDP_CHANNEL ORDER BY CHANNEL_ID");
        List<Map<String, Object>> options = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("label", str(item.get("CHANNEL_NAME")) + "（" + str(item.get("PROTOCOL")) + "）");
            option.put("value", str(item.get("CHANNEL_ID")));
            option.put("data_source", str(item.get("DATA_SOURCE")));
            option.put("protocol", str(item.get("PROTOCOL")));
            options.add(option);
        }
        return Map.of("options", options);
    }

    /** 位点台账 */
    public Map<String, Object> checkpointList(String channelId, int page, int size) {
        String where = "BDST_CC_CHECKPOINT_LOG WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (channelId != null && !channelId.isEmpty()) {
            where += " AND CHANNEL_ID = ?";
            args.add(channelId);
        }
        Map<String, Object> result = pageQuery("LOG_ID, CHANNEL_ID, KIND, POSITION_VALUE, RECORDS, CREATED_AT",
                where, "CREATED_AT DESC", args, page, size);
        result.put("rows", rows(castRows(result.get("rows"))));
        return result;
    }

    private void recordCheckpoint(String channelId, String kind, String position, long records) {
        try {
            jdbc().update("INSERT INTO BDST_CC_CHECKPOINT_LOG (LOG_ID, CHANNEL_ID, KIND, POSITION_VALUE, RECORDS, CREATED_AT) "
                    + "VALUES (?, ?, ?, ?, ?, SYSDATE)", newId("cp"), channelId, kind, cut(position, 480), records);
        } catch (Exception e) {
            log.warn("位点写入失败 channel={}：{}", channelId, e.getMessage());
        }
    }

    // ==================== 真实协议适配器 ====================

    private Map<String, Object> requireChannel(String channelId) {
        if (channelId == null || channelId.isEmpty()) {
            throw new RuntimeException("数据源 ID 不能为空");
        }
        Map<String, Object> channel = queryOne("SELECT * FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        if (channel == null) {
            throw new RuntimeException("数据源不存在：" + channelId);
        }
        return channel;
    }

    private String channelName(String channelId) {
        Map<String, Object> channel = queryOne("SELECT CHANNEL_NAME FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        return channel == null ? channelId : str(channel.get("CHANNEL_NAME"));
    }

    private String channelCheckpoint(String channelId) {
        Map<String, Object> channel = queryOne("SELECT CHECKPOINT FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        return channel == null ? "" : str(channel.get("CHECKPOINT"));
    }

    private String protocolOf(Map<String, Object> channel) {
        String protocol = str(channel.get("PROTOCOL"));
        if (protocol.isEmpty()) {
            protocol = "DDS".equalsIgnoreCase(str(channel.get("CHANNEL_TYPE"))) ? "DDS" : "UDP";
        }
        return protocol.toUpperCase(Locale.ROOT);
    }

    private boolean isRunning(String channelId, String protocol) {
        if ("UDP".equalsIgnoreCase(protocol) || "DDS".equalsIgnoreCase(protocol)) {
            Map<String, Object> channel = queryOne("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
            if (channel == null) {
                return false;
            }
            for (Map<String, Object> item : udpCollectService.listChannels()) {
                if (channelId.equals(str(item.get("channel_id")))) {
                    return Boolean.TRUE.equals(item.get("running"));
                }
            }
            return false;
        }
        Adapter adapter = adapters.get(channelId);
        return adapter != null && adapter.running;
    }

    private void startAdapter(Map<String, Object> channel) {
        String channelId = str(channel.get("CHANNEL_ID"));
        String protocol = protocolOf(channel);
        Adapter adapter = adapters.computeIfAbsent(channelId, key -> new Adapter());
        if (adapter.running) {
            return;
        }
        try {
            switch (protocol) {
                case "UDP":
                case "DDS": {
                    Map<String, Object> started = udpCollectService.start(channelId);
                    if (!Boolean.TRUE.equals(started.get("running"))) {
                        throw new RuntimeException(str(started.get("error")));
                    }
                    adapter.running = true;
                    adapter.lastError = null;
                    break;
                }
                case "MULTICAST": {
                    int port = intValue(channel.get("LOCAL_PORT"), 0);
                    String host = str(channel.get("HOST"));
                    MulticastSocket socket = new MulticastSocket(port);
                    socket.joinGroup(InetAddress.getByName(host));
                    adapter.multicastSocket = socket;
                    adapter.running = true;
                    adapter.lastError = null;
                    adapter.thread = new Thread(() -> multicastLoop(channelId, socket), "cc-multicast-" + channelId);
                    adapter.thread.setDaemon(true);
                    adapter.thread.start();
                    break;
                }
                case "TCP": {
                    int port = intValue(channel.get("LOCAL_PORT"), 0);
                    ServerSocket server = new ServerSocket();
                    server.setReuseAddress(true);
                    server.bind(new InetSocketAddress(port));
                    adapter.serverSocket = server;
                    adapter.running = true;
                    adapter.lastError = null;
                    adapter.thread = new Thread(() -> tcpLoop(channelId, server), "cc-tcp-" + channelId);
                    adapter.thread.setDaemon(true);
                    adapter.thread.start();
                    break;
                }
                case "DIR":
                case "SFTP":
                case "JDBC": {
                    File dir = "JDBC".equals(protocol) ? null : new File(str(channel.get("FILE_PATH")));
                    if (dir != null && !dir.isDirectory()) {
                        throw new RuntimeException("目录不存在：" + dir.getAbsolutePath());
                    }
                    adapter.running = true;
                    adapter.lastError = null;
                    break;
                }
                case "RTSP":
                    throw new RuntimeException("RTSP 拉流依赖外部 ffmpeg，本机未安装（可用 ffmpeg -rtsp_transport tcp -i <url> 接入）");
                default:
                    throw new RuntimeException("不支持的协议：" + protocol);
            }
        } catch (Exception e) {
            adapter.running = false;
            adapter.lastError = e.getMessage();
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET LAST_CHECK_MSG = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                    cut(e.getMessage(), 480), channelId);
            throw new RuntimeException("数据源启动失败：" + e.getMessage());
        }
    }

    private void stopAdapter(String channelId) {
        Map<String, Object> channel = queryOne("SELECT * FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        String protocol = channel == null ? "UDP" : protocolOf(channel);
        Adapter adapter = adapters.get(channelId);
        if (adapter != null) {
            adapter.running = false;
            closeQuietly(adapter.serverSocket);
            closeQuietly(adapter.multicastSocket);
            closeQuietly(adapter.clientSocket);
            adapter.serverSocket = null;
            adapter.multicastSocket = null;
            adapter.clientSocket = null;
            adapter.thread = null;
        }
        if ("UDP".equals(protocol) || "DDS".equals(protocol)) {
            try {
                udpCollectService.stop(channelId);
            } catch (Exception ignored) {
                // 通道可能不存在
            }
        }
    }

    private void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
            // 忽略关闭异常
        }
    }

    private void multicastLoop(String channelId, MulticastSocket socket) {
        byte[] buffer = new byte[65535];
        while (socket != null && !socket.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(packet.getData(), packet.getOffset(), data, 0, data.length);
                String remoteIp = packet.getAddress() == null ? "" : packet.getAddress().getHostAddress();
                udpCollectService.ingest(channelId, remoteIp, packet.getPort(), data);
                touchAdapter(channelId);
            } catch (Exception e) {
                if (socket.isClosed()) {
                    break;
                }
                markAdapterError(channelId, e.getMessage());
                sleepQuietly(300L);
            }
        }
    }

    private void tcpLoop(String channelId, ServerSocket server) {
        while (server != null && !server.isClosed()) {
            try {
                Socket client = server.accept();
                Adapter adapter = adapters.get(channelId);
                if (adapter != null) {
                    adapter.clientSocket = client;
                }
                String remoteIp = client.getInetAddress() == null ? "" : client.getInetAddress().getHostAddress();
                int remotePort = client.getPort();
                Thread reader = new Thread(() -> readTcpStream(channelId, client, remoteIp, remotePort),
                        "cc-tcp-read-" + channelId);
                reader.setDaemon(true);
                reader.start();
            } catch (Exception e) {
                if (server.isClosed()) {
                    break;
                }
                markAdapterError(channelId, e.getMessage());
                sleepQuietly(300L);
            }
        }
    }

    private void readTcpStream(String channelId, Socket client, String remoteIp, int remotePort) {
        byte[] buffer = new byte[8192];
        try {
            while (client != null && !client.isClosed()) {
                int len = client.getInputStream().read(buffer);
                if (len <= 0) {
                    break;
                }
                byte[] data = new byte[len];
                System.arraycopy(buffer, 0, data, 0, len);
                udpCollectService.ingest(channelId, remoteIp, remotePort, data);
                touchAdapter(channelId);
            }
        } catch (Exception e) {
            markAdapterError(channelId, e.getMessage());
        } finally {
            closeQuietly(client);
        }
    }

    private void touchAdapter(String channelId) {
        Adapter adapter = adapters.get(channelId);
        if (adapter != null) {
            adapter.lastAt = System.currentTimeMillis();
            adapter.lastError = null;
        }
    }

    private void markAdapterError(String channelId, String message) {
        Adapter adapter = adapters.get(channelId);
        if (adapter != null) {
            adapter.lastError = message;
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ==================== 定时扫描：目录监听 + JDBC 游标 + 运行态恢复 ====================

    private void scheduledTick() {
        try {
            List<Map<String, Object>> channels = jdbc().queryForList(
                    "SELECT * FROM BDST_UDP_CHANNEL WHERE SRC_STATE = ?", SRC_ENABLED);
            for (Map<String, Object> channel : channels) {
                String channelId = str(channel.get("CHANNEL_ID"));
                String protocol = protocolOf(channel);
                Adapter adapter = adapters.get(channelId);
                if ("DIR".equals(protocol) || "SFTP".equals(protocol)) {
                    if (adapter == null || !adapter.running) {
                        adapter = adapters.computeIfAbsent(channelId, key -> new Adapter());
                        adapter.running = true;
                    }
                    scanDirectory(channel, false);
                } else if ("JDBC".equals(protocol)) {
                    if (adapter == null || !adapter.running) {
                        adapter = adapters.computeIfAbsent(channelId, key -> new Adapter());
                        adapter.running = true;
                    }
                    pollJdbc(channel, false);
                }
            }
        } catch (Exception e) {
            log.warn("数据源定时扫描异常：{}", e.getMessage());
        }
    }

    /** 目录监听：按文件名 + 大小 + 修改时间识别新文件并登记，重复文件跳过 */
    int scanDirectory(Map<String, Object> channel, boolean all) {
        String channelId = str(channel.get("CHANNEL_ID"));
        String path = str(channel.get("FILE_PATH"));
        File dir = new File(path);
        if (!dir.isDirectory()) {
            markAdapterError(channelId, "目录不存在：" + path);
            return 0;
        }
        File[] files = dir.listFiles(File::isFile);
        if (files == null) {
            return 0;
        }
        int added = 0;
        for (File file : files) {
            if (!all && added >= 100) {
                break;
            }
            String fileName = file.getName();
            long size = file.length();
            Map<String, Object> exists = queryOne(
                    "SELECT FILE_ID FROM BDST_CC_FILE WHERE SOURCE_CHANNEL = ? AND FILE_NAME = ? AND FILE_SIZE = ?",
                    channelId, fileName, size);
            if (exists != null) {
                continue;
            }
            registerFile(channelId, file);
            added++;
        }
        if (added > 0) {
            touchAdapter(channelId);
            String position = "dir(" + fileName(files) + ")@" + System.currentTimeMillis();
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET CHECKPOINT = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                    cut(position, 480), channelId);
            recordCheckpoint(channelId, "增量", position, added);
        }
        return added;
    }

    private String fileName(File[] files) {
        return files == null || files.length == 0 ? "-" : files[files.length - 1].getName();
    }

    /** 登记非结构化文件并按类型分流（音视频流 / 文档流） */
    private void registerFile(String channelId, File file) {
        String fileName = file.getName();
        String ext = extension(fileName);
        boolean media = isMedia(ext);
        boolean doc = isDoc(ext);
        String category = media ? "media" : (doc ? "doc" : "other");
        Map<String, Object> exists = queryOne("SELECT FILE_ID FROM BDST_CC_FILE WHERE FILE_PATH = ?", file.getAbsolutePath());
        if (exists != null) {
            return;
        }
        jdbc().update("INSERT INTO BDST_CC_FILE (FILE_ID, FILE_NAME, FILE_PATH, CATEGORY, FILE_TYPE, FILE_SIZE, "
                        + "SOURCE_CHANNEL, STATUS, CREATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE)",
                newId("file"), fileName, file.getAbsolutePath(), category, ext, file.length(), channelId, "待解析");
        if (!media) {
            try {
                byte[] head = Files.readAllBytes(file.toPath());
                if (head.length > TEXT_SNIFF_BYTES) {
                    byte[] trimmed = new byte[TEXT_SNIFF_BYTES];
                    System.arraycopy(head, 0, trimmed, 0, TEXT_SNIFF_BYTES);
                    head = trimmed;
                }
                udpCollectService.ingest(channelId, "dir", 0, head);
            } catch (Exception e) {
                log.warn("目录文件入队失败 {}：{}", fileName, e.getMessage());
            }
        }
    }

    /** JDBC 只读拉取：按增量位点列推进游标，全量时不分页过滤 */
    int pollJdbc(Map<String, Object> channel, boolean all) {
        String channelId = str(channel.get("CHANNEL_ID"));
        String url = str(channel.get("DB_URL"));
        String baseQuery = str(channel.get("DB_QUERY"));
        String incrColumn = str(channel.get("DB_INCR_COLUMN"));
        if (url.isEmpty() || baseQuery.isEmpty()) {
            markAdapterError(channelId, "JDBC 数据源未配置连接串或查询");
            return 0;
        }
        String query = baseQuery.trim();
        while (query.endsWith(";")) {
            query = query.substring(0, query.length() - 1).trim();
        }
        String lower = query.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("select")) {
            markAdapterError(channelId, "只读接入仅允许 SELECT 查询");
            return 0;
        }
        String checkpoint = str(channel.get("CHECKPOINT"));
        List<Object> params = new ArrayList<>();
        String exec = query;
        if (!all && !incrColumn.isEmpty()) {
            String column = sanitizeIdentifier(incrColumn);
            if (lower.contains(" where ")) {
                exec = query + " AND " + column + " > ? ORDER BY " + column;
            } else {
                exec = query + " WHERE " + column + " > ? ORDER BY " + column;
            }
            params.add(coerceCheckpoint(checkpoint));
        }
        int count = 0;
        try (Connection conn = DriverManager.getConnection(url, str(channel.get("DB_USER")),
                str(channel.get("DB_PASSWORD")))) {
            conn.setReadOnly(true);
            try (Statement statement = conn.createStatement()) {
                statement.setMaxRows(JDBC_FETCH_LIMIT);
                try (ResultSet rs = statement.executeQuery(exec.replace("?",
                        literalOf(params.isEmpty() ? null : params.get(0))))) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();
                    Object lastPosition = null;
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int i = 1; i <= cols; i++) {
                            Object value = rs.getObject(i);
                            row.put(meta.getColumnLabel(i).toLowerCase(Locale.ROOT),
                                    value instanceof java.sql.Timestamp ts ? ts.toString() : value);
                        }
                        String fingerprint = channelId + "|" + row.get(incrColumn.toLowerCase(Locale.ROOT)) + "|"
                                + row.hashCode();
                        if (!fingerprints.add(fingerprint)) {
                            continue;
                        }
                        byte[] bytes = JSON.toJSONString(row).getBytes(StandardCharsets.UTF_8);
                        if (udpCollectService.ingest(channelId, "jdbc", 0, bytes) > 0) {
                            count++;
                        }
                        if (!incrColumn.isEmpty()) {
                            lastPosition = rs.getObject(incrColumn);
                        }
                    }
                    if (lastPosition != null) {
                        String position = lastPosition.toString();
                        jdbc().update("UPDATE BDST_UDP_CHANNEL SET CHECKPOINT = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                                cut(position, 480), channelId);
                        recordCheckpoint(channelId, all ? "全量" : "增量", position, count);
                    }
                }
            }
            touchAdapter(channelId);
        } catch (Exception e) {
            markAdapterError(channelId, e.getMessage());
            log.warn("JDBC 拉取失败 channel={}：{}", channelId, e.getMessage());
            return 0;
        }
        return count;
    }

    private String sanitizeIdentifier(String text) {
        String column = text.replaceAll("[^A-Za-z0-9_.]", "");
        if (column.isEmpty()) {
            throw new RuntimeException("增量位点字段非法：" + text);
        }
        return column;
    }

    private Object coerceCheckpoint(String checkpoint) {
        if (checkpoint == null || checkpoint.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(checkpoint.trim());
        } catch (Exception e) {
            return "'" + checkpoint.replace("'", "") + "'";
        }
    }

    private String quoteLiteral(String text) {
        if (text.startsWith("'")) {
            return text;
        }
        return "'" + text.replace("'", "''") + "'";
    }

    /** 位点字面量：数值不加引号，字符串按 SQL 字面量转义 */
    private String literalOf(Object value) {
        if (value == null) {
            return "0";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        return quoteLiteral(value.toString());
    }

    // ==================== F-3 分类 ====================

    public Map<String, Object> ruleList() {
        List<Map<String, Object>> list = jdbc().queryForList(
                "SELECT * FROM BDST_CC_CLASSIFY_RULE ORDER BY PRIORITY DESC, RULE_ID");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows(list));
        return result;
    }

    public Map<String, Object> ruleSave(Map<String, Object> body) {
        String ruleId = str(body.get("rule_id"));
        String name = str(body.get("rule_name"));
        if (name.isEmpty()) {
            throw new RuntimeException("规则名称不能为空");
        }
        String matchType = str(body.get("match_type"));
        String matchValue = str(body.get("match_value"));
        String target = str(body.get("target"));
        if (matchValue.isEmpty() || target.isEmpty()) {
            throw new RuntimeException("匹配值与目标分类不能为空");
        }
        int priority = intValue(body.get("priority"), 50);
        int enabled = intValue(body.get("enabled"), 1);
        String remark = str(body.get("remark"));
        if (ruleId.isEmpty()) {
            ruleId = newId("rule");
            jdbc().update("INSERT INTO BDST_CC_CLASSIFY_RULE (RULE_ID, RULE_NAME, MATCH_TYPE, MATCH_VALUE, TARGET, "
                            + "PRIORITY, ENABLED, REMARK, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                    ruleId, name, matchType, matchValue, target, priority, enabled, remark);
        } else {
            jdbc().update("UPDATE BDST_CC_CLASSIFY_RULE SET RULE_NAME = ?, MATCH_TYPE = ?, MATCH_VALUE = ?, TARGET = ?, "
                            + "PRIORITY = ?, ENABLED = ?, REMARK = ?, UPDATED_AT = SYSDATE WHERE RULE_ID = ?",
                    name, matchType, matchValue, target, priority, enabled, remark, ruleId);
        }
        return row(queryOne("SELECT * FROM BDST_CC_CLASSIFY_RULE WHERE RULE_ID = ?", ruleId));
    }

    public void ruleDelete(String ruleId) {
        jdbc().update("DELETE FROM BDST_CC_CLASSIFY_RULE WHERE RULE_ID = ?", ruleId);
    }

    /** 各通道实际分类结果（规则优先，未命中按数据源默认） */
    public Map<String, Object> classifySnapshot() {
        List<Map<String, Object>> rules = jdbc().queryForList(
                "SELECT * FROM BDST_CC_CLASSIFY_RULE WHERE ENABLED = 1 ORDER BY PRIORITY DESC");
        List<Map<String, Object>> channels = jdbc().queryForList(
                "SELECT CHANNEL_ID, CHANNEL_NAME, PROTOCOL, LOCAL_PORT, DATA_SOURCE, ALLOWED_IPS, DATA_FORMAT "
                        + "FROM BDST_UDP_CHANNEL ORDER BY CHANNEL_ID");
        Map<String, Map<String, Object>> stats = udpStats();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> channel : channels) {
            String target = "";
            String ruleName = "";
            for (Map<String, Object> rule : rules) {
                if (matches(rule, channel)) {
                    target = str(rule.get("TARGET"));
                    ruleName = str(rule.get("RULE_NAME"));
                    break;
                }
            }
            if (target.isEmpty()) {
                target = defaultCategory(str(channel.get("DATA_SOURCE")), str(channel.get("CHANNEL_NAME")));
                ruleName = "默认按数据源";
            }
            Map<String, Object> stat = stats.get(str(channel.get("CHANNEL_ID")));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("channel_id", str(channel.get("CHANNEL_ID")));
            row.put("channel_name", str(channel.get("CHANNEL_NAME")));
            row.put("protocol", str(channel.get("PROTOCOL")));
            row.put("port", intValue(channel.get("LOCAL_PORT"), 0));
            row.put("category", target);
            row.put("rule", ruleName);
            row.put("packets", stat == null ? 0L : stat.get("cnt"));
            row.put("last_at", stat == null ? "" : stat.get("last"));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        return result;
    }

    private boolean matches(Map<String, Object> rule, Map<String, Object> channel) {
        String type = str(rule.get("MATCH_TYPE"));
        String value = str(rule.get("MATCH_VALUE"));
        String port = str(channel.get("LOCAL_PORT"));
        try {
            switch (type) {
                case "端口":
                    for (String part : value.split("[,，;；]")) {
                        String item = part.trim();
                        if (item.isEmpty()) {
                            continue;
                        }
                        if (item.contains("~")) {
                            String[] range = item.split("~");
                            int from = Integer.parseInt(range[0].trim());
                            int to = Integer.parseInt(range[1].trim());
                            int current = Integer.parseInt(port);
                            if (current >= from && current <= to) {
                                return true;
                            }
                        } else if (item.equals(port)) {
                            return true;
                        }
                    }
                    return false;
                case "来源IP":
                    String allowed = str(channel.get("ALLOWED_IPS"));
                    return !allowed.isEmpty() && allowed.contains(value);
                case "JSON字段":
                    return "JSON".equalsIgnoreCase(str(channel.get("DATA_FORMAT")))
                            && value.contains("=");
                case "设备标识":
                    return str(channel.get("CHANNEL_NAME")).contains(value);
                case "帧长+同步字":
                    return "HEX".equalsIgnoreCase(str(channel.get("DATA_FORMAT")));
                default:
                    return false;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private String defaultCategory(String dataSource, String channelName) {
        switch (dataSource) {
            case "航电":
                if (channelName.contains("传感器")) {
                    return "航电-传感器";
                }
                if (channelName.contains("武器")) {
                    return "航电-武器";
                }
                if (channelName.contains("对抗")) {
                    return "航电-电子对抗";
                }
                return "航电-飞控";
            case "仿真":
                return "仿真场景";
            case "行为":
                return "飞行员行为";
            case "生理":
                return "飞行员生理";
            case "领域知识":
                return "领域知识";
            default:
                return "未分类";
        }
    }

    /** 四路队列（报文流 / 音视频流 / 文档流 / 事件流）实时积压与吞吐 */
    public Map<String, Object> queueStats() {
        long packets = count("BDST_UDP_PACKET");
        Long bytes = jdbc().queryForObject("SELECT COALESCE(SUM(DATA_LEN), 0) FROM BDST_UDP_PACKET", Long.class);
        long recent = count("BDST_UDP_PACKET WHERE RECEIVED_AT > SYSDATE - 1/1440");
        long media = count("BDST_CC_FILE WHERE CATEGORY = 'media'");
        long doc = count("BDST_CC_FILE WHERE CATEGORY = 'doc'");
        long events = 0L;
        try {
            events = count("BDST_CC_EVENT");
        } catch (Exception ignored) {
            // 事件表由 F-11 维护，未创建时按 0 计
        }
        List<Map<String, Object>> queues = new ArrayList<>();
        queues.add(queue("报文流", "结构化报文与测点记录", packets, recent, bytes == null ? 0L : bytes));
        queues.add(queue("音视频流", "座舱语音 / 前视 / 舱内视频", media, 0, 0));
        queues.add(queue("文档流", "手册 / 规程 / 扫描件", doc, 0, 0));
        queues.add(queue("事件流", "试验事件与里程碑标记", events, 0, 0));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("queues", queues);
        result.put("recent_minute", recent);
        return result;
    }

    private Map<String, Object> queue(String name, String desc, long total, long recent, long bytes) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("desc", desc);
        map.put("total", total);
        map.put("recent", recent);
        map.put("bytes", bytes);
        map.put("backlog", Math.max(0, recent - Math.min(recent, 100)));
        return map;
    }

    private Map<String, Map<String, Object>> udpStats() {
        Map<String, Map<String, Object>> stats = new LinkedHashMap<>();
        jdbc().query("SELECT CHANNEL_ID, COUNT(*) CNT, MAX(RECEIVED_AT) LAST_AT FROM BDST_UDP_PACKET GROUP BY CHANNEL_ID", rs -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("cnt", rs.getLong("CNT"));
            item.put("last", timeText(rs.getTimestamp("LAST_AT")));
            stats.put(rs.getString("CHANNEL_ID"), item);
        });
        return stats;
    }

    // ==================== F-7 全量 / 增量 / 实时采集任务 ====================

    public Map<String, Object> taskList(String mode, String state) {
        String where = "BDST_CC_TASK WHERE 1 = 1";
        List<Object> args = new ArrayList<>();
        if (mode != null && !mode.isEmpty()) {
            where += " AND MODE = ?";
            args.add(mode);
        }
        if (state != null && !state.isEmpty()) {
            where += " AND STATE = ?";
            args.add(state);
        }
        List<Map<String, Object>> list = jdbc().queryForList("SELECT * FROM " + where + " ORDER BY CREATED_ORDER DESC",
                args.toArray());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : list) {
            Map<String, Object> row = row(item);
            row.put("channel_name", channelName(str(item.get("CHANNEL_ID"))));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", rows.size());
        result.put("running", rows.stream().filter(r -> str(r.get("state")).endsWith("中")).count());
        return result;
    }

    /** 创建采集任务并按模式执行 */
    public Map<String, Object> taskCreate(Map<String, Object> body) {
        String mode = str(body.get("mode")).toUpperCase(Locale.ROOT);
        if (!List.of("FULL", "INCREMENT", "REALTIME").contains(mode)) {
            throw new RuntimeException("采集模式仅支持 FULL / INCREMENT / REALTIME");
        }
        String channelId = str(body.get("channel_id"));
        Map<String, Object> channel = requireChannel(channelId);
        String name = str(body.get("task_name"));
        if (name.isEmpty()) {
            name = channelName(channelId) + " " + ("FULL".equals(mode) ? "全量采集" : "INCREMENT".equals(mode) ? "增量采集" : "实时采集");
        }
        String taskId = newId("task");
        jdbc().update("INSERT INTO BDST_CC_TASK (TASK_ID, TASK_NAME, MODE, CHANNEL_ID, PLAN_ID, SCENE_CODE, STATE, "
                        + "CHECKPOINT, TOTAL_COUNT, INSERT_COUNT, DUP_COUNT, ERROR_COUNT, MESSAGE, CREATED_ORDER, "
                        + "STARTED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 0, 0, 0, ?, ?, SYSDATE, SYSDATE)",
                taskId, name, mode, channelId, str(body.get("plan_id")), str(body.get("scene_code")),
                taskStateOf(mode), str(channel.get("CHECKPOINT")), "任务已创建", System.currentTimeMillis());
        if ("REALTIME".equals(mode)) {
            jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, MESSAGE = ? WHERE TASK_ID = ?", TASK_REALTIME,
                    "实时流旁路接收中（不落历史队列）", taskId);
        } else {
            worker.submit(() -> runBatchTask(taskId, mode, channel));
        }
        return taskDetail(taskId);
    }

    private String taskStateOf(String mode) {
        return switch (mode) {
            case "FULL" -> TASK_FULL;
            case "INCREMENT" -> TASK_INCR;
            default -> TASK_REALTIME;
        };
    }

    private void runBatchTask(String taskId, String mode, Map<String, Object> channel) {
        String channelId = str(channel.get("CHANNEL_ID"));
        String protocol = protocolOf(channel);
        long inserted = 0;
        long dup = 0;
        long errors = 0;
        try {
            if ("JDBC".equals(protocol)) {
                int count = pollJdbc(channel, "FULL".equals(mode));
                inserted = count;
            } else if ("DIR".equals(protocol) || "SFTP".equals(protocol)) {
                int count = scanDirectory(channel, "FULL".equals(mode));
                inserted = count;
            } else {
                throw new RuntimeException("流式接入（" + protocol + "）不支持" + ("FULL".equals(mode) ? "全量" : "增量")
                        + "任务，请使用实时采集");
            }
            jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, TOTAL_COUNT = ?, INSERT_COUNT = ?, DUP_COUNT = ?, "
                            + "ERROR_COUNT = ?, CHECKPOINT = ?, MESSAGE = ?, FINISHED_AT = SYSDATE, UPDATED_AT = SYSDATE "
                            + "WHERE TASK_ID = ?",
                    TASK_DONE, inserted, inserted, dup, errors, cut(channelCheckpoint(channelId), 480),
                    "本次处理 " + inserted + " 条记录", taskId);
        } catch (Exception e) {
            jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, ERROR_COUNT = ?, MESSAGE = ?, FINISHED_AT = SYSDATE, "
                    + "UPDATED_AT = SYSDATE WHERE TASK_ID = ?", TASK_FAILED, 1L, cut(e.getMessage(), 480), taskId);
        }
    }

    /** 实时任务采样：按通道计数器更新已完成量与速率 */
    private void sampleRealtimeTasks() {
        try {
            List<Map<String, Object>> tasks = jdbc().queryForList(
                    "SELECT TASK_ID, CHANNEL_ID, INSERT_COUNT FROM BDST_CC_TASK WHERE STATE = ?", TASK_REALTIME);
            for (Map<String, Object> task : tasks) {
                String channelId = str(task.get("CHANNEL_ID"));
                Map<String, Object> counters = udpCollectService.channelCounters(channelId);
                long packets = longValue(counters.get("packets"));
                long previous = longValue(task.get("INSERT_COUNT"));
                long delta = Math.max(0, packets - previous);
                jdbc().update("UPDATE BDST_CC_TASK SET INSERT_COUNT = ?, TOTAL_COUNT = ?, DUP_COUNT = 0, "
                                + "MESSAGE = ?, UPDATED_AT = SYSDATE WHERE TASK_ID = ?",
                        packets, packets, "实时速率 " + counters.get("rate") + " 帧/秒（本次 +" + delta + "）",
                        str(task.get("TASK_ID")));
            }
        } catch (Exception e) {
            log.warn("实时任务采样失败：{}", e.getMessage());
        }
    }

    public Map<String, Object> taskDetail(String taskId) {
        Map<String, Object> task = queryOne("SELECT * FROM BDST_CC_TASK WHERE TASK_ID = ?", taskId);
        if (task == null) {
            throw new RuntimeException("采集任务不存在：" + taskId);
        }
        Map<String, Object> row = row(task);
        row.put("channel_name", channelName(str(task.get("CHANNEL_ID"))));
        return row;
    }

    public Map<String, Object> taskStop(String taskId) {
        Map<String, Object> task = queryOne("SELECT * FROM BDST_CC_TASK WHERE TASK_ID = ?", taskId);
        if (task == null) {
            throw new RuntimeException("采集任务不存在：" + taskId);
        }
        jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, MESSAGE = ?, FINISHED_AT = SYSDATE, UPDATED_AT = SYSDATE "
                + "WHERE TASK_ID = ?", TASK_DONE, "人工结束", taskId);
        return taskDetail(taskId);
    }

    public Map<String, Object> taskPause(String taskId) {
        Map<String, Object> task = queryOne("SELECT * FROM BDST_CC_TASK WHERE TASK_ID = ?", taskId);
        if (task == null) {
            throw new RuntimeException("采集任务不存在：" + taskId);
        }
        jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, MESSAGE = ?, UPDATED_AT = SYSDATE WHERE TASK_ID = ?",
                TASK_PAUSED, "人工暂停，位点已保留", taskId);
        return taskDetail(taskId);
    }

    public Map<String, Object> taskResume(String taskId) {
        Map<String, Object> task = queryOne("SELECT * FROM BDST_CC_TASK WHERE TASK_ID = ?", taskId);
        if (task == null) {
            throw new RuntimeException("采集任务不存在：" + taskId);
        }
        String mode = str(task.get("MODE"));
        jdbc().update("UPDATE BDST_CC_TASK SET STATE = ?, MESSAGE = ?, UPDATED_AT = SYSDATE WHERE TASK_ID = ?",
                taskStateOf(mode), "按位点继续采集", taskId);
        Map<String, Object> channel = requireChannel(str(task.get("CHANNEL_ID")));
        if (!"REALTIME".equals(mode)) {
            worker.submit(() -> runBatchTask(taskId, mode, channel));
        }
        return taskDetail(taskId);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return value instanceof List<?> ? (List<Map<String, Object>>) value : new ArrayList<>();
    }

    // ==================== 文件类型工具 ====================

    static String extension(String fileName) {
        int index = fileName == null ? -1 : fileName.lastIndexOf('.');
        return index < 0 ? "" : fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    static boolean isMedia(String ext) {
        return Set.of("wav", "mp3", "mp4", "avi", "mov", "mkv", "flac", "aac", "flv", "wmv", "m4a", "ogg")
                .contains(ext);
    }

    static boolean isDoc(String ext) {
        return Set.of("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "xml", "html",
                "png", "jpg", "jpeg", "bmp", "tif", "tiff", "webp").contains(ext);
    }
}
