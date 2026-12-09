package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("SelectUnstructureConfigComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectUnstructureConfigComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GridDataComponent")
    IDataPort gridData;
    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "SelectUnstructureConfigComponent", memo = "查询非结构化采集任务",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        String rescatalogTypeId = (String) param.get("rescatalog_type_id");
        param.put("dataId", "FileInGather.selectUnstructureConfig");
        // ALL 表示不按资源目录过滤（ODS 资料集新增的采集配置也要能展示）
        if (!StringUtils.isEmpty(rescatalogTypeId) && !"ALL".equalsIgnoreCase(rescatalogTypeId)) {
            // 递归获取所有子节点ID
            String allChildIds = getAllChildIds(rescatalogTypeId);
            param.put("rescatalog_type_id", allChildIds);
        } else {
            param.remove("rescatalog_type_id");
        }
        return gridData.run(param);
    }

    /**
     * 递归获取所有子节点ID
     * @param parentId 父节点ID
     * @return 所有子节点ID，用逗号分隔
     */
    private String getAllChildIds(String parentId) {
        // 获取直接子节点
        Map data = new HashMap();
        data.put("dataId", "RescatalogType.selectNodeByBelongto");
        data.put("belongto", parentId);
        List<Map> children = (List<Map>) queryDataForList.run(data);

        if (children == null || children.isEmpty()) {
            return parentId;
        }

        StringBuilder sb = new StringBuilder();
        sb.append(parentId).append(",");

        for (Map child : children) {
            String childId = (String) child.get("id");
            // 递归获取子节点的所有子节点
            String childAllIds = getAllChildIds(childId);
            sb.append(childAllIds).append(",");
        }

        // 移除末尾多余的逗号
        if (sb.length() > 0) {
            sb.deleteCharAt(sb.length() - 1);
        }

        return sb.toString();
    }
}
