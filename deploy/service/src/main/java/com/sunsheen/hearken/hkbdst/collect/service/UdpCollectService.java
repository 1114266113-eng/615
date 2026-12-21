package com.sunsheen.hearken.hkbdst.collect.service;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * UDP 数据接入服务。
 *
 * <p>按「通道」监听本地 UDP 端口，收到报文后原文入库（内容 + HEX + 来源 + 时间），
 * 同时维护实时统计（接收数、速率、最后接收时间、异常信息）。
 *
 * <ul>
 *   <li>通道配置表：BDST_UDP_CHANNEL（hkbdst_db）</li>
 *   <li>报文表：BDST_UDP_PACKET，最多保留 {@link #MAX_PACKETS} 条，超出后删除最旧数据</li>
 *   <li>通道启用状态持久化，服务重启后自动恢复监听</li>
 * </ul>
 */
@Service
public class UdpCollectService {

    private static final Logger log = LoggerFactory.getLogger(UdpCollectService.class);

    /** 业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    /** 报文保留上限 */
    private static final int MAX_PACKETS = 100000;
    /** 待写队列容量，超出后丢弃并计数 */
    private static final int QUEUE_CAPACITY = 20000;
    /** 单批写入条数 */
    private static final int BATCH_SIZE = 200;
    /** 每写入多少条检查一次容量 */
    private static final int CLEAN_TRIGGER = 1000;
    /** 速率统计窗口（毫秒） */
    private static final long RATE_WINDOW_MS = 5000L;
    /** 单条 UDP 报文最大长度 */
    private static final int MAX_DATAGRAM = 65535;

    /** 数据源分类 */
    private static final List<String> DATA_SOURCE_OPTIONS = List.of("航电", "仿真", "行为", "生理", "领域知识");

    @Autowired
    private DynamicDataSourceConfig dataSources;

    private final Map<String, ChannelRuntime> runtimes = new ConcurrentHashMap<>();
    private final BlockingQueue<PacketRow> writeQueue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong written = new AtomicLong();

    private ExecutorService writer;
    private volatile boolean running = true;

    /** 通道运行态 */
    private static class ChannelRuntime {
        private final String channelId;
        private volatile DatagramSocket socket;
        private volatile Thread thread;
        private final AtomicLong packets = new AtomicLong();
        private final AtomicLong bytes = new AtomicLong();
        private volatile long lastAt;
        private volatile String lastError;
        private volatile long heartbeatAt;
        private volatile IpMatcher matcher;
        private final AtomicLong filtered = new AtomicLong();
        private final Deque<Long> recent = new ArrayDeque<>();

        private ChannelRuntime(String channelId) {
            this.channelId = channelId;
        }

        private void touch(long now) {
            lastAt = now;
            synchronized (recent) {
                recent.addLast(now);
                long bound = now - RATE_WINDOW_MS;
                while (!recent.isEmpty() && recent.peekFirst() < bound) {
                    recent.removeFirst();
                }
            }
        }

        private double rate() {
            long now = System.currentTimeMillis();
            synchronized (recent) {
                long bound = now - RATE_WINDOW_MS;
                while (!recent.isEmpty() && recent.peekFirst() < bound) {
                    recent.removeFirst();
                }
                return recent.size() * 1000.0 / RATE_WINDOW_MS;
            }
        }
    }

    /** 待入库报文 */
    private record PacketRow(String channelId, String channelName, String remoteIp, int remotePort,
                             int dataLen, String content, String hex) {
    }

    // ==================== 生命周期 ====================

    @PostConstruct
    public void init() {
        writer = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "udp-packet-writer");
            t.setDaemon(true);
            return t;
        });
        writer.submit(this::writeLoop);
        try {
            ensureSchema();
            seedChannels();
            autoStartEnabled();
        } catch (Exception e) {
            log.warn("UDP 采集服务初始化失败：{}", e.getMessage(), e);
        }
    }

    @PreDestroy
    public void destroy() {
        running = false;
        stopAll();
        if (writer != null) {
            writer.shutdownNow();
        }
    }

    // ==================== 通道配置 ====================

    /** 通道列表 + 实时统计 */
    public List<Map<String, Object>> listChannels() {
        Map<String, Map<String, Object>> packetStats = loadPacketStats();
        List<Map<String, Object>> channels = jdbc().queryForList(
                "SELECT CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, DATA_FORMAT, REMARK, ALLOWED_IPS, "
                        + "CHANNEL_TYPE, DOMAIN_ID, TOPIC_NAME, TYPE_NAME, QOS_PROFILE, ENABLED, "
                        + "CREATED_AT, UPDATED_AT FROM BDST_UDP_CHANNEL ORDER BY LOCAL_PORT");
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> channel : channels) {
            String channelId = str(channel.get("CHANNEL_ID"));
            ChannelRuntime runtime = runtimes.get(channelId);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("channel_id", channelId);
            item.put("channel_name", str(channel.get("CHANNEL_NAME")));
            item.put("vendor", str(channel.get("VENDOR")));
            item.put("data_source", str(channel.get("DATA_SOURCE")));
            item.put("local_port", intValue(channel.get("LOCAL_PORT"), 0));
            item.put("data_format", str(channel.get("DATA_FORMAT")));
            item.put("remark", str(channel.get("REMARK")));
            item.put("allowed_ips", str(channel.get("ALLOWED_IPS")));
            String channelType = str(channel.get("CHANNEL_TYPE")).isEmpty() ? "UDP" : str(channel.get("CHANNEL_TYPE")).toUpperCase();
            boolean dds = "DDS".equals(channelType);
            item.put("channel_type", channelType);
            item.put("domain_id", intValue(channel.get("DOMAIN_ID"), 0));
            item.put("topic_name", str(channel.get("TOPIC_NAME")));
            item.put("type_name", str(channel.get("TYPE_NAME")));
            item.put("qos_profile", str(channel.get("QOS_PROFILE")));
            item.put("enabled", intValue(channel.get("ENABLED"), 0) == 1);
            boolean runningFlag;
            boolean bridgeOnline = false;
            String status;
            if (dds) {
                runningFlag = intValue(channel.get("ENABLED"), 0) == 1;
                bridgeOnline = runningFlag && runtime != null
                        && System.currentTimeMillis() - runtime.heartbeatAt < 30000L;
                status = !runningFlag ? "offline" : (bridgeOnline ? "online" : "waiting");
            } else {
                runningFlag = runtime != null && runtime.socket != null && !runtime.socket.isClosed();
                status = runningFlag ? (runtime.lastError == null ? "online" : "error") : "offline";
            }
            item.put("running", runningFlag);
            item.put("bridge_online", bridgeOnline);
            item.put("status", status);
            item.put("packets", runtime == null ? 0L : runtime.packets.get());
            item.put("bytes", runtime == null ? 0L : runtime.bytes.get());
            item.put("rate", runtime == null ? 0.0 : round(runtime.rate()));
            item.put("filtered", runtime == null ? 0L : runtime.filtered.get());
            item.put("last_time", runtime == null || runtime.lastAt == 0 ? "" : formatTime(runtime.lastAt));
            item.put("last_error", runtime == null || runtime.lastError == null ? "" : runtime.lastError);
            Map<String, Object> stats = packetStats.get(channelId);
            item.put("total_packets", stats == null ? 0L : stats.get("cnt"));
            item.put("last_received_at", stats == null ? "" : stats.get("last"));
            item.put("created_at", timeText(channel.get("CREATED_AT")));
            result.add(item);
        }
        return result;
    }

    /** 汇总统计 */
    public Map<String, Object> summary() {
        List<Map<String, Object>> channels = listChannels();
        long online = channels.stream().filter(c -> "online".equals(c.get("status"))).count();
        long totalPackets = channels.stream().mapToLong(c -> longValue(c.get("total_packets"))).sum();
        long filtered = channels.stream().mapToLong(c -> longValue(c.get("filtered"))).sum();
        double rate = channels.stream().mapToDouble(c -> doubleValue(c.get("rate"))).sum();
        Long totalBytes = jdbc().queryForObject("SELECT COALESCE(SUM(DATA_LEN), 0) FROM BDST_UDP_PACKET", Long.class);
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("channel_count", channels.size());
        summary.put("online_count", online);
        summary.put("total_packets", totalPackets);
        summary.put("total_bytes", totalBytes == null ? 0L : totalBytes);
        summary.put("rate", round(rate));
        summary.put("filtered", filtered);
        summary.put("dropped", dropped.get());
        return summary;
    }

    /** 新增/修改通道 */
    public Map<String, Object> saveChannel(Map<String, Object> body) {
        String channelId = str(body.get("channel_id"));
        String name = str(body.get("channel_name"));
        String vendor = str(body.get("vendor"));
        String format = str(body.get("data_format")).isEmpty() ? "TEXT" : str(body.get("data_format")).toUpperCase();
        String remark = str(body.get("remark"));
        String allowedIps = normalizeAllowedIps(str(body.get("allowed_ips")));
        String dataSource = str(body.get("data_source"));
        String channelType = str(body.get("channel_type")).isEmpty() ? "UDP" : str(body.get("channel_type")).toUpperCase();
        int domainId = intValue(body.get("domain_id"), 0);
        String topicName = str(body.get("topic_name"));
        String typeName = str(body.get("type_name"));
        String qosProfile = str(body.get("qos_profile"));
        int port = intValue(body.get("local_port"), 0);
        if (name.isEmpty()) {
            throw new RuntimeException("通道名称不能为空");
        }
        if (!dataSource.isEmpty() && !DATA_SOURCE_OPTIONS.contains(dataSource)) {
            throw new RuntimeException("数据源仅支持：" + String.join("、", DATA_SOURCE_OPTIONS));
        }
        if (!"UDP".equals(channelType) && !"DDS".equals(channelType)) {
            throw new RuntimeException("接入类型仅支持 UDP 或 DDS");
        }
        if ("DDS".equals(channelType)) {
            if (topicName.isEmpty()) {
                throw new RuntimeException("DDS 通道必须填写 Topic 名称");
            }
            if (domainId < 0 || domainId > 232) {
                throw new RuntimeException("Domain ID 必须在 0-232 之间");
            }
            port = 0;
        } else {
            if (port < 1 || port > 65535) {
                throw new RuntimeException("监听端口必须在 1-65535 之间");
            }
            Map<String, Object> exists = queryOne("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE LOCAL_PORT = ?", port);
            if (exists != null && !str(exists.get("CHANNEL_ID")).equals(channelId)) {
                throw new RuntimeException("端口 " + port + " 已被通道「" + channelName(str(exists.get("CHANNEL_ID"))) + "」占用");
            }
        }
        boolean isNew = channelId.isEmpty();
        if (isNew) {
            channelId = ("DDS".equals(channelType) ? "dds_" : "udp_") + System.currentTimeMillis();
            jdbc().update("INSERT INTO BDST_UDP_CHANNEL (CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, DATA_FORMAT, "
                            + "REMARK, ALLOWED_IPS, CHANNEL_TYPE, DOMAIN_ID, TOPIC_NAME, TYPE_NAME, QOS_PROFILE, "
                            + "ENABLED, CREATED_AT, UPDATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, SYSDATE, SYSDATE)",
                    channelId, name, vendor, dataSource, port, format, remark, allowedIps, channelType, domainId, topicName, typeName, qosProfile);
        } else {
            Map<String, Object> old = getChannel(channelId);
            int oldPort = intValue(old.get("LOCAL_PORT"), 0);
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET CHANNEL_NAME = ?, VENDOR = ?, DATA_SOURCE = ?, LOCAL_PORT = ?, DATA_FORMAT = ?, "
                            + "REMARK = ?, ALLOWED_IPS = ?, CHANNEL_TYPE = ?, DOMAIN_ID = ?, TOPIC_NAME = ?, "
                            + "TYPE_NAME = ?, QOS_PROFILE = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                    name, vendor, dataSource, port, format, remark, allowedIps, channelType, domainId, topicName, typeName, qosProfile, channelId);
            ChannelRuntime runtime = runtimes.get(channelId);
            if (runtime != null) {
                runtime.matcher = IpMatcher.parse(allowedIps);
                if (runtime.socket != null && oldPort != port) {
                    stop(channelId);
                    start(channelId);
                }
            }
        }
        return getChannel(channelId);
    }

    /** 删除通道（同时停止监听并删除该通道报文） */
    public void deleteChannel(String channelId) {
        requireChannel(channelId);
        stop(channelId);
        jdbc().update("DELETE FROM BDST_UDP_PACKET WHERE CHANNEL_ID = ?", channelId);
        jdbc().update("DELETE FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
    }

    public Map<String, Object> getChannel(String channelId) {
        Map<String, Object> channel = queryOne(
                "SELECT CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, DATA_FORMAT, REMARK, ALLOWED_IPS, "
                        + "CHANNEL_TYPE, DOMAIN_ID, TOPIC_NAME, TYPE_NAME, QOS_PROFILE, ENABLED "
                        + "FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?",
                channelId);
        if (channel == null) {
            throw new RuntimeException("通道不存在：" + channelId);
        }
        return channel;
    }

    private String channelName(String channelId) {
        Map<String, Object> channel = queryOne("SELECT CHANNEL_NAME FROM BDST_UDP_CHANNEL WHERE CHANNEL_ID = ?", channelId);
        return channel == null ? channelId : str(channel.get("CHANNEL_NAME"));
    }

    // ==================== 监听控制 ====================

    /** 启动单个通道 */
    public Map<String, Object> start(String channelId) {
        Map<String, Object> channel = getChannel(channelId);
        int port = intValue(channel.get("LOCAL_PORT"), 0);
        ChannelRuntime runtime = runtimes.computeIfAbsent(channelId, ChannelRuntime::new);
        if ("DDS".equalsIgnoreCase(str(channel.get("CHANNEL_TYPE")))) {
            runtime.matcher = null;
            runtime.lastError = null;
            markEnabled(channelId, 1);
            return startResult(channelId, 0, true, "");
        }
        if (runtime.socket != null && !runtime.socket.isClosed()) {
            markEnabled(channelId, 1);
            return startResult(channelId, port, true, "");
        }
        try {
            DatagramSocket socket = new DatagramSocket(null);
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress(port));
            runtime.socket = socket;
            runtime.matcher = IpMatcher.parse(str(channel.get("ALLOWED_IPS")));
            runtime.lastError = null;
            runtime.thread = new Thread(() -> receiveLoop(runtime, str(channel.get("CHANNEL_NAME")), socket),
                    "udp-recv-" + channelId);
            runtime.thread.setDaemon(true);
            runtime.thread.start();
            markEnabled(channelId, 1);
            log.info("UDP 通道已启动 channel={}, port={}", channelId, port);
            return startResult(channelId, port, true, "");
        } catch (Exception e) {
            runtime.lastError = e.getMessage();
            runtime.socket = null;
            markEnabled(channelId, 0);
            log.warn("UDP 通道启动失败 channel={}, port={}：{}", channelId, port, e.getMessage());
            return startResult(channelId, port, false, e.getMessage());
        }
    }

    /** 停止单个通道 */
    public Map<String, Object> stop(String channelId) {
        ChannelRuntime runtime = runtimes.get(channelId);
        if (runtime != null) {
            DatagramSocket socket = runtime.socket;
            runtime.socket = null;
            if (socket != null) {
                socket.close();
            }
            runtime.thread = null;
        }
        markEnabled(channelId, 0);
        return startResult(channelId, runtime == null ? 0 : 0, false, "");
    }

    public int startAll() {
        int count = 0;
        for (Map<String, Object> channel : jdbc().queryForList("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL")) {
            Map<String, Object> result = start(str(channel.get("CHANNEL_ID")));
            if (Boolean.TRUE.equals(result.get("running"))) {
                count++;
            }
        }
        return count;
    }

    public void stopAll() {
        for (String channelId : new ArrayList<>(runtimes.keySet())) {
            try {
                stop(channelId);
            } catch (Exception e) {
                log.warn("停止 UDP 通道失败 channel={}：{}", channelId, e.getMessage());
            }
        }
    }

    private Map<String, Object> startResult(String channelId, int port, boolean runningFlag, String error) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("channel_id", channelId);
        result.put("local_port", port);
        result.put("running", runningFlag);
        result.put("error", error == null ? "" : error);
        return result;
    }

    private void markEnabled(String channelId, int enabled) {
        try {
            jdbc().update("UPDATE BDST_UDP_CHANNEL SET ENABLED = ?, UPDATED_AT = SYSDATE WHERE CHANNEL_ID = ?",
                    enabled, channelId);
        } catch (Exception e) {
            log.warn("更新通道启用状态失败 channel={}：{}", channelId, e.getMessage());
        }
    }

    private void receiveLoop(ChannelRuntime runtime, String channelName, DatagramSocket socket) {
        byte[] buffer = new byte[MAX_DATAGRAM];
        while (running && !socket.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String remoteIp = packet.getAddress() == null ? "" : packet.getAddress().getHostAddress();
                IpMatcher matcher = runtime.matcher;
                if (matcher != null && !matcher.matches(remoteIp)) {
                    // 来源 IP 不在白名单内，直接丢弃
                    runtime.filtered.incrementAndGet();
                    dropped.incrementAndGet();
                    continue;
                }
                int len = packet.getLength();
                byte[] data = new byte[len];
                System.arraycopy(packet.getData(), packet.getOffset(), data, 0, len);
                long now = System.currentTimeMillis();
                runtime.packets.incrementAndGet();
                runtime.bytes.addAndGet(len);
                runtime.touch(now);
                PacketRow row = new PacketRow(runtime.channelId, channelName, remoteIp,
                        packet.getPort(), len, new String(data, StandardCharsets.UTF_8), toHex(data));
                if (!writeQueue.offer(row)) {
                    dropped.incrementAndGet();
                }
            } catch (Exception e) {
                if (socket.isClosed() || !running) {
                    break;
                }
                runtime.lastError = e.getMessage();
                log.warn("UDP 接收异常 channel={}：{}", runtime.channelId, e.getMessage());
                try {
                    Thread.sleep(200L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    // ==================== DDS 桥接 ====================

    /** 桥进程心跳：30 秒内有心跳即视为在线 */
    public Map<String, Object> bridgeHeartbeat(String channelId) {
        Map<String, Object> channel = getChannel(channelId);
        if (!"DDS".equalsIgnoreCase(str(channel.get("CHANNEL_TYPE")))) {
            throw new RuntimeException("通道不是 DDS 类型：" + channelId);
        }
        ChannelRuntime runtime = runtimes.computeIfAbsent(channelId, ChannelRuntime::new);
        runtime.heartbeatAt = System.currentTimeMillis();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("channel_id", channelId);
        result.put("online", true);
        result.put("topic_name", str(channel.get("TOPIC_NAME")));
        return result;
    }

    /** 桥进程推送样本，最多 500 条/次 */
    public int ingestSamples(String channelId, List<Map<String, Object>> samples) {
        Map<String, Object> channel = getChannel(channelId);
        if (!"DDS".equalsIgnoreCase(str(channel.get("CHANNEL_TYPE")))) {
            throw new RuntimeException("通道不是 DDS 类型：" + channelId);
        }
        if (intValue(channel.get("ENABLED"), 0) != 1) {
            throw new RuntimeException("DDS 通道未启用：" + channelId);
        }
        ChannelRuntime runtime = runtimes.computeIfAbsent(channelId, ChannelRuntime::new);
        runtime.heartbeatAt = System.currentTimeMillis();
        String channelName = str(channel.get("CHANNEL_NAME"));
        int accepted = 0;
        for (Map<String, Object> sample : samples) {
            if (accepted >= 500) {
                break;
            }
            String content = sample == null ? "" : str(sample.get("content"));
            String hex = sample == null ? "" : str(sample.get("hex"));
            if (content.isEmpty() && hex.isEmpty()) {
                continue;
            }
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            if (hex.isEmpty()) {
                hex = toHex(bytes);
            }
            int len = intValue(sample.get("data_len"), bytes.length);
            long now = System.currentTimeMillis();
            runtime.packets.incrementAndGet();
            runtime.bytes.addAndGet(len);
            runtime.touch(now);
            if (!writeQueue.offer(new PacketRow(channelId, channelName, "dds-bridge", 0, len, content, hex))) {
                dropped.incrementAndGet();
            }
            accepted++;
        }
        return accepted;
    }

    // ==================== 报文入库/查询 ====================

    /**
     * 供外部协议适配器（TCP / 组播 / 目录监听 / JDBC 只读拉取）投递一帧数据。
     *
     * <p>与 UDP 收包走同一条写入队列与统计口径，保证通道速率、报文台账、背压计数统一。
     *
     * @return 1 表示入队成功，0 表示被背压丢弃
     */
    public int ingest(String channelId, String remoteIp, int remotePort, byte[] data) {
        if (channelId == null || channelId.isEmpty() || data == null || data.length == 0) {
            return 0;
        }
        if (data.length > MAX_DATAGRAM) {
            byte[] trimmed = new byte[MAX_DATAGRAM];
            System.arraycopy(data, 0, trimmed, 0, MAX_DATAGRAM);
            data = trimmed;
        }
        String name = channelName(channelId);
        ChannelRuntime runtime = runtimes.computeIfAbsent(channelId, ChannelRuntime::new);
        long now = System.currentTimeMillis();
        runtime.packets.incrementAndGet();
        runtime.bytes.addAndGet(data.length);
        runtime.touch(now);
        PacketRow row = new PacketRow(channelId, name, remoteIp == null ? "" : remoteIp, remotePort,
                data.length, new String(data, StandardCharsets.UTF_8), toHex(data));
        if (!writeQueue.offer(row)) {
            dropped.incrementAndGet();
            return 0;
        }
        return 1;
    }

    /** 通道当前接收计数快照，供采集任务统计增量 */
    public Map<String, Object> channelCounters(String channelId) {
        ChannelRuntime runtime = runtimes.get(channelId);
        Map<String, Object> counters = new LinkedHashMap<>();
        counters.put("packets", runtime == null ? 0L : runtime.packets.get());
        counters.put("bytes", runtime == null ? 0L : runtime.bytes.get());
        counters.put("rate", runtime == null ? 0.0 : round(runtime.rate()));
        return counters;
    }

    private void writeLoop() {
        List<PacketRow> batch = new ArrayList<>(BATCH_SIZE);
        while (running) {
            try {
                PacketRow first = writeQueue.poll(500, TimeUnit.MILLISECONDS);
                if (first == null) {
                    continue;
                }
                batch.clear();
                batch.add(first);
                writeQueue.drainTo(batch, BATCH_SIZE - 1);
                List<Object[]> args = new ArrayList<>(batch.size());
                for (PacketRow row : batch) {
                    args.add(new Object[]{row.channelId(), row.channelName(), row.remoteIp(), row.remotePort(),
                            row.dataLen(), row.content(), row.hex()});
                }
                jdbc().batchUpdate("INSERT INTO BDST_UDP_PACKET (CHANNEL_ID, CHANNEL_NAME, REMOTE_IP, REMOTE_PORT, "
                        + "DATA_LEN, CONTENT, HEX_CONTENT, RECEIVED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATE)", args);
                long total = written.addAndGet(batch.size());
                if (total % CLEAN_TRIGGER < batch.size()) {
                    cleanOverflow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.warn("UDP 报文入库失败：{}", e.getMessage());
                try {
                    Thread.sleep(500L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /** 超出保留上限时删除最旧报文 */
    private void cleanOverflow() {
        try {
            Long total = jdbc().queryForObject("SELECT COUNT(*) FROM BDST_UDP_PACKET", Long.class);
            if (total == null || total <= MAX_PACKETS) {
                return;
            }
            int deleteCount = (int) (total - MAX_PACKETS);
            int deleted = jdbc().update("DELETE FROM BDST_UDP_PACKET WHERE PACKET_ID IN ("
                    + "SELECT PACKET_ID FROM (SELECT PACKET_ID FROM BDST_UDP_PACKET ORDER BY PACKET_ID ASC) "
                    + "WHERE ROWNUM <= ?)", deleteCount);
            log.info("UDP 报文超限清理 {} 条，当前保留上限 {}", deleted, MAX_PACKETS);
        } catch (Exception e) {
            log.warn("UDP 报文清理失败：{}", e.getMessage());
        }
    }

    /** 明细分页 */
    public Map<String, Object> packetPage(String channelId, int pageNum, int pageSize) {
        int page = Math.max(1, pageNum);
        int size = Math.min(200, Math.max(1, pageSize));
        boolean filtered = channelId != null && !channelId.isEmpty();
        String where = filtered ? " WHERE CHANNEL_ID = ? " : " ";
        Object[] countArgs = filtered ? new Object[]{channelId} : new Object[0];
        Long total = jdbc().queryForObject("SELECT COUNT(*) FROM BDST_UDP_PACKET" + where, Long.class, countArgs);
        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT * FROM (SELECT PACKET_ID, CHANNEL_ID, CHANNEL_NAME, REMOTE_IP, REMOTE_PORT, DATA_LEN, "
                + "CONTENT, HEX_CONTENT, RECEIVED_AT, ROW_NUMBER() OVER (ORDER BY PACKET_ID DESC) RN "
                + "FROM BDST_UDP_PACKET" + where + ") T WHERE T.RN > ? AND T.RN <= ?";
        List<Object> args = new ArrayList<>();
        if (filtered) {
            args.add(channelId);
        }
        args.add((long) (page - 1) * size);
        args.add((long) page * size);
        jdbc().query(sql, rs -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("packet_id", rs.getLong("PACKET_ID"));
            item.put("channel_id", rs.getString("CHANNEL_ID"));
            item.put("channel_name", rs.getString("CHANNEL_NAME"));
            item.put("remote_ip", rs.getString("REMOTE_IP"));
            item.put("remote_port", rs.getInt("REMOTE_PORT"));
            item.put("data_len", rs.getInt("DATA_LEN"));
            item.put("content", cut(rs.getString("CONTENT"), 4000));
            item.put("hex_content", cut(rs.getString("HEX_CONTENT"), 4000));
            Timestamp ts = rs.getTimestamp("RECEIVED_AT");
            item.put("received_at", ts == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(ts));
            rows.add(item);
        }, args.toArray());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total == null ? 0L : total);
        result.put("page", page);
        result.put("size", size);
        result.put("rows", rows);
        result.put("dropped", dropped.get());
        return result;
    }

    /** 单条报文详情（完整内容） */
    public Map<String, Object> packetDetail(long packetId) {
        List<Map<String, Object>> list = new ArrayList<>();
        jdbc().query("SELECT PACKET_ID, CHANNEL_ID, CHANNEL_NAME, REMOTE_IP, REMOTE_PORT, DATA_LEN, CONTENT, "
                + "HEX_CONTENT, RECEIVED_AT FROM BDST_UDP_PACKET WHERE PACKET_ID = ?", rs -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("packet_id", rs.getLong("PACKET_ID"));
            item.put("channel_id", rs.getString("CHANNEL_ID"));
            item.put("channel_name", rs.getString("CHANNEL_NAME"));
            item.put("remote_ip", rs.getString("REMOTE_IP"));
            item.put("remote_port", rs.getInt("REMOTE_PORT"));
            item.put("data_len", rs.getInt("DATA_LEN"));
            item.put("content", rs.getString("CONTENT"));
            item.put("hex_content", rs.getString("HEX_CONTENT"));
            Timestamp ts = rs.getTimestamp("RECEIVED_AT");
            item.put("received_at", ts == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(ts));
            list.add(item);
        }, packetId);
        if (list.isEmpty()) {
            throw new RuntimeException("报文不存在：" + packetId);
        }
        return list.get(0);
    }

    /** 清空报文（可按通道） */
    public int clearPackets(String channelId) {
        if (channelId == null || channelId.isEmpty()) {
            return jdbc().update("DELETE FROM BDST_UDP_PACKET");
        }
        return jdbc().update("DELETE FROM BDST_UDP_PACKET WHERE CHANNEL_ID = ?", channelId);
    }

    // ==================== 初始化 ====================

    private void ensureSchema() {
        try {
            jdbc().execute("CREATE TABLE BDST_UDP_CHANNEL ("
                    + "CHANNEL_ID VARCHAR(64) NOT NULL, "
                    + "CHANNEL_NAME VARCHAR(128), "
                    + "VENDOR VARCHAR(128), "
                    + "DATA_SOURCE VARCHAR(32), "
                    + "LOCAL_PORT INT, "
                    + "DATA_FORMAT VARCHAR(16), "
                    + "REMARK VARCHAR(500), "
                    + "ALLOWED_IPS VARCHAR(500), "
                    + "CHANNEL_TYPE VARCHAR(16), "
                    + "DOMAIN_ID INT, "
                    + "TOPIC_NAME VARCHAR(200), "
                    + "TYPE_NAME VARCHAR(200), "
                    + "QOS_PROFILE VARCHAR(200), "
                    + "ENABLED INT DEFAULT 0, "
                    + "CREATED_AT TIMESTAMP, "
                    + "UPDATED_AT TIMESTAMP, "
                    + "PRIMARY KEY (CHANNEL_ID))");
            log.info("已创建表 BDST_UDP_CHANNEL");
        } catch (Exception ignored) {
            // 表已存在
        }
        ensureColumn("ALLOWED_IPS", "VARCHAR(500)");
        ensureColumn("DATA_SOURCE", "VARCHAR(32)");
        ensureColumn("CHANNEL_TYPE", "VARCHAR(16)");
        ensureColumn("DOMAIN_ID", "INT");
        ensureColumn("TOPIC_NAME", "VARCHAR(200)");
        ensureColumn("TYPE_NAME", "VARCHAR(200)");
        ensureColumn("QOS_PROFILE", "VARCHAR(200)");
        try {
            jdbc().execute("CREATE TABLE BDST_UDP_PACKET ("
                    + "PACKET_ID BIGINT IDENTITY(1, 1) NOT NULL, "
                    + "CHANNEL_ID VARCHAR(64), "
                    + "CHANNEL_NAME VARCHAR(128), "
                    + "REMOTE_IP VARCHAR(64), "
                    + "REMOTE_PORT INT, "
                    + "DATA_LEN INT, "
                    + "CONTENT CLOB, "
                    + "HEX_CONTENT CLOB, "
                    + "RECEIVED_AT TIMESTAMP, "
                    + "PRIMARY KEY (PACKET_ID))");
            log.info("已创建表 BDST_UDP_PACKET");
        } catch (Exception ignored) {
            // 表已存在
        }
        try {
            jdbc().execute("CREATE INDEX IDX_UDP_PACKET_CHANNEL ON BDST_UDP_PACKET (CHANNEL_ID, RECEIVED_AT)");
        } catch (Exception ignored) {
            // 索引已存在
        }
    }

    private void ensureColumn(String column, String type) {
        try {
            Integer count = jdbc().queryForObject(
                    "SELECT COUNT(*) FROM USER_TAB_COLUMNS WHERE TABLE_NAME = 'BDST_UDP_CHANNEL' AND COLUMN_NAME = ?",
                    Integer.class, column);
            if (count != null && count == 0) {
                jdbc().execute("ALTER TABLE BDST_UDP_CHANNEL ADD COLUMN " + column + " " + type);
                log.info("已为 BDST_UDP_CHANNEL 增加 {} 列", column);
            }
        } catch (Exception e) {
            log.warn("检查 {} 列失败：{}", column, e.getMessage());
        }
    }

    /** 初始化演示通道（仅首次） */
    private void seedChannels() {
        Long count = jdbc().queryForObject("SELECT COUNT(*) FROM BDST_UDP_CHANNEL", Long.class);
        if (count != null && count > 0) {
            return;
        }
        Object[][] seeds = {
                {"udp_flight", "飞控数据流", "飞控计算机", "航电", 51001, "HEX", "飞控遥测二进制帧"},
                {"udp_sensor", "传感器数据流", "大气 / 惯导设备", "航电", 51002, "HEX", "传感器二进制帧"},
                {"udp_weapon", "武器总线数据", "武器管理计算机", "航电", 51003, "HEX", "武器总线二进制帧"},
                {"udp_ecm", "电子对抗数据", "电子对抗吊舱", "航电", 51004, "HEX", "电子对抗二进制帧"},
                {"udp_sim", "仿真场景数据", "仿真引擎", "仿真", 51005, "JSON", "仿真场景 JSON 报文"},
                {"udp_pilot", "飞行员行为数据", "操纵杆 / 油门采集器", "行为", 51006, "HEX", "操纵行为二进制帧"},
                {"udp_physio", "生理数据（脑电/眼动/心电）", "生理信号采集仪", "生理", 51007, "HEX", "生理信号二进制帧"},
                {"udp_text", "领域知识", "非结构化文件投递", "领域知识", 51008, "HEX", "图片/音频/视频/文档等非结构化报文"}
        };
        for (Object[] seed : seeds) {
            jdbc().update("INSERT INTO BDST_UDP_CHANNEL (CHANNEL_ID, CHANNEL_NAME, VENDOR, DATA_SOURCE, LOCAL_PORT, DATA_FORMAT, "
                            + "REMARK, ENABLED, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, 0, SYSDATE, SYSDATE)",
                    seed[0], seed[1], seed[2], seed[3], seed[4], seed[5], seed[6]);
        }
        log.info("已初始化 {} 个 UDP 采集通道", seeds.length);
    }

    private void autoStartEnabled() {
        List<Map<String, Object>> enabled;
        try {
            // 仅恢复 UDP/DDS 通道；TCP/组播/目录/JDBC 由座舱采集服务自行恢复，避免端口争用
            enabled = jdbc().queryForList("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE ENABLED = 1 "
                    + "AND (PROTOCOL IS NULL OR PROTOCOL = 'UDP' OR PROTOCOL = 'DDS')");
        } catch (Exception e) {
            enabled = jdbc().queryForList("SELECT CHANNEL_ID FROM BDST_UDP_CHANNEL WHERE ENABLED = 1");
        }
        for (Map<String, Object> row : enabled) {
            Map<String, Object> result = start(str(row.get("CHANNEL_ID")));
            if (!Boolean.TRUE.equals(result.get("running"))) {
                log.warn("UDP 通道自动启动失败 channel={}：{}", row.get("CHANNEL_ID"), result.get("error"));
            }
        }
    }

    // ==================== 来源 IP 白名单 ====================

    /** 校验并规范化白名单（逗号分隔，支持 CIDR）；空串表示不限制 */
    private String normalizeAllowedIps(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        List<String> normalized = new ArrayList<>();
        for (String part : raw.split("[,;\\s]+")) {
            if (part.isEmpty()) {
                continue;
            }
            if (!IpMatcher.isValid(part)) {
                throw new RuntimeException("允许来源 IP 格式不正确：" + part);
            }
            normalized.add(part);
        }
        return String.join(",", normalized);
    }

    /** IPv4 / IPv4 CIDR 匹配器，null 表示允许全部来源 */
    private static final class IpMatcher {
        private final List<int[]> ranges;

        private IpMatcher(List<int[]> ranges) {
            this.ranges = ranges;
        }

        private static IpMatcher parse(String raw) {
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            List<int[]> ranges = new ArrayList<>();
            for (String part : raw.split("[,;\\s]+")) {
                if (part.isEmpty()) {
                    continue;
                }
                ranges.add(range(part));
            }
            return ranges.isEmpty() ? null : new IpMatcher(ranges);
        }

        private static boolean isValid(String text) {
            try {
                range(text);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        private static int[] range(String text) {
            String ip = text;
            int bits = 32;
            int slash = text.indexOf('/');
            if (slash >= 0) {
                ip = text.substring(0, slash);
                bits = Integer.parseInt(text.substring(slash + 1).trim());
                if (bits < 0 || bits > 32) {
                    throw new IllegalArgumentException("掩码长度错误");
                }
            }
            int value = ipv4(ip);
            int mask = bits == 0 ? 0 : (int) (0xFFFFFFFFL << (32 - bits));
            return new int[]{value & mask, mask};
        }

        private static int ipv4(String ip) {
            String[] parts = ip.trim().split("\\.");
            if (parts.length != 4) {
                throw new IllegalArgumentException("不是 IPv4 地址");
            }
            int value = 0;
            for (String part : parts) {
                int octet = Integer.parseInt(part.trim());
                if (octet < 0 || octet > 255) {
                    throw new IllegalArgumentException("IP 段越界");
                }
                value = (value << 8) | octet;
            }
            return value;
        }

        private boolean matches(String ip) {
            int value;
            try {
                value = ipv4(ip);
            } catch (Exception e) {
                return false;
            }
            for (int[] range : ranges) {
                if ((value & range[1]) == range[0]) {
                    return true;
                }
            }
            return false;
        }
    }

    // ==================== 工具方法 ====================

    private Map<String, Map<String, Object>> loadPacketStats() {
        Map<String, Map<String, Object>> stats = new LinkedHashMap<>();
        jdbc().query("SELECT CHANNEL_ID, COUNT(*) CNT, MAX(RECEIVED_AT) LAST_AT FROM BDST_UDP_PACKET GROUP BY CHANNEL_ID", rs -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("cnt", rs.getLong("CNT"));
            Timestamp last = rs.getTimestamp("LAST_AT");
            item.put("last", last == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(last));
            stats.put(rs.getString("CHANNEL_ID"), item);
        });
        return stats;
    }

    private Map<String, Object> queryOne(String sql, Object... args) {
        List<Map<String, Object>> list = jdbc().queryForList(sql, args);
        return list.isEmpty() ? null : list.get(0);
    }

    private void requireChannel(String channelId) {
        if (channelId == null || channelId.isEmpty()) {
            throw new RuntimeException("通道 ID 不能为空");
        }
        getChannel(channelId);
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }

    private DataSource bizDataSource() {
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

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private int intValue(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? defaultValue : Integer.parseInt(value.toString().trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private long longValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0L : Long.parseLong(value.toString().trim());
        } catch (Exception e) {
            return 0L;
        }
    }

    private double doubleValue(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? 0.0 : Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String formatTime(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(millis));
    }

    private String timeText(Object value) {
        if (value instanceof Timestamp ts) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(ts);
        }
        return value == null ? "" : value.toString();
    }

    private String cut(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "...";
    }

    private String toHex(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(data.length * 3);
        for (byte b : data) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }
}
