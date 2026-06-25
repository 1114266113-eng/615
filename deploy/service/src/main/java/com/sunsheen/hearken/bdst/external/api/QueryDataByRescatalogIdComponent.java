package com.sunsheen.hearken.bdst.external.api;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集数据查询组件
 */
@Service("com.sunsheen.hearken.bdst.external.api.QueryDataByRescatalogIdComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QueryDataByRescatalogIdComponent extends ABaseComponent {
 
    
    @Autowired
    InterfaceUtils interfaceUtils;

    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;

    @Override
    @WebRemote
    @Component(name = "com.sunsheen.hearken.bdst.external.api.QueryDataByRescatalogIdComponent", memo = "资料集数据查询组件", type = "data")
    @Params({
        @ParamItem(type = "String", name = "dataId", comment = "dataId")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        if(param.get("dataId") == null){
            throw new RuntimeException("参数dataId必传");
        }
        String dataId = param.get("dataId").toString();
        if(dataId.isEmpty()){
            throw new RuntimeException("参数dataId不能为空");
        }
        String statementName = (String) daoEngineComponent.executeFunc("getStatementName", param); // jform.getDaoMapping().getStatementName(dataId);
        
        String componentString = String.format("%s%sQueryDataByRescatalogIdComponent", statementName.substring(0, 1).toUpperCase(), statementName.substring(1));
        IDataPort component = interfaceUtils.getIDataPortByComponentName(componentString);
        
        return component.run(param);
    }
}
