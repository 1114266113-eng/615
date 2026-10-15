package com.sunsheen.hearken.hkbdst.publish.component;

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
import com.sunsheen.hearken.hkbdst.common.db.ddl.DDLResult;
import com.sunsheen.hearken.hkbdst.common.db.ddl.JdialectsDDLGenerator;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集发布构件
 * 根据rescatalog_record_id从bdst_rescatalog_record表获取资料集数据
 */
@Service("RescatalogPublishComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class RescatalogPublishComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("UpdatePublishStateComponent")
    IDataPort updatePublishState;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote
    @Component(name = "RescatalogPublishComponent", memo = "资料集发布，根据rescatalog_record_id获取资料集数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_record_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String rescatalogRecordId = (String) param.get("rescatalog_record_id");
        
        if (rescatalogRecordId == null || rescatalogRecordId.isEmpty()) {
            throw new RuntimeException("rescatalog_record_id不能为空");
        }
        // 获取资料集数据
        List<Map<String, Object>> rescatalogRecordList = getRescatalogRecord(rescatalogRecordId);
        // 返回第一条记录（应该是唯一的）
        Map<String, Object> rescatalogRecord = rescatalogRecordList.get(0);
        
        
        String targetConnectId = (String) rescatalogRecord.get("target_connect_id");
        String tableCode = (String) rescatalogRecord.get("table_code");
        String tableName = (String) rescatalogRecord.get("table_name");
        
        String createtable = rescatalogRecord.get("createtable")==null?"0":rescatalogRecord.get("createtable").toString();
        if(createtable.equals("0")){
            // 不创建表
            updatePublishState.run(rescatalogRecordId);
            return "发布成功";
        }
        boolean tableCreated = false;
        // 获取目标数据库连接
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(targetConnectId);
        Connection connection = (Connection) connResult.get("connection");
        DatabaseType dbType = (DatabaseType) connResult.get("dbType");
        try {
            // 表已存在（快速采集创建即建表，或撤回后重新发布）时跳过建表，仅更新发布状态
            String dbUsername = (String) connResult.get("db_username");
            if (DatabaseUtil.getTableDetail(connection, dbType, dbUsername, tableCode) != null) {
                updatePublishState.run(rescatalogRecordId);
                return "发布成功";
            }
            //获取资料集元数据
            List<Map<String, Object>> metadataRelList = getMetadataRel(rescatalogRecordId);
            //增加数据的来源字段，字段名：bdst_in_config_id，字段类型：VARCHAR(64)，字段注释：数据采集表id
            //DDL 生成器以 name_item 为列名，必须同时设置，否则报 columnName can not be empty
            metadataRelList.add(Map.of("name_item", "bdst_in_config_id", "metadata_code", "bdst_in_config_id",
                    "data_type", "varchar", "data_length", "64", "metadata_name", "采集配置表id"));
            // 使用jdialects生成建表SQL
            DDLResult sqlResult = JdialectsDDLGenerator.generate(tableCode, tableName, metadataRelList, dbType,connection);
            // 执行建表和注释SQL
            DatabaseUtil.executeBatch(connection, sqlResult.getAllSqls());
            tableCreated = true;

            // 更新发布状态为已发布（使用Spring事务，独立事务）
           updatePublishState.run(rescatalogRecordId);

            return "发布成功";
        } catch (Exception e) {
            // 补偿机制：如果表已创建但后续操作失败，删除已创建的表
            if (tableCreated) {
                try {
                    DatabaseUtil.dropTable(connection, tableCode, dbType);
                } catch (Exception dropEx) {
                    dropEx.printStackTrace();
                }
            }

            e.printStackTrace();
            throw new RuntimeException("发布失败: " + e.getMessage(), e);
        } finally {
            // 恢复自动提交
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private List<Map<String, Object>> getMetadataRel(String rescatalogRecordId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.selectMetea");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);

        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id为" + rescatalogRecordId + "的资料集元数据");
        }
        return resultList;
    }

    private List<Map<String, Object>> getRescatalogRecord(String rescatalogRecordId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.queryById");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);

        // 查询资料集数据
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id为" + rescatalogRecordId + "的资料集数据");
        }
        return resultList;
    }

}
