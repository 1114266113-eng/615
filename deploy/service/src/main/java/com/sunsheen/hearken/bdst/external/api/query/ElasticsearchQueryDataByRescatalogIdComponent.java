package com.sunsheen.hearken.bdst.external.api.query;


import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * Elasticsearch资料集数据查询组件
 */
@Service("ElasticsearchQueryDataByRescatalogIdComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class ElasticsearchQueryDataByRescatalogIdComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @Component(name = "ElasticsearchQueryDataByRescatalogIdComponent", memo = "Elasticsearch资料集数据查询组件", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");
        if(rescatalog_id == null){
            throw new RuntimeException("参数rescatalog_id必传");
        }
        if(rescatalog_id.isEmpty()){
            throw new RuntimeException("参数rescatalog_id不能为空");
        }
        Map pa = new HashMap<>();
        pa.put("rescatalog_id", rescatalog_id);
        pa.put("dataId", "RescatalogMsg.select00");
        List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);
        String connent_id = list.get(0).get("connect_id").toString();
        if(!ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).containDataSource(connent_id)){
            ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connent_id, list.get(0));
        }
        
        Map map = new HashMap<>();
        map.putAll(param);
        map.put("system_persistenceUnit", connent_id);
        map.put("system_table_code", list.get(0).get("table_code").toString());
        return queryDataForList.run(map);
    }
}
