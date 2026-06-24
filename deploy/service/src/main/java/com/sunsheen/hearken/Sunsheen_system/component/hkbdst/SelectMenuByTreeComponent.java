package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

@Service("SelectMenuByTreeComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectMenuByTreeComponent extends ABaseComponent {
  @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
   @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "SelectMenuByTreeComponent", memo = "菜单树结构",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "dataId", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        int i=1/0;
           param.put("dataId", "menuManagement.selectMenu");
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
        dataObj.put("sequence", data.get("sequence") != null ? data.get("sequence") : 0);
        dataObj.put("iconcls", data.get("iconcls") != null ? data.get("iconcls") : "");
        dataObj.put("resource_type", data.get("resource_type") != null ? data.get("resource_type") : "");
        dataObj.put("component_path", data.get("component_path") != null ? data.get("component_path") : "");
        dataObj.put("resource_code", data.get("resource_code") != null ? data.get("resource_code") : "");
        dataObj.put("resource_name", data.get("resource_name") != null ? data.get("resource_name") : "");
        dataObj.put("sequence", data.get("sequence") != null ? data.get("sequence") : "");
        dataObj.put("grade", data.get("grade") != null ? data.get("grade") : "");
        dataObj.put("is_hide", data.get("is_hide") != null ? data.get("is_hide") : "");
        dataObj.put("is_link", data.get("is_link") != null ? data.get("is_link") : "");
        treeNode.put("data", dataObj);
        // 其他属性
        treeNode.put("expanded", false);
        treeNode.put("iconcls", data.get("iconcls") != null ? data.get("iconcls") : "");
        treeNode.put("id", String.valueOf(data.get("id")));
        treeNode.put("belongto", data.get("belongto") != null ? String.valueOf(data.get("belongto")) : "");
        treeNode.put("leaf", true);  // 默认为叶子节点，后面会更新
        treeNode.put("text", data.get("text") != null ? data.get("text") : "");
        treeNode.put("cls", "");
        treeNode.put("children", new ArrayList<>());
        
        return treeNode;
    }
}
