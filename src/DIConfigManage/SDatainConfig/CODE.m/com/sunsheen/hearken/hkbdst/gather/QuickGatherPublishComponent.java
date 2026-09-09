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
 * 快速采集任务发布/下架：更新 bdst_in_db_config.publish_state。
 * 仅允许操作快速采集任务（gather_type='1'），普通任务不受此接口影响。
 */
@Service("QuickGatherPublishComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class QuickGatherPublishComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "QuickGatherPublishComponent", memo = "快速采集任务发布/下架", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "in_db_config_id", comment = "采集任务ID"),
            @ParamItem(type = "java.lang.String", name = "publish_state", comment = "目标状态：1发布 0下架")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "操作结果")})
    public Object run(Map param) {
        String inDbConfigId = str(param.get("in_db_config_id"));
        String publishState = str(param.get("publish_state"));
        if (isBlank(inDbConfigId)) {
            throw new RuntimeException("参数 in_db_config_id 必传");
        }
        if (!"0".equals(publishState) && !"1".equals(publishState)) {
            throw new RuntimeException("参数 publish_state 仅支持 0(下架) / 1(发布)");
        }

        Map<String, Object> task = selectTask(inDbConfigId);
        if (task == null) {
            throw new RuntimeException("快速采集任务不存在：" + inDbConfigId);
        }

        // 已是目标状态则幂等返回，不重复更新
        if (publishState.equals(str(task.get("publish_state")))) {
            return buildResult(inDbConfigId, publishState, "1".equals(publishState) ? "任务已发布" : "任务已下架");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("in_db_config_id", inDbConfigId);
        data.put("publish_state", publishState);
        Map<String, Object> saveParam = new HashMap<>();
        saveParam.put("dataId", "QuickGather.updatePublishState");
        saveParam.put("data", data);
        saveData.run(saveParam);

        return buildResult(inDbConfigId, publishState, "1".equals(publishState) ? "发布成功" : "下架成功");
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

    private Map<String, Object> buildResult(String inDbConfigId, String publishState, String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("in_db_config_id", inDbConfigId);
        result.put("publish_state", publishState);
        result.put("msg", msg);
        return result;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
