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
 * 数据库表DDL获取构件
 * 根据connection_id获取指定表或所有表的DDL语句
 */
@Service("DatabaseTableDDLComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DatabaseTableDDLComponent extends ABaseComponent {

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "DatabaseTableDDLComponent", memo = "获取数据库表的DDL语句，支持指定表或所有表", type = "data")
    @Params({
        @ParamItem(type = "String", name = "connection_id", comment = "数据库连接ID"),
        @ParamItem(type = "java.util.List", name = "tableNames", comment = "表名列表，为空则获取所有表")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "包含ddlMap、tableCount、databaseType")
    })
    public Object run(Map param) {
        Map map = (Map) databaseConnection.run(param);
        Connection connection = (Connection) map.get("connection");
        DatabaseType dbType = (DatabaseType) map.get("databaseType");
        String db_username = (String) map.get("db_username");

        List<String> tableNames = (List<String>) param.get("tableNames");
        
        try {
            Map<String, String> ddlMap;

            if (tableNames == null || tableNames.isEmpty()) {
                // 获取所有表的DDL
                ddlMap = DatabaseUtil.getAllTablesDDL(connection, dbType);
            } else {
                // 获取指定表的DDL
                ddlMap = DatabaseUtil.getTablesDDL(connection, dbType, tableNames);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("ddlMap", ddlMap);
            result.put("tableCount", ddlMap.size());
            result.put("databaseType", dbType.name());

            return result;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("获取表DDL失败: " + e.getMessage(), e);
        }
    }
}
