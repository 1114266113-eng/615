package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.LinkedHashMap;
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
 * 离线开发 · 新建目录 / 流程 / 节点（设计 §2.2 #5，接口 #3/#4/#5 合一）。
 *
 * <pre>
 * POST /data/DevNode.json
 * {
 *   "project_id": "1099...", "parent_id": "0",
 *   "node_type": "node",                     // folder 目录 / flow 作业流程 / node 开发节点
 *   "node_name": "ao_node订单清洗",
 *   "owner_id": "zhangwei",                  // 只收 account（Q9），姓名一律 join 展示
 *   "memo": "选填",
 *   "task_type": "sparksql"                  // node_type=node 时必传（8 种节点类型之一）
 * }
 * → { "catalog_id": "...", "task_id": "...", "msg": "离线开发节点创建成功" }
 * </pre>
 *
 * <p>校验与落库都在 {@link DevCatalogSupport#create} 里（上级只能是项目根 / 目录、同级不重名、
 * 责任人必须是启用用户、节点类型必须是 8 种之一）；本构件只负责取参与拼返回文案。
 * 落库为目录行 + （node 时）节点配置行，节点配置初始 {@code release_state='10'} 未发布。
 */
@Service("DevNodeComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevNodeComponent extends ABaseComponent {

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevNodeComponent", memo = "离线开发：新建目录 / 作业流程 / 离线开发节点", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "project_id", comment = "所属项目ID"),
        @ParamItem(type = "java.lang.String", name = "parent_id", comment = "上级节点ID，挂在项目根下传 0 或空"),
        @ParamItem(type = "java.lang.String", name = "node_type", comment = "对象类型：folder 目录 / flow 作业流程 / node 开发节点"),
        @ParamItem(type = "java.lang.String", name = "node_name", comment = "节点名称"),
        @ParamItem(type = "java.lang.String", name = "owner_id", comment = "责任人（用户 account）"),
        @ParamItem(type = "java.lang.String", name = "memo", comment = "节点描述，选填"),
        @ParamItem(type = "java.lang.String", name = "task_type", comment = "节点类型（node_type=node 时必传）：hive/sparksql/pyspark/python/hiveddl/sync/unstructured/shell"),
        @ParamItem(type = "java.lang.Integer", name = "node_order", comment = "同级排序，选填（默认排在同级最后）"),
        @ParamItem(type = "java.lang.Integer", name = "pos_x", comment = "画布坐标X，选填"),
        @ParamItem(type = "java.lang.Integer", name = "pos_y", comment = "画布坐标Y，选填"),
        @ParamItem(type = "java.lang.String", name = "code_content", comment = "初始脚本内容，选填")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "创建结果：catalog_id / task_id / msg")
    })
    public Object run(Map param) {
        DevCatalogSupport.NodeSpec spec = new DevCatalogSupport.NodeSpec();
        spec.projectId = DevValues.str(param.get("project_id"));
        spec.parentId = DevValues.str(param.get("parent_id"));
        spec.nodeType = DevValues.str(param.get("node_type"));
        spec.nodeName = DevValues.str(param.get("node_name"));
        spec.ownerId = DevValues.str(param.get("owner_id"));
        spec.memo = DevValues.str(param.get("memo"));
        spec.taskType = DevValues.str(param.get("task_type"));
        spec.nodeOrder = DevValues.intOrNull(param.get("node_order"));
        spec.posX = DevValues.intOrNull(param.get("pos_x"));
        spec.posY = DevValues.intOrNull(param.get("pos_y"));
        spec.codeContent = DevValues.str(param.get("code_content"));

        Map<String, Object> created = catalogSupport.create(spec);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("catalog_id", created.get("catalog_id"));
        result.put("task_id", created.get("task_id"));
        result.put("node_type", spec.nodeType);
        result.put("msg", successMessage(spec.nodeType));
        return result;
    }

    private String successMessage(String kind) {
        if (DevNodeConstants.KIND_FOLDER.equals(kind)) {
            return "目录创建成功";
        }
        if (DevNodeConstants.KIND_FLOW.equals(kind)) {
            return "作业流程创建成功";
        }
        return "离线开发节点创建成功";
    }
}
