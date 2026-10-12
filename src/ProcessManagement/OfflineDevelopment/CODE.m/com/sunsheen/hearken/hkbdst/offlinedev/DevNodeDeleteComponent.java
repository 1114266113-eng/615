package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 删除节点（设计 §2.2 #7）。
 *
 * <pre>
 * POST /data/DevNodeDelete.json
 * { "catalog_id": "...", "cascade": true, "force": false }
 * → { "deleted_catalog": 3, "deleted_task": 2, "deleted_edge": 4 }
 * </pre>
 *
 * <p>删除语义（与设计一致）：{@code bdst_dev_catalog} 软删（{@code node_state='00'}，运行历史仍可追溯）、
 * {@code bdst_dev_task} 与 {@code bdst_dev_flow_edge} 物理删；删目录时递归收集子孙一并处理。
 *
 * <p>删除保护：{@code force=false} 时若子树里任一流有 waiting / running 实例，或任一批次已发布
 * （{@code release_state='20'}），直接拒绝并说明原因。强制删除（{@code force=true}）会跳过保护，
 * 只建议在处理脏数据时使用——运行中的实例不会被终止，但画布定义会消失。
 */
@Service("DevNodeDeleteComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevNodeDeleteComponent extends ABaseComponent {

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevNodeDeleteComponent", memo = "离线开发：删除节点（级联软删目录 + 物理删脚本/连线）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "catalog_id", comment = "待删除节点ID（目录 / 流程 / 节点）"),
        @ParamItem(type = "java.lang.Boolean", name = "cascade", comment = "是否级联删除子孙，默认 true"),
        @ParamItem(type = "java.lang.Boolean", name = "force", comment = "是否跳过运行中/已发布保护，默认 false")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "删除计数：deleted_catalog / deleted_task / deleted_edge")
    })
    @Transactional
    public Object run(Map param) {
        String catalogId = DevValues.str(param.get("catalog_id"));
        boolean force = DevValues.boolValue(param.get("force"), false);
        boolean cascade = DevValues.boolValue(param.get("cascade"), true);

        Map<String, Object> target = catalogSupport.requireCatalog(catalogId);
        List<Map<String, Object>> subtree = cascade
                ? catalogSupport.subtree(catalogId)
                : java.util.Collections.singletonList(target);

        catalogSupport.assertDeletable(subtree, force);
        Map<String, Object> result = new LinkedHashMap<>(catalogSupport.cascadeDelete(subtree));
        result.put("catalog_id", catalogId);
        result.put("node_name", target.get("node_name"));
        result.put("msg", "已删除[" + target.get("node_name") + "]"
                + (subtree.size() > 1 ? "及其 " + (subtree.size() - 1) + " 个子节点" : ""));
        return result;
    }
}
