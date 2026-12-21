package com.sunsheen.hearken.hkbdst.collect.component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.collect.service.UdpCollectService;

/**
 * UDP 数据接入接口。
 *
 * <p>POST /data/UdpChannelList    通道列表（含实时统计）
 * <p>POST /data/UdpSummary        汇总统计
 * <p>POST /data/UdpChannelSave    新增/修改通道
 * <p>POST /data/UdpChannelDelete  删除通道
 * <p>POST /data/UdpChannelStart   启动通道
 * <p>POST /data/UdpChannelStop    停止通道
 * <p>POST /data/UdpStartAll       启动全部通道
 * <p>POST /data/UdpStopAll        停止全部通道
 * <p>POST /data/UdpPacketQuery    报文分页
 * <p>POST /data/UdpPacketDetail   报文详情
 * <p>POST /data/UdpPacketClear    清空报文
 */
@RestController
@RequestMapping("/data")
public class UdpCollectController {

    private static final Logger log = LoggerFactory.getLogger(UdpCollectController.class);

    @Autowired
    private UdpCollectService udpCollectService;

    @PostMapping("/UdpChannelList")
    public Map<String, Object> channelList(@RequestBody(required = false) Map<String, Object> body) {
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("channels", udpCollectService.listChannels());
            data.put("summary", udpCollectService.summary());
            return ok(data);
        } catch (Exception e) {
            log.error("查询 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpSummary")
    public Map<String, Object> summary(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(udpCollectService.summary());
        } catch (Exception e) {
            log.error("查询 UDP 汇总失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpChannelSave")
    public Map<String, Object> channelSave(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(udpCollectService.saveChannel(body == null ? Map.of() : body));
        } catch (Exception e) {
            log.error("保存 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpChannelDelete")
    public Map<String, Object> channelDelete(@RequestBody(required = false) Map<String, Object> body) {
        try {
            udpCollectService.deleteChannel(str(body, "channel_id"));
            return ok(null);
        } catch (Exception e) {
            log.error("删除 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpChannelStart")
    public Map<String, Object> channelStart(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(udpCollectService.start(str(body, "channel_id")));
        } catch (Exception e) {
            log.error("启动 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpChannelStop")
    public Map<String, Object> channelStop(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(udpCollectService.stop(str(body, "channel_id")));
        } catch (Exception e) {
            log.error("停止 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpStartAll")
    public Map<String, Object> startAll(@RequestBody(required = false) Map<String, Object> body) {
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("started", udpCollectService.startAll());
            return ok(data);
        } catch (Exception e) {
            log.error("启动全部 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpStopAll")
    public Map<String, Object> stopAll(@RequestBody(required = false) Map<String, Object> body) {
        try {
            udpCollectService.stopAll();
            return ok(null);
        } catch (Exception e) {
            log.error("停止全部 UDP 通道失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpPacketQuery")
    public Map<String, Object> packetQuery(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String channelId = str(body, "channel_id");
            int page = intValue(body == null ? null : body.get("page"), 1);
            int size = intValue(body == null ? null : body.get("size"), 20);
            return ok(udpCollectService.packetPage(channelId, page, size));
        } catch (Exception e) {
            log.error("查询 UDP 报文失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpPacketDetail")
    public Map<String, Object> packetDetail(@RequestBody(required = false) Map<String, Object> body) {
        try {
            long packetId = longValue(body == null ? null : body.get("packet_id"));
            return ok(udpCollectService.packetDetail(packetId));
        } catch (Exception e) {
            log.error("查询 UDP 报文详情失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/UdpPacketClear")
    public Map<String, Object> packetClear(@RequestBody(required = false) Map<String, Object> body) {
        try {
            int deleted = udpCollectService.clearPackets(str(body, "channel_id"));
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("deleted", deleted);
            return ok(data);
        } catch (Exception e) {
            log.error("清空 UDP 报文失败", e);
            return fail(e.getMessage());
        }
    }

    /** DDS 桥进程心跳 */
    @PostMapping("/DdsBridgeHeartbeat")
    public Map<String, Object> bridgeHeartbeat(@RequestBody(required = false) Map<String, Object> body) {
        try {
            return ok(udpCollectService.bridgeHeartbeat(str(body, "channel_id")));
        } catch (Exception e) {
            log.error("DDS 桥心跳失败", e);
            return fail(e.getMessage());
        }
    }

    /** DDS 桥进程推送样本 */
    @PostMapping("/DdsBridgeIngest")
    public Map<String, Object> bridgeIngest(@RequestBody(required = false) Map<String, Object> body) {
        try {
            List<Map<String, Object>> samples = new ArrayList<>();
            Object raw = body == null ? null : body.get("samples");
            if (raw instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map) {
                        Map<String, Object> sample = new LinkedHashMap<>();
                        map.forEach((key, value) -> sample.put(String.valueOf(key), value));
                        samples.add(sample);
                    }
                }
            }
            if (samples.isEmpty() && body != null && body.get("content") != null) {
                samples.add(body);
            }
            int accepted = udpCollectService.ingestSamples(str(body, "channel_id"), samples);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("accepted", accepted);
            return ok(data);
        } catch (Exception e) {
            log.error("DDS 桥样本写入失败", e);
            return fail(e.getMessage());
        }
    }

    private String str(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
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

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 1);
        result.put("status", 200);
        result.put("msg", "成功");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 0);
        result.put("status", 500);
        result.put("msg", msg == null || msg.isEmpty() ? "操作失败" : msg);
        result.put("data", null);
        return result;
    }
}
