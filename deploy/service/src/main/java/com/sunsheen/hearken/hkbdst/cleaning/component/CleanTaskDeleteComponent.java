package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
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
 * 删除清洗任务。 
 *
 * 不级联删除执行日志：{@code bdst_clean_task_log} 中的历史记录保留，便于追溯。
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskDelete.json }</pre>
 */
@Service("CleanTaskDeleteComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskDeleteComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskDeleteComponent", memo = "删除清洗任务", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "clean_task_id", comment = "清洗任务ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "删除结果")
    })
    public Object run(Map param) {
        String taskId = str(param.get("clean_task_id")).trim();
        if (taskId.isEmpty()) {
            throw new RuntimeException("参数 clean_task_id 必传");
        }

        Map<String, Object> query = new HashMap<String, Object>();
        query.put("clean_task_id", taskId);
        query.put("dataId", "CleanTask.selectTask");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        if (null == list || list.isEmpty()) {
            throw new RuntimeException("未找到清洗任务 " + taskId);
        }

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("clean_task_id", taskId);
        Map<String, Object> saveParam = new HashMap<String, Object>();
        saveParam.put("dataId", "CleanTask.deleteTask");
        saveParam.put("data", data);
        saveData.run(saveParam);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("clean_task_id", taskId);
        result.put("msg", "清洗任务删除成功");
        return result;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
