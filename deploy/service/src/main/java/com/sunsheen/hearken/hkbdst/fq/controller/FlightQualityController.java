package com.sunsheen.hearken.hkbdst.fq.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.fq.service.FlightQualityService;
import com.sunsheen.hearken.hkbdst.fq.service.PageFlowService;

/**
 * 飞控研制质量分析接口：
 * <ul>
 *   <li>POST /data/FlightQualityDataQuery：查询 DWS_FLIGHT_RND_QUALITY 明细（供流程服务节点取数）</li>
 *   <li>POST /data/FlightQualityAdsQuery：查询 4 张 ADS 分析结果表（供结果页组件渲染）</li>
 *   <li>POST /data/PageFlowExecute：执行页面编排流程（规则计算并写入 ADS 表）</li>
 * </ul>
 */
@RestController
@RequestMapping("/data")
public class FlightQualityController {

    private static final Logger log = LoggerFactory.getLogger(FlightQualityController.class);

    @Autowired
    private FlightQualityService flightQualityService;

    @Autowired
    private PageFlowService pageFlowService;

    @PostMapping("/FlightQualityDataQuery")
    @GetMapping("/FlightQualityDataQuery")
    public Map<String, Object> dataQuery() {
        try {
            List<Map<String, Object>> rows = flightQualityService.readDwsRows();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("rows", rows);
            data.put("total", rows.size());
            return ok(data);
        } catch (Exception e) {
            log.error("查询 DWS_FLIGHT_RND_QUALITY 失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/FlightQualityAdsQuery")
    @GetMapping("/FlightQualityAdsQuery")
    public Map<String, Object> adsQuery() {
        try {
            return ok(flightQualityService.queryAdsData());
        } catch (Exception e) {
            log.error("查询飞控质量 ADS 结果表失败", e);
            return fail(e.getMessage());
        }
    }

    @PostMapping("/PageFlowExecute")
    public Map<String, Object> pageFlowExecute(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String flowId = body == null || body.get("flow_id") == null
                    ? "" : String.valueOf(body.get("flow_id")).trim();
            if (flowId.isEmpty()) {
                throw new RuntimeException("flow_id 不能为空");
            }
            return ok(pageFlowService.execute(flowId));
        } catch (Exception e) {
            log.error("页面编排流程执行失败", e);
            return fail(e.getMessage());
        }
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "成功");
        result.put("message", "成功");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        String msg = message == null ? "执行失败" : message;
        result.put("msg", msg);
        result.put("message", msg);
        result.put("data", null);
        return result;
    }
}
