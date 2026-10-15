package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 查询节点被哪个作业流程引用（删除前的提示用）。
 *
 * <pre>
 * POST /data/DevNodeUsage.json
 * { "catalog_id": "...", "project_id": "..." }
 * → [ { "flow_id": "...", "flow_name": "...", "node_id": "...", "node_name": "..." } ]
 * </pre>
 *
 * <p>引用口径：{@code bdst_dev_catalog.flow_id} = 节点归属的流程（画布节点就是节点定义本身，不再有副本）。
 * 返回空数组表示该节点没有上任何流程画布（普通目录下的独立节点定义）；一个节点同时只归属一个流程，
 * 所以结果最多 1 条。查询失败（如 {@code flow_id} 迁移列未执行）时 {@link DevCatalogSupport#nodeUsage}
 * 降级为空列表并记告警，因此这个接口始终返回 200，前端删除前的提示不会因此报错。
 */
@Service("DevNodeUsageComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevNodeUsageComponent extends ABaseComponent {

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevNodeUsageComponent", memo = "离线开发：查询节点被哪些作业流程使用", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "catalog_id", comment = "节点定义ID"),
        @ParamItem(type = "java.lang.String", name = "project_id", comment = "限定项目ID，选填")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "使用记录：flow_id / flow_name / node_id / node_name")
    })
    public Object run(Map param) {
        List<Map<String, Object>> usage = catalogSupport.nodeUsage(
                DevValues.str(param.get("catalog_id")), DevValues.str(param.get("project_id")));
        return usage;
    }
}
