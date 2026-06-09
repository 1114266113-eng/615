package com.sunsheen.hearken.hkbdst.rescatalog;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.util.SqlExecutor;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集数据构件
 */
@Service("com.sunsheen.hearken.hkbdst.rescatalog.dataComponent")
@BixComponentPackage(dirname = "hkbdst/rescatalogdata", type = "SYSTEM")
public class DataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote
    @Component(name = "com.sunsheen.hearken.hkbdst.rescatalog.dataComponent", memo = "获取资料集数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");
        
        if (rescatalog_id == null || rescatalog_id.isEmpty()) {
            throw new RuntimeException("rescatalog_id不能为空");
        }
        Map pa = new HashMap<>();
        pa.put("rescatalog_id", rescatalog_id);
        pa.put("dataId", "RescatalogData.getRescatalog");
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(pa);
        if(resultList == null || resultList.isEmpty()){
            throw new RuntimeException("未找到rescatalog_id为" + rescatalog_id + "的资料集");
        }
        //关联的资料集字段
        pa.put("dataId", "RescatalogData.getClomn");
        List<Map<String, Object>> clomnList = (List<Map<String, Object>>) queryDataForList.run(pa);
        
        String table_code = (String) resultList.get(0).get("table_code");
        String target_connect_id = (String) resultList.get(0).get("target_connect_id");
        //根据连接ID获取数据库连接
        Connection conn = (Connection) ((Map)databaseConnection.run(target_connect_id)).get("connection");
        List<Map<String, Object>> tableData = null;
        try {
            tableData = SqlExecutor.queryTableData(conn, table_code);
        } catch (SQLException e) {
            // TODO Auto-generated catch block 
            e.printStackTrace();
        }
        return tableData;
    }

}
