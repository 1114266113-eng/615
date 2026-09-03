package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 清洗任务三分类统计，支持时间维度。
 *
 * 一次查询同时返回：
 * <ul>
 *   <li>正在执行：{@code running_count} —— 瞬时状态，不受时间维度影响；</li>
 *   <li>成功 / 异常：{@code success_count} / {@code exception_count}，
 *       受 {@code start_date} / {@code end_date} 区间过滤；</li>
 *   <li>今日维度：{@code today_success_count} / {@code today_exception_count} /
 *       {@code today_total_count} —— 固定为今天，不受区间参数影响，便于首页直接展示。</li>
 * </ul>
 *
 * 分类口径（与 {@code CleanTask.selectInstanceList} 严格一致，两处需同步修改）：
 * <pre>
 *   正在执行 = status IN ('0','1') 且心跳未超时（5 分钟）
 *   成功     = status = '2'
 *   异常     = status IN ('3','4') 或（status IN ('0','1') 但心跳超时，即僵尸实例）
 * </pre>
 *
 * 不传日期参数时统计全部实例；只传 {@code start_date} 则统计该日之后。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskStatistic.json }</pre>
 */
@Service("CleanTaskStatisticComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskStatisticComponent extends ABaseComponent {

    /** 统计结果中需要返回的数值键，统一补 0 避免前端拿到 null */
    private static final String[] COUNT_KEYS = {
            "running_count", "success_count", "exception_count", "total_count",
            "today_success_count", "today_exception_count", "today_total_count"
    };

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskStatisticComponent", memo = "清洗任务三分类统计（含今日维度）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "start_date", comment = "起始日期 yyyy-MM-dd，可选；不传则不限"),
            @ParamItem(type = "java.lang.String", name = "end_date", comment = "结束日期 yyyy-MM-dd，可选；不传则不限")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "三分类计数与今日维度计数")
    })
    public Object run(Map param) {
        Map<String, Object> query = new HashMap<String, Object>();
        // 始终放入（可为空串），由 DM 的 #if 自行决定是否过滤
        query.put("start_date", str(param.get("start_date")).trim());
        query.put("end_date", str(param.get("end_date")).trim());
        query.put("dataId", "CleanTask.selectStatistic");

        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        Map<String, Object> raw = (null == list || list.isEmpty()) ? null : list.get(0);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        for (String key : COUNT_KEYS) {
            result.put(key, Long.valueOf(toLong(null == raw ? null : raw.get(key))));
        }
        result.put("msg", "统计成功");
        return result;
    }

    private long toLong(Object value) {
        if (null == value) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception e) {
            return 0L;
        }
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
