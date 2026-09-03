package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.hkbdst.cleaning.component.CleanTaskExecutorComponent.PreviewResult;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleJsonLoader;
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
 * 清洗试跑预览：抽样若干行执行规则链，返回清洗前后逐字段对比，不写目标库。
 *
 * 支持传入临时 {@code rule_json} 覆盖库中的配置（不落库），
 * 便于前端做「改规则 → 立刻看效果」的闭环。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskPreview.json }</pre>
 */
@Service("CleanTaskPreviewComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskPreviewComponent extends ABaseComponent {

    @Autowired
    CleanTaskExecutorComponent executor;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskPreviewComponent", memo = "清洗规则试跑预览（不写库）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "clean_task_id", comment = "清洗任务ID"),
            @ParamItem(type = "java.util.Map", name = "rule_json", comment = "临时规则对象，可选；非空时覆盖库中配置且不落库，形如 {version:1, rules:[...]}"),
            @ParamItem(type = "java.lang.Integer", name = "limit", comment = "抽样行数，默认20，最多200")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "清洗前后对比与统计")
    })
    public Object run(Map param) {
        String taskId = str(param.get("clean_task_id")).trim();
        if (taskId.isEmpty()) {
            throw new RuntimeException("参数 clean_task_id 必传");
        }
        String ruleJson = RuleJsonLoader.writeAsString(param.get("rule_json")).trim();
        Integer limit = null;
        if (null != param.get("limit") && !str(param.get("limit")).trim().isEmpty()) {
            limit = Integer.valueOf(str(param.get("limit")).trim());
        }

        PreviewResult preview = executor.preview(taskId, ruleJson.isEmpty() ? null : ruleJson, limit);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("clean_task_id", taskId);
        result.putAll(preview.toMap());
        result.put("msg", "清洗试跑完成");
        return result;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
