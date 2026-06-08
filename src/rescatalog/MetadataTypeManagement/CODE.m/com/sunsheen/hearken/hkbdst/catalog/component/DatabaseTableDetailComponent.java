package com.sunsheen.hearken.hkbdst.catalog.component;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 数据库表详情构件
 * 返回数据库表的详细信息，包括字段、主键、索引等
 */
@Service("DatabaseTableDetailComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DatabaseTableDetailComponent extends ABaseComponent {
    
    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "DatabaseTableDetailComponent", memo = "获取数据库表详细信息（字段、主键、索引）", type = "data")
    @Params({
        @ParamItem(type = "String", name = "connection_id", comment = "数据库连接ID"),
        @ParamItem(type = "java.util.List", name = "tableNames", comment = "指定表名列表，可选，不传则查询所有表")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "包含tables、tableCount、databaseType")
    })
    public Object run(Map param) {

        List<String> specificTableNames = (List<String>) param.get("tableNames");
        
        Map map = (Map) databaseConnection.run(param);
        Connection connection = (Connection) map.get("connection");
        DatabaseType dbType = (DatabaseType) map.get("dbType");
        String db_username = (String) map.get("db_username");
        List<Map<String, Object>> tableList;
        try {
            if (specificTableNames != null && !specificTableNames.isEmpty()) {
                // 查询指定表列表（批量查询，减少数据库查询次数）
                tableList = DatabaseUtil.getTableDetails(connection, dbType, db_username, specificTableNames);
            } else {
                // 查询所有表
                tableList = DatabaseUtil.getAllTableDetails(connection, dbType, db_username);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("tables", tableList);
            result.put("tableCount", tableList.size());
            result.put("databaseType", dbType.name());

            return result;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("查询失败", e);
        }
    }
}
