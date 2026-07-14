package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

@Service("TestDbConfigComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class TestDbConfigComponent extends ABaseComponent {
    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryData;


    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "TestDbConfigComponent", memo = "数据库连接测试", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据源配置列表")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> testResults = new ArrayList<>();
        List<Map> data =(List<Map>) param.get("data");
         Map map = data.get(0);
         String storageType =(String) map.get("storageType");
        Map<String, Object> testResult = new HashMap<>();
         if (storageType.equals("neo4j")) {
              testResult = testNeo4jConnection(map.get("id").toString(),map);
         }else if (storageType.equals("elasticsearch")) {
              testResult = testElasticsearchConnection(map.get("id").toString(), map);
         }else {
              testResult = testConnection(map.get("id").toString());
         }
        testResults.add(testResult);
        result.put("code", 0);
        result.put("message", "测试完成");
        result.put("results", testResults);
        return result;
    }


    /**
     * 测试单个数据源连接
     */
    private Map<String, Object> testConnection(String id) {
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> conn = (Map<String, Object>) connectionById.run(id);
        Connection connection = (Connection) conn.get("connection");
        try {
            // 测试连接有效性
            boolean isValid = connection.isValid(5);
            result.put("success", true);
            result.put("message", "连接成功");

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "连接失败: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    connection.close();
                } catch (SQLException e) {
                    // 忽略关闭异常
                }
            }
        }

        return result;
    }
    /**
     * 测试Neo4j连接
     */
    private Map<String, Object> testNeo4jConnection(String connectId,Map  config) {
        config.put("url", MapUtils.getString(config,"urlPrefix")+MapUtils.getString(config,"host")+":"+MapUtils.getString(config,"port"));
        Map<String, Object> result = new HashMap<>();
        ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J)
                .addDataSource(connectId, config);
        try {
            Map param = new HashMap<>();
            param.put("dataId", "selectNeo4jData.insertAndSelect");
            param.put("sql", "RETURN 1 as result");
            param.put("persistenceUnit", connectId);
             List<Map> run = (List<Map>)queryData.run(param);
             if (run.size()>0){
                 result.put("success", true);
                 result.put("message", "连接成功");
             }else {
                 result.put("success", false);
                 result.put("message", "连接失败: ");
             }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "连接失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 测试Elasticsearch连接
     */
    private Map<String, Object> testElasticsearchConnection(String connectId,Map  config) {
        Map<String, Object> result = new HashMap<>();
        config.put("url", MapUtils.getString(config,"urlPrefix")+MapUtils.getString(config,"host")+":"+MapUtils.getString(config,"port"));
        ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH)
                .addDataSource(connectId, config);
    try {
        Map param = new HashMap<>();
        param.put("dataId", "selectEsData.esCatIndices");
        param.put("persistenceUnit", connectId);
        param.put("url", config.get("url")+"/_aliases");
        List<Map> run = (List<Map>)queryData.run(param);
                  if(run.size()>0){
                        result.put("success", true);
                        result.put("message", "连接成功");
                    } else {
                        result.put("success", false);
                        result.put("message", "连接失败");
                    }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "连接失败: " + e.getMessage());
        }
        return result;
    }

}