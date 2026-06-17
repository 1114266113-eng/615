package com.sunsheen.hearken.hkbdst.catalog.component;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 通用数据库元数据组件
 * 支持MySQL、Oracle、PostgreSQL、SQL Server等关系型数据库
 * 动态加载数据库驱动包，获取数据库连接并读取表结构
 */
@Service("GetDatabaseConnectionByIdComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class GetDatabaseConnectionByIdComponent extends ABaseComponent {

    @Autowired
    private DatabaseConnectionManager connectionManager;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "GetDatabaseConnectionByIdComponent", memo = "通用数据库元数据读取，支持多种数据库", type = "data")
    @Params({
        @ParamItem(type = "String", name = "connect_id", comment = "数据库连接ID，如：conn1")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "表结构信息，包含tables、tableCount、databaseType")
    })
    public Object run(Map param) {
        Map map = new HashMap<>();
        map.put("connect_id",param.get("connect_id"));
        map.put("dataId","Connention.getConfigById");
        
        List<Map> configs = (List<Map>) queryDataForList.run(map);
        if(configs.size()==0){
            throw new RuntimeException("没有找到id为"+param.get("connect_id")+"的数据库连接");
        }
        Map config = configs.get(0);
        String url = config.get("url_config").toString() + config.get("db_server_ip")+":"+config.get("db_server_port").toString()+"/"+config.get("db_schema");
        String db_username = config.get("db_username").toString();
        String password = config.get("db_password").toString();
        String driverPath = config.get("driverPath").toString();
        String driverClassName = config.get("driverClassName") != null ? config.get("driverClassName").toString() : null;
        
        if (driverClassName == null || driverClassName.isEmpty()) {
            throw new RuntimeException("数据库驱动类名(driverClassName)不能为空");
        }
        try {
            Connection connection = connectionManager.getConnection(driverPath, driverClassName, url, db_username, password);
            Map pa = new HashMap<>();
            String database_type = config.get("database_type").toString();
            DatabaseType dbType = DatabaseType.fromType(database_type);
            pa.put("connection",connection);
            pa.put("db_username",db_username);
            pa.put("dbType",dbType);
            return pa;
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
            throw new RuntimeException("获取id为"+param.get("connect_id")+"的数据库连接失败");
        }
    }
}
