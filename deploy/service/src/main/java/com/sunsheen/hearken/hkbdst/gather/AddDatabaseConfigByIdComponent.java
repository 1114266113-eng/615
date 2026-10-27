package com.sunsheen.hearken.hkbdst.gather;

import java.sql.Connection;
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
 * 通用数据库元数据组件
 * 支持MySQL、Oracle、PostgreSQL、SQL Server等关系型数据库
 * 动态加载数据库驱动包，获取数据库连接并读取表结构
 */
@Service("AddDatabaseConfigByIdComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class AddDatabaseConfigByIdComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "AddDatabaseConfigByIdComponent", memo = "通用数据库配置添加，支持多种数据库", type = "data")
    @Params({
        @ParamItem(type = "String", name = "connect_id", comment = "数据库连接ID，如：conn1")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "表结构信息，包含tables、tableCount、databaseType")
    })
    public Object run(Map param) {
        String connect_id = param.get("connect_id").toString();
        Map map = new HashMap<>();
        map.put("connect_id",connect_id); 
        map.put("dataId","Connention.getConfigById");
        
        List<Map> configs = (List<Map>) queryDataForList.run(map);
        if(configs.size()==0){
            throw new RuntimeException("没有找到id为"+connect_id+"的数据库连接");
        }
        Map config = configs.get(0);
        String url = config.get("url_config").toString() + config.get("db_server_ip")+":"+config.get("db_server_port").toString()+"/"+config.get("db_schema");
        // 对 MySQL 追加 UTF-8 字符集参数，确保中文数据能正确匹配（与 SelectTableColumnsComponent 一致）
        String dbType = config.get("database_type") == null ? "" : config.get("database_type").toString();
        if ("mysql".equalsIgnoreCase(dbType)) {
            url = url + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
        }
        String db_username = config.get("db_username").toString();
        String password = config.get("db_password").toString();
        String driverPath = config.get("driverPath").toString();
        String driverClassName = config.get("driverClassName") != null ? config.get("driverClassName").toString() : null;
        if (driverClassName == null || driverClassName.isEmpty()) {
            throw new RuntimeException("数据库驱动类名(driverClassName)不能为空");
        }
        Map conf = new HashMap<>();
        conf.put("url",url);
        conf.put("username",db_username);
        conf.put("password",password);
        conf.put("jarPath",driverPath);
        conf.put("driver-class-name",driverClassName);
        boolean exists = ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).containDataSource(connect_id);
        if (!exists) {
            synchronized (AddDatabaseConfigByIdComponent.class) {
                if (!ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).containDataSource(connect_id)) {
                    boolean aa = ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).addDataSource(connect_id, conf);
                    if (!aa && !ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).containDataSource(connect_id)) {
                        throw new RuntimeException("添加数据库连接" + connect_id + "失败");
                    }
                }
            }
        }
        return config.get("database_type").toString();
    }
}
