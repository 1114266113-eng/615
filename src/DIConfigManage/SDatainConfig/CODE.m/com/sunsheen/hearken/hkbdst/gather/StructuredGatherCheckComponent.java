package com.sunsheen.hearken.hkbdst.gather;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 采集任务开始前检查构件。
 *
 * 按采集任务配置 ID（in_db_config_id）读取字段映射（bdst_in_db_fieldmapping），
 * 逐项检查「源字段英文名(source_field)」是否已配置（非空且非空白）。
 * 未配置的项以其「目的字段中文名(目的字段英文名)」汇总到 msg，code=1；
 * 全部已配置则 code=0。
 */
@Service("StructuredGatherCheckComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class StructuredGatherCheckComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "StructuredGatherCheckComponent", memo = "采集任务开始前检查源字段英文名配置", type = "data")
    @Params({
        @ParamItem(type = "String", name = "in_db_config_id", comment = "采集任务配置ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "返回 {code,msg}，code=0正常/1存在未配置项")
    })
    public Object run(Map param) {
        String in_db_config_id = (String) param.get("in_db_config_id");
        if (in_db_config_id == null || in_db_config_id.trim().isEmpty()) {
            throw new RuntimeException("in_db_config_id不能为空");
        }

        Map<String, Object> query = new HashMap<String, Object>();
        query.put("in_db_config_id", in_db_config_id);
        query.put("dataId", "StructuredGather.getfield");
        List<Map<String, Object>> fieldList =
                (List<Map<String, Object>>) queryDataForList.run(query);

        Map<String, Object> result = new HashMap<String, Object>();

        // 边界：没有任何字段映射，视为未配置
        if (fieldList == null || fieldList.isEmpty()) {
            result.put("code", 1);
            result.put("msg", "未配置字段映射关系");
            return result;
        }

        List<String> missing = new ArrayList<String>();
        for (Map<String, Object> field : fieldList) {
            String sourceField = str(field.get("source_field"));
            if (sourceField.isEmpty()) {
                missing.add(buildTargetLabel(field));
            }
        }

        if (missing.isEmpty()) {
            result.put("code", 0);
            result.put("msg", "源字段英文名配置正常");
        } else {
            result.put("code", 1);
            result.put("msg", String.join("、", missing) + " 没有配置源字段英文名");
        }
        return result;
    }

    /**
     * 根据字段映射生成「目的字段中文名(目的字段英文名)」标签。
     * 两字段任一为空时退化使用另一字段；两者皆空时返回"未知字段"，避免 msg 出现 null(null)。
     */
    private String buildTargetLabel(Map<String, Object> field) {
        String cn = str(field.get("target_field_name"));
        String en = str(field.get("target_field"));
        if (cn.isEmpty() && en.isEmpty()) {
            return "未知字段";
        }
        if (cn.isEmpty()) {
            return en;
        }
        if (en.isEmpty()) {
            return cn;
        }
        return cn + "(" + en + ")";
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value).trim();
    }
}
