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
import java.util.List;
import java.util.Map;

/**
 * 按数据层(ods/dw)查询可用资料集列表。
 * 入参 layer 仅接受 ods / dw：
 *   ods -> 目标连接 db_schema = hkbdst-ods（ODS 库）
 *   dw  -> 目标连接 db_schema = hkbdst-dw（DW 库）
 * 层 -> db_schema 的映射在本构件内完成；DM 只按具名参数 :db_schema 过滤。
 * 返回该层下「已发布(rescatalog_state='20') + 已配置目标连接 + 已建物理表(table_code)」的资料集，可直接作为清洗任务的源/目标。
 * 端点：POST /sunsheen_system/service/json/CleanTaskDataset.json
 */
@Service("CleanTaskDatasetComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanTaskDatasetComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanTaskDatasetComponent", memo = "按数据层(ods/dw)查询可用资料集列表", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "layer", comment = "数据层：ods / dw")
    })
    @Returns({
            @ReturnItem(type = "java.util.List", name = "result", comment = "资料集列表")
    })
    public Object run(Map param) {
        String layer = str(param.get("layer")).trim().toLowerCase();
        if (!"ods".equals(layer) && !"dw".equals(layer)) {
            throw new RuntimeException("参数 layer 仅支持 ods 或 dw，当前传入：" + str(param.get("layer")));
        }
        // ods → hkbdst-ods（ODS 库）；dw → hkbdst-dw（DW 库）
        // 与 DataOnDemandMetaComponent.resolvePersistenceUnit 的 db_schema 口径一致
        String dbSchema = "ods".equals(layer) ? "hkbdst-ods" : "hkbdst-dw";

        Map<String, Object> query = new HashMap<String, Object>();
        query.put("db_schema", dbSchema);
        query.put("dataId", "CleanTask.selectRescatalogByLayer");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(query);
        return list;
    }

    private String str(Object value) {
        return null == value ? "" : String.valueOf(value);
    }
}
