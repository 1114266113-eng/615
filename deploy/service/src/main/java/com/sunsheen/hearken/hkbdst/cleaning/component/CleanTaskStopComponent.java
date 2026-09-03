package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 请求停止正在执行的清洗实例。
 *
 * 本接口只是发出停止请求，不保证实例已停下 —— 停止是协作式的，
 * 执行器在下一个分页边界才会响应，并会先把当前累积批次写完（已写入数据保留、不回滚）。
 * 调用方需随后轮询 {@code CleanTaskProgress} 确认状态变为「已停止」。
 *
 * 若线程正阻塞在 JDBC 调用上（如网络故障）不会立刻响应。此时心跳停止更新，
 * 超时后该实例会被归入「异常」，用户能看到它没有进展。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskStop.json }</pre>
 */
@Service("CleanTaskStopComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskStopComponent extends ABaseComponent {

    @Autowired
    CleanTaskRunner runner;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskStopComponent", memo = "请求停止清洗任务执行", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "instance_id", comment = "执行实例ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "停止请求结果")
    })
    public Object run(Map param) {
        String instanceId = str(param.get("instance_id")).trim();
        if (instanceId.isEmpty()) {
            throw new RuntimeException("参数 instance_id 必传");
        }
        runner.requestStop(instanceId);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("instance_id", instanceId);
        result.put("msg", "已发送停止请求；执行器将在写完当前批次后停下，已写入数据保留。"
                + "请轮询 CleanTaskProgress 确认状态变为已停止");
        return result;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
