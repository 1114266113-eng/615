package com.sunsheen.hearken.hkbdst.publish.component;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.hearken.hkbdst.publish.service.TableVersionService;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 表版本与变更记录查询构件。
 *
 * <p>供「大数据资源管理系统 / 多维度建模版本管理 / 版本控制」页面展示：
 * 每次发布产生的字段新增/删除变更，以及对应的版本快照表（v1、v2…）。
 */
@Service("TableVersionQueryComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class TableVersionQueryComponent extends ABaseComponent {

    @Autowired
    private TableVersionService tableVersionService;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "TableVersionQueryComponent", memo = "表版本与变更记录查询", type = "data")
    @Params({
        @ParamItem(type = "String", name = "table_code", comment = "表编码，可选，支持模糊匹配")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "版本列表，含变更明细")
    })
    public Object run(Map param) {
        Object tableCode = param == null ? null : param.get("table_code");
        List<Map<String, Object>> versions =
                tableVersionService.listVersions(tableCode == null ? null : tableCode.toString());
        return versions;
    }
}
