package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * 离线开发 · 编辑目录属性（名称 / 负责人 / 描述）。
 *
 * <pre>
 * POST /data/DevCatalogSave.json
 * {
 *   "catalog_id": "...", "node_name": "ods", "owner_id": "admin", "memo": "贴源层"
 * }
 * → { "catalog_id": "...", "node_name": "ods", "msg": "已保存" }
 * </pre>
 *
 * <p><b>只适用于目录</b>：作业流程走 {@link DevFlowScheduleComponent}（流程属性 / 调度），
 * 离线开发节点走 {@link DevTaskSaveComponent}（节点名称 / 负责人 / 描述）。
 *
 * <p><b>字段级更新语义</b>：传了哪个字段就更新哪个字段；{@code node_name} 改名时
 * 复用同级重名校验（{@link DevCatalogSupport#checkSiblingName}），目录改名不影响子节点
 * （{@code parent_id} 不变）。{@code owner_id} 传空串表示不修改。
 */
@Service("DevCatalogSaveComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevCatalogSaveComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevCatalogSaveComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevCatalogSupport catalogSupport;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevCatalogSaveComponent", memo = "离线开发：编辑目录属性（名称 / 负责人 / 描述）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "catalog_id", comment = "目录ID（bdst_dev_catalog.catalog_id，且 node_type 必须为 folder）"),
        @ParamItem(type = "java.lang.String", name = "node_name", comment = "目录名称（改名，选填；同级不允许重名）"),
        @ParamItem(type = "java.lang.String", name = "owner_id", comment = "责任人（用户 account），选填，传空串不修改"),
        @ParamItem(type = "java.lang.String", name = "memo", comment = "目录描述，选填，传空串表示清空")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果：catalog_id / node_name / msg")
    })
    @Transactional
    public Object run(Map param) {
        String catalogId = DevValues.str(param.get("catalog_id"));
        if (catalogId.isEmpty()) {
            throw new RuntimeException("参数 catalog_id 必传");
        }
        Map<String, Object> catalog = catalogSupport.requireCatalogOfKind(catalogId, DevNodeConstants.KIND_FOLDER);
        String nodeName = DevValues.str(catalog.get("node_name"));

        // 1. 名称（改名，选填，传了才更新）：同级不允许重名
        if (DevValues.has(param, "node_name")) {
            String newName = catalogSupport.requireNodeName(DevValues.str(param.get("node_name")));
            if (!newName.equals(nodeName)) {
                catalogSupport.checkSiblingName(DevValues.str(catalog.get("parent_id")), newName, catalogId);
                dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_NAME, row("catalog_id", catalogId,
                        "node_name", newName));
                nodeName = newName;
            }
        }

        // 2. 责任人 / 描述（选填，传了才更新）
        if (DevValues.has(param, "owner_id") && !DevValues.str(param.get("owner_id")).isEmpty()) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_OWNER, row("catalog_id", catalogId,
                    "owner_id", catalogSupport.requireOwner(DevValues.str(param.get("owner_id")))));
        }
        if (DevValues.has(param, "memo")) {
            dataPort.save(DevNodeConstants.ID_UPDATE_CATALOG_MEMO, row("catalog_id", catalogId,
                    "memo", DevValues.str(param.get("memo"))));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("catalog_id", catalogId);
        result.put("node_name", nodeName);
        result.put("msg", "已保存");
        logger.info("编辑目录：catalog_id={}，node_name={}", catalogId, nodeName);
        return result;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
