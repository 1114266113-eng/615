package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.clean.service.ComplexRuleService;

/**
 * 源数据查询接口：供清洗流程「服务」节点查询 FLIGHT_CONTROL_DATA 源表数据。
 *
 * <p>POST /data/FlightControlDataQuery  返回 {"code":200,"data":{"rows":[...],"total":N}}
 */
@RestController
@RequestMapping("/data")
public class FlightControlDataQueryController {

    private static final Logger log = LoggerFactory.getLogger(FlightControlDataQueryController.class);

    @Autowired
    private ComplexRuleService complexRuleService;

    @PostMapping("/FlightControlDataQuery")
    @GetMapping("/FlightControlDataQuery")
    public Map<String, Object> query() {
        try {
            List<Map<String, Object>> rows = complexRuleService.readFlightControlData();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("rows", rows);
            data.put("total", rows.size());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("code", 200);
            result.put("msg", "成功");
            result.put("message", "成功");
            result.put("data", data);
            return result;
        } catch (Exception e) {
            log.error("查询 FLIGHT_CONTROL_DATA 失败", e);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("code", 500);
            String message = e.getMessage() == null ? "查询失败" : e.getMessage();
            result.put("msg", message);
            result.put("message", message);
            result.put("data", null);
            return result;
        }
    }
}
