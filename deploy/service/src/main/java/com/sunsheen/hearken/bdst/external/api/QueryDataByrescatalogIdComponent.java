package com.sunsheen.hearken.bdst.external.api;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集数据查询组件
 */
@Service("com.sunsheen.hearken.bdst.external.api.QueryDataByrescatalogIdComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class QueryDataByrescatalogIdComponent extends ABaseComponent {

    
    // @Autowired
    // @Qualifier("GetDatabaseConnectionByIdComponent")
    // IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "com.sunsheen.hearken.bdst.external.api.QueryDataByrescatalogIdComponent", memo = "资料集数据查询组件", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");
        Map pa = new HashMap<>();
        if (rescatalog_id != null && !rescatalog_id.trim().isEmpty()) {
            pa.put("rescatalog_id", rescatalog_id);
            pa.put("dataId", "RescatalogMsg.getMsg");
        }else{
            throw new RuntimeException("参数rescatalog_id资料集ID不能为空");
        }
        List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);
        if (list != null && !list.isEmpty()) {
            Map<String, Object> map = list.get(0);
        }else{
            throw new RuntimeException("资料集数据不存在");
        }
        return list;
    }
}
