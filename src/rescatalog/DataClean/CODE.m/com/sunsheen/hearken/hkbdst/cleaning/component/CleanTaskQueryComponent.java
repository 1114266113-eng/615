package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.hearken.hkbdst.cleaning.config.RuleJsonLoader;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 清洗任务详情（仅详情，列表走通用构件 {@code /data/GridData.json?dataId=CleanTask.selectTaskList}）。 
 *
 * 详情额外组装两块通用构件拼不出来的内容：
 * <ul>
 *   <li>完整的 {@code rule_json}（longtext，列表场景刻意不返回）；</li>
 *   <li>源资料集的字段清单 {@code columns}，供前端渲染规则配置时的列名下拉框。</li>
 * </ul>
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanTaskQuery.json }</pre>
 */
@Service("CleanTaskQueryComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskQueryComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    CleanTaskExecutorComponent executor;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskQueryComponent", memo = "查询清洗任务详情", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "clean_task_id", comment = "清洗任务ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "任务详情")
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

        Map<String, Object> task = new HashMap<String, Object>(list.get(0));
        // 库里是 longtext，这里还原成对象，与保存接口的入参形态保持一致（前端无需 JSON.parse）
        Object dbRule = task.get("rule_json");
        task.put("rule_json",
                dbRule instanceof CharSequence
                        ? RuleJsonLoader.parseToObject(dbRule.toString())
                        : dbRule);
        // 源资料集字段清单，供前端配置规则时选择列名
        task.put("columns", executor.loadMetadata(str(task.get("source_rescatalog_id"))));
        return task;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
