package com.sunsheen.hearken.hkbdst.gather.component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集采集构件
 */
@Service("DatabaseStructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class DatabaseStructuredGatherDataComponent extends ABaseComponent {
    
    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "DatabaseStructuredGatherDataComponent", memo = "获取资料集数据", type = "data")
    @Params({
        @ParamItem(type = "java.util.Map", name = "tableConfig", comment = "资料集采集配置"),
        @ParamItem(type = "java.util.List", name = "fieldList", comment = "字段映射配置")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        Map tableConfig = (Map) param.get("tableConfig");
        List<Map<String, Object>> fieldList = (List<Map<String, Object>>) param.get("fieldList");
        if (fieldList == null || fieldList.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空");
        }
        
        moveData(tableConfig, fieldList);
        
        return "数据采集成功";
    }

    private void moveData(Map tableConfig, List<Map<String, Object>> fieldList) {
        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        String sourceTableName = (String) tableConfig.get("source_table_name");
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetTableName = (String) tableConfig.get("target_table_name");

        if (sourceConnectId == null || sourceConnectId.trim().isEmpty() ||
            targetConnectId == null || targetConnectId.trim().isEmpty() ||
            sourceTableName == null || sourceTableName.trim().isEmpty() ||
            targetTableName == null || targetTableName.trim().isEmpty()) {
            throw new RuntimeException("资料集配置缺少源库/目标库连接或表名信息");
        }

        Map sourceConnInfo = (Map) connectionById.run(sourceConnectId);
        Map targetConnInfo = (Map) connectionById.run(targetConnectId);
        Connection sourceConn = (Connection) sourceConnInfo.get("connection");
        Connection targetConn = (Connection) targetConnInfo.get("connection");
        DatabaseType dbType = (DatabaseType) targetConnInfo.get("dbType");
        
        List<String> sourceFields = new ArrayList<>();
        List<String> targetFields = new ArrayList<>();
        for (Map<String, Object> field : fieldList) {
            String sourceField = (String) field.get("source_field");
            String targetField = (String) field.get("target_field");
            if (sourceField != null && !sourceField.trim().isEmpty() && targetField != null && !targetField.trim().isEmpty()) {
                sourceFields.add(sourceField);
                targetFields.add(targetField);
            }
        }
        if (sourceFields.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空");
        }

        String selectSql = DatabaseDialect.generateSelectSql(sourceTableName,sourceFields, dbType);
        
        List<String> insertFields = new ArrayList<>(targetFields);
        insertFields.add(targetTableName + "_id");
        String insertSql = DatabaseDialect.generateInsertSql(targetTableName, insertFields, dbType);
        
        try {
            targetConn.setAutoCommit(false);
            try (PreparedStatement selectStmt = sourceConn.prepareStatement(selectSql);
                 ResultSet rs = selectStmt.executeQuery();
                 PreparedStatement insertStmt = targetConn.prepareStatement(insertSql)) {
                int batchCount = 0;
                while (rs.next()) {
                    for (int i = 0; i < sourceFields.size(); i++) {
                        insertStmt.setObject(i + 1, rs.getObject(sourceFields.get(i)));
                    }
                    insertStmt.setString(sourceFields.size() + 1, UUID.randomUUID().toString().replaceAll("-", ""));
                    insertStmt.addBatch();
                    batchCount++;
                    if (batchCount % 500 == 0) {
                        insertStmt.executeBatch();
                    }
                }
                if (batchCount > 0) {
                    insertStmt.executeBatch();
                }
                targetConn.commit();
            } catch (SQLException ex) {
                targetConn.rollback();
                throw ex;
            } finally {
                targetConn.setAutoCommit(true);
            }
        } catch (Exception ex) {
            throw new RuntimeException("插入目标表失败: " + ex.getMessage(), ex);
        }
    }

    private List<String> repeatPlaceholder(int count) {
        List<String> placeholders = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            placeholders.add("?");
        }
        return placeholders;
    }
}
