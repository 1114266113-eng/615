package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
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

import javax.swing.plaf.IconUIResource;
import java.sql.*;
import java.util.*;

@Service("SelectTargetComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectTargetComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("GetNeo4jLabelDataComponent")
    IDataPort getQueryData;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectTargetComponent", memo = "源数据表获取", type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "connectId", comment = "连接id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "tables", comment = "返回表列表")})
    public Object run(Map param) {
        String connectId = MapUtils.getString(param, "connectId");
        if (StringUtils.isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }
        param.put("dataId", "StructuredGather.selectConfigById");
        List<Map> run = (List<Map>) queryData.run(param);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }
        Map<String, Object> connectInfo = run.get(0);
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        if (StringUtils.isEmpty(databaseType)){
            throw new RuntimeException("的数据库类型为空，connectId:");
        }
        Map map = new HashMap();
        map.put("username", connectInfo.get("db_username"));
        map.put("password", connectInfo.get("db_password"));
        List<Map<String, Object>> result = new ArrayList<>();
        if(databaseType.equals("neo4j")){
          return getNe04jData(connectId);
        }else if(databaseType.equals("elasticsearch")){
            return getElasticsearchIndices(connectId,map);
        }else {
            map.put("driver-class-name", connectInfo.get("database_driver"));
            map.put("dialect", getDialect(databaseType));
            map.put("url", connectInfo.get("url_config").toString() + connectInfo.get("db_server_ip") + ":" + connectInfo.get("db_server_port") + "/" + connectInfo.get("db_schema") + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC");
            ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).addDataSource(connectId, map);
            List<Map> rs = new ArrayList<>();
            if (databaseType.equals("mysql")) {
                Map mysql = new HashMap<>();
                mysql.put("dbSchema", connectInfo.get("db_schema"));
                mysql.put("dataId", "selectTargetAll.mysql");
                mysql.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(mysql);
            } else if (databaseType.equals("oracle")) {
                Map oracle = new HashMap<>();
                oracle.put("dbSchema", connectInfo.get("db_schema"));
                oracle.put("dataId", "selectTargetAll.oracle");
                oracle.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(oracle);
            } else if (databaseType.equals("postgresql")) {
                Map postgresql = new HashMap<>();
                postgresql.put("dbSchema", connectInfo.get("db_schema"));
                postgresql.put("dataId", "selectTargetAll.postgresql");
                postgresql.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(postgresql);
            } else if (databaseType.equals("sqlserver")) {
                Map sqlserver = new HashMap<>();
                sqlserver.put("dbSchema", connectInfo.get("db_schema"));
            }
            for (Map rs1 : rs) {
                Map<String, Object> row = new HashMap<>();
                row.put("table_name", rs1.get("table_name"));
                row.put("table_comment", rs1.get("table_comment"));
                result.add(row);
            }
            return result;
        }
    }

    /**
     * 查询Elasticsearch所有索引
     */
    private Object getElasticsearchIndices(String connectId, Map param) {
        // 添加Elasticsearch数据源
        ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connectId, param);
        // 查询所有索引
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "selectEsData.esCatIndices");
        queryParam.put("persistenceUnit", connectId);
        List<Map> rs = (List<Map>)queryData.run(queryParam);
        List<Map<String, Object>> result = new ArrayList<>();
        if (rs.size() > 0) {
            for (Map rs1 : rs) {
                Set<String> keys = rs1.keySet();
                for (String key : keys) {
                    if (!key.startsWith(".")) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("table_name", key);
                        row.put("table_comment", key);
                        result.add(row);
                    }
                }
            }
        }
        return result;
    }


    private Object getNe04jData(String connectId) {
        List<Map<String, Object>> result = new ArrayList<>();
        Map param = new HashMap();
        param.put("connectId", connectId);
        List<Map> run =(List<Map>)getQueryData.run(param);
        for (Map map:run){
            Map<String, Object> row = new HashMap<>();
            row.put("table_name", map.get("label"));
            row.put("table_comment", map.get("label"));
            result.add(row);
        }
        return result;
    }

    public String getDialect(String databaseType) {
        if (databaseType == null) return "MySQLDialect";
        String type = databaseType.toLowerCase();
        switch (type) {
            case "mysql":
            case "mariadb":
                return "MySQLDialect";
            case "oracle":
                return "OracleDialect";
            case "postgresql":
            case "postgres":
                return "PostgreSQLDialect";
            case "sqlserver":
            case "mssql":
                return "SQLServerDialect";
            case "h2":
                return "H2Dialect";
            case "db2":
                return "DB2Dialect";
            default:
                return "MySQLDialect";
        }
    }
}
