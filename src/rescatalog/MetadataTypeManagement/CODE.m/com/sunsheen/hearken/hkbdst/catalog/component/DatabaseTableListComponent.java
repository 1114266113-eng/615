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
 * 数据库表列表构件
 * 返回数据库中所有表的名称和备注信息列表
 */
@Service("DatabaseTableListComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DatabaseTableListComponent extends ABaseComponent {

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "DatabaseTableListComponent", memo = "获取数据库表名称和备注列表", type = "data")
    @Params({
        @ParamItem(type = "String", name = "connection_id", comment = "数据库连接ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "包含tables、tableCount、databaseType")
    })
    public Object run(Map param) {

        Map map = (Map) databaseConnection.run(param);
        Connection connection = (Connection) map.get("connection");
        DatabaseType dbType = (DatabaseType) map.get("dbType");
        String db_username = (String) map.get("db_username");
        try {
            List<Map<String, Object>> tables = DatabaseUtil.getTableNames(connection, dbType, db_username);
            return tables;
        } catch (Exception e) {
            // TODO: handle exception
            e.printStackTrace();
            throw new RuntimeException("查询失败",e);
        }

    }
}
