package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Service("TreeDerpartmentComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class TreeDerpartmentComponent extends ABaseComponent {
    
    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
    

      @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "TreeDerpartmentComponent", memo = "组织树结构",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "dataId", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        param.put("dataId", "organizationManagement.selectDepartment");
         List<Map<String, Object>> flatList = (List<Map<String, Object>>) queryData.run(param);
         if (flatList.size()>0) {
            
          // 1. 创建ID到节点的映射
        Map<Object, Map<String, Object>> nodeMap = new HashMap<>();
        
        for (Map<String, Object> item : flatList) {
            // 构建树节点
            Map<String, Object> treeNode = buildTreeNode(item);
            nodeMap.put(treeNode.get("id"), treeNode);
        }
        
        // 2. 构建树形结构
        List<Map<String, Object>> rootList = new ArrayList<>();
        
        for (Map<String, Object> node : nodeMap.values()) {
            Object belongto = node.get("belongto");
            
            // 判断是否为根节点（belongto 为 null、空字符串或0）
            if (belongto == null || "".equals(belongto) || "0".equals(belongto.toString())) {
                rootList.add(node);
            } else {
                // 找到父节点，将当前节点添加到父节点的children中
                Map<String, Object> parent = nodeMap.get(belongto);
                if (parent != null) {
                    List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                    if (children == null) {
                        children = new ArrayList<>();
                        parent.put("children", children);
                    }
                    children.add(node);
                } else {
                    // 父节点不存在，作为根节点
                    rootList.add(node);
                }
            }
        }
        return rootList;
    }
    return new ArrayList<>();
}
     /**
     * 构建树节点
     * @param data 原始数据
     * @return 树节点
     */
    private static Map<String, Object> buildTreeNode(Map<String, Object> data) {
        Map<String, Object> treeNode = new LinkedHashMap<>();
        
        // 基础属性
        treeNode.put("checkbox", false);
        treeNode.put("checked", false);
        
        // data 对象（原始数据）
        Map<String, Object> dataObj = new LinkedHashMap<>();
        dataObj.put("id", data.get("id"));
        dataObj.put("belongto", data.get("belongto") != null ? data.get("belongto") : "");
        dataObj.put("text", data.get("text") != null ? data.get("text") : "");
        dataObj.put("tel", data.get("tel") != null ? data.get("tel") : "");
        dataObj.put("email", data.get("email") != null ? data.get("email") : "");
        dataObj.put("sequence", data.get("sequence") != null ? data.get("sequence") : 0);
        dataObj.put("memo", data.get("memo") != null ? data.get("memo") : "");
        dataObj.put("enable", data.get("enable") != null ? data.get("enable") : 0);
        
        treeNode.put("data", dataObj);
        
        // 其他属性
        treeNode.put("expanded", false);
        treeNode.put("iconCls", "");
        treeNode.put("id", String.valueOf(data.get("id")));
        treeNode.put("belongto", data.get("belongto") != null ? String.valueOf(data.get("belongto")) : "");
        treeNode.put("leaf", true);  // 默认为叶子节点，后面会更新
        treeNode.put("text", data.get("text") != null ? data.get("text") : "");
        treeNode.put("cls", "");
        treeNode.put("children", new ArrayList<>());
        
        return treeNode;
    }
}
