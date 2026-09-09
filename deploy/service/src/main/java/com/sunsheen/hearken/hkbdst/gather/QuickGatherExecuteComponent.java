package com.sunsheen.hearken.hkbdst.gather;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 快速采集任务立即执行：复用系统原有采集执行链路（StructuredGatherDataComponent）。
 * 前置校验：任务存在、已发布、字段映射完整；执行内部异步，本接口立即返回启动信息。
 */
@Service("QuickGatherExecuteComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class QuickGatherExecuteComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("StructuredGatherCheckComponent")
    IDataPort gatherCheck;

    @Autowired
    @Qualifier("StructuredGatherDataComponent")
    IDataPort gatherData;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "QuickGatherExecuteComponent", memo = "快速采集任务立即执行", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "in_db_config_id", comment = "采集任务ID")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "执行提交结果")})
    public Object run(Map param) {
        String inDbConfigId = str(param.get("in_db_config_id"));
        if (isBlank(inDbConfigId)) {
            throw new RuntimeException("参数 in_db_config_id 必传");
        }

        Map<String, Object> task = selectTask(inDbConfigId);
        if (task == null) {
            throw new RuntimeException("快速采集任务不存在：" + inDbConfigId);
        }
        if (!"1".equals(str(task.get("publish_state")))) {
            throw new RuntimeException("任务[" + str(task.get("in_db_config_name")) + "]未发布，请先发布后再执行");
        }

        // 执行前校验字段映射（复用系统原有检查构件；code=1 表示存在未配置的源字段）
        Map<String, Object> checkResult = (Map<String, Object>) gatherCheck.run(param);
        if (checkResult != null && Integer.valueOf(1).equals(checkResult.get("code"))) {
            throw new RuntimeException("执行前检查未通过：" + str(checkResult.get("msg")));
        }

        // 复用系统原有采集执行，内部异步执行并立即返回启动信息
        Object runResult = gatherData.run(param);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("in_db_config_id", inDbConfigId);
        result.put("task_name", str(task.get("in_db_config_name")));
        if (runResult instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> runMap = (Map<String, Object>) runResult;
            result.putAll(runMap);
        }
        result.put("msg", "采集任务已提交执行");
        return result;
    }

    private Map<String, Object> selectTask(String inDbConfigId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "QuickGather.selectTaskById");
        param.put("in_db_config_id", inDbConfigId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
