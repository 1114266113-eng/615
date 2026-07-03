package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("RoleComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class RoleComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
    
    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "RoleComponent", memo = "树结构构件",type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "dataId", comment = "数据源id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        // 1. 查询数据
        param.put("dataId","selectPermission.selectPermission");
        List<Map> list = (List<Map>) queryData.run(param);
        
        // 2. 转换成树形格式
        List<Map> tree = buildTree(list);
        
        return tree;
    }
    
    /**
     * 将平铺数据转换成树形结构
     */
    private List<Map> buildTree(List<Map> list) {
        if (list == null || list.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 1. 创建 id -> 节点 的映射
        Map<String, Map> nodeMap = new HashMap<>();
        for (Map node : list) {
            String id = String.valueOf(node.get("resource_id"));
            node.put("children", new ArrayList<>());
            nodeMap.put(id, node);
        }
        
        // 2. 建立父子关系
        List<Map> rootList = new ArrayList<>();
        for (Map node : list) {
            Object belongtoObj = node.get("parent_id");
            String belongto = belongtoObj != null ? String.valueOf(belongtoObj) : null;
            String id = String.valueOf(node.get("resource_id"));
            
            // 判断是否是根节点
            if (belongto == null || belongto.equals("0") || belongto.equals("-1")) {
                rootList.add(node);
            } else {
                // 找到父节点，添加到父节点的children中
                Map parent = nodeMap.get(belongto);
                if (parent != null) {
                    List<Map> children = (List<Map>) parent.get("children");
                    children.add(node);
                } else {
                    // 找不到父节点，作为根节点
                    rootList.add(node);
                }
            }
        }
        
        // 3. 按sort_order排序
        sortTree(rootList);
        
        return rootList;
    }
    
    /**
     * 递归排序
     */
    private void sortTree(List<Map> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        
        // 按sort_order排序
        nodes.sort((a, b) -> {
            Integer orderA = (Integer) a.getOrDefault("sort_order", 0);
            Integer orderB = (Integer) b.getOrDefault("sort_order", 0);
            return orderA.compareTo(orderB);
        });
        
        // 递归排序子节点
        for (Map node : nodes) {
            List<Map> children = (List<Map>) node.get("children");
            if (children != null && !children.isEmpty()) {
                sortTree(children);
            }
        }
    }
}