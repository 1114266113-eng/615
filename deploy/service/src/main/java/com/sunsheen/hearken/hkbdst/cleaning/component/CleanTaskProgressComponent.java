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

import java.util.Map;

/**
 * 查询清洗执行实例的实时进度（供前端轮询）。
 *
 * 进度百分比是估算值：分母取自 {@code information_schema.TABLES.TABLE_ROWS}，
 * InnoDB 下为采样估算，误差可能较大。响应里同时返回 {@code estimate_total}、
 * {@code processed_count}（精确）与 {@code progress_is_estimate}：
 * 后者为 false 表示分母未知，此时 {@code progress} 恒为 0，前端应只展示已处理行数。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskProgress.json }</pre>
 */
@Service("CleanTaskProgressComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskProgressComponent extends ABaseComponent {

    @Autowired
    CleanTaskRunner runner;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskProgressComponent", memo = "查询清洗任务执行进度", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "instance_id", comment = "执行实例ID（CleanTaskExecute 返回）")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "执行进度与四类计数")
    })
    public Object run(Map param) {
        String instanceId = str(param.get("instance_id")).trim();
        if (instanceId.isEmpty()) {
            throw new RuntimeException("参数 instance_id 必传");
        }
        Map<String, Object> result = runner.queryProgress(instanceId);
        result.put("msg", "查询成功");
        return result;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
