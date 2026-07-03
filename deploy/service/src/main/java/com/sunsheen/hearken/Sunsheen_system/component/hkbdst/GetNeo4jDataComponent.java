package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.ObjectUtil;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
@Service("GetNeo4jDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GetNeo4jDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    private  GetNeo4jLabelDataComponent neo4jLabelDataComponent;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "GetNeo4jDataComponent", memo = "获取neo4j的数据",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        Map result = new HashMap();
        Object label = param.get("label");
        if (label==null|| ObjectUtil.isEmpty(label)){
            Object run = neo4jLabelDataComponent.run(param);
            result.put("result",run);
            result.put("type","label");
            return result;
        }
        String connectId = MapUtils.getString(param, "connectId");
         String limit = (String)param.get("limit");
         if (StringUtils.isEmpty(limit)){
             param.put("limit", "200");
         }
        try {
        if (StringUtils.isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }

        param.put("dataId", "StructuredGather.selectConfigById");
        List<Map> run = (List<Map>) queryData.run(param);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }
        Map<String, Object> connectInfo = run.get(0);
        Map config =new HashMap();
        config.put("url",MapUtils.getString(connectInfo,"url_config")+MapUtils.getString(connectInfo,"db_server_ip")+":"+MapUtils.getString(connectInfo,"db_server_port"));
        config.put("username",MapUtils.getString(connectInfo,"db_username"));
        config.put("password",MapUtils.getString(connectInfo,"db_password"));
        ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).addDataSource(connectId,config);
        param.put("dataId", "selectNeo4jData.getDatas");
        param.put("persistenceUnit", connectId);
         Object run1 = queryData.run(param);
         result.put("result",run1);
         result.put("type","neo4j");
         return result;
        }catch (Exception e){
            throw  new RuntimeException(e);
        }
    }
}
