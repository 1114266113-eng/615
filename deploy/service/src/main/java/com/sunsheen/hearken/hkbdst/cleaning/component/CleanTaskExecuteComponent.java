package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.hkbdst.cleaning.component.CleanTaskExecutorComponent.CleanStats;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 手动触发清洗任务全量执行：ODS 源表 → 规则链 → DW 目标表。
 *
 * 默认异步：提交后立即返回 {@code instance_id}，执行转交后台线程池，
 * HTTP 连接不再长时间占用。用 {@code CleanTaskProgress} 轮询进度、
 * {@code CleanTaskStop} 请求停止。
 *
 * 同步兜底：传 {@code sync=1} 时走原同步路径，等执行完再返回四类计数。
 * 用于脚本化端到端验证与问题排查，正常业务请走异步。
 *
 * 恒等式：{@code total_count = passed + filtered + failed}（同步模式返回）。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskExecute.json }</pre>
 */
@Service("CleanTaskExecuteComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
@Slf4j
public class CleanTaskExecuteComponent extends ABaseComponent {

    @Autowired
    CleanTaskExecutorComponent executor;

    @Autowired
    CleanTaskRunner runner;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskExecuteComponent", memo = "执行清洗任务（ODS到DW）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "clean_task_id", comment = "清洗任务ID"),
            @ParamItem(type = "java.lang.String", name = "sync", comment = "1=同步执行并等待结果（默认异步，仅返回 instance_id）")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "异步返回 instance_id；同步返回执行统计")
    })
    public Object run(Map param) {
        String taskId = str(param.get("clean_task_id")).trim();
        if (taskId.isEmpty()) {
            throw new RuntimeException("参数 clean_task_id 必传");
        }

        if ("1".equals(str(param.get("sync")).trim())) {
            return executeSync(taskId);
        }
        return submitAsync(taskId);
    }

    /**
     * 异步：提交后立即返回实例 ID。
     *
     * 若该任务已有运行中的实例会直接抛错（并发保护），不会产生孤儿实例。
     */
    private Map<String, Object> submitAsync(String taskId) {
        String instanceId = runner.submit(taskId);
        log.info("清洗任务已提交 taskId={} instanceId={}", taskId, instanceId);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("clean_task_id", taskId);
        result.put("instance_id", instanceId);
        result.put("msg", "清洗任务已提交，正在后台执行；"
                + "用 CleanTaskProgress 查询进度，用 CleanTaskStop 请求停止");
        return result;
    }

    /** 同步：等执行完再返回四类计数，用于脚本化验证。 */
    private Map<String, Object> executeSync(String taskId) {
        CleanStats stats = executor.execute(taskId);
        if (!stats.success) {
            throw new RuntimeException("清洗任务执行失败：" + stats.errorMsg);
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("clean_task_id", taskId);
        result.putAll(stats.toMap());
        result.put("msg", "清洗任务执行完成");
        return result;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
