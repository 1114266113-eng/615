package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * 删除资料集接口：级联删除目标库物理表、采集任务配置、元数据关联、发布视图记录。
 */
@Slf4j
@Service("DeleteRescatalogComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteRescatalogComponent extends ABaseComponent {
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort databaseConnection;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteRescatalogComponent", memo = "删除资料集接口",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        String rescatalogRecordId = (String) param.get("rescatalog_record_id");
        if (rescatalogRecordId == null || rescatalogRecordId.isEmpty()) {
            throw new RuntimeException("rescatalog_record_id不能为空");
        }

        // 1. 查询资料集记录，拿到目标库连接ID和物理表名
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "RescatalogRecord.queryById");
        queryParam.put("rescatalog_record_id", rescatalogRecordId);
        List<Map<String, Object>> recordList = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        if (recordList == null || recordList.isEmpty()) {
            throw new RuntimeException("未找到rescatalog_record_id为" + rescatalogRecordId + "的资料集记录");
        }
        Map<String, Object> record = recordList.get(0);
        String targetConnectId = (String) record.get("target_connect_id");
        String tableCode = (String) record.get("table_code");

        // 2. 目标库存在物理表则删除
        dropTargetTableIfExists(targetConnectId, tableCode);

        // 3. 删除采集任务配置及字段映射（按资料集ID级联）
        Map<Object, Object> mapDbConfig = new HashMap<>();
        mapDbConfig.put("dataId", "Rescatalog.deleteDbConfigByRescatalogId");
        mapDbConfig.put("data", param);
        saveData.run(mapDbConfig);

        // 4. 删除资料集分类表数据
        Map<Object, Object> map1 = new HashMap<>();
        map1.put("dataId", "Rescatalog.deleteRescatalogAndType");
        map1.put("data", param);
        saveData.run(map1);

        // 5. 删除资料集元数据表数据（bdst_catalog_metadata_rel_record）
        Map<Object, Object> map2 = new HashMap<>();
        map2.put("dataId", "Rescatalog.deleteRescatalogAndMetaData");
        map2.put("data", param);
        saveData.run(map2);

        // 6. 删除资料集-元数据关联表（bdst_catalog_metadata_rel）
        Map<Object, Object> mapMetaRel = new HashMap<>();
        mapMetaRel.put("dataId", "Rescatalog.deleteMetadataRel");
        mapMetaRel.put("data", param);
        saveData.run(mapMetaRel);

        // 7. 删除发布视图表数据
        Map<Object, Object> mapPub = new HashMap<>();
        mapPub.put("dataId", "Rescatalog.deletePubRescatalog");
        mapPub.put("data", param);
        saveData.run(mapPub);

        // 8. 删除资料集记录
        Map<Object, Object> map3 = new HashMap<>();
        map3.put("dataId", "Rescatalog.deleteRescatalog");
        map3.put("data", param);
        return saveData.run(map3);
    }

    /**
     * 目标库存在对应物理表时执行 DROP TABLE。
     * 表不存在或目标库连接未配置时静默跳过。
     */
    private void dropTargetTableIfExists(String targetConnectId, String tableCode) {
        if (targetConnectId == null || targetConnectId.isEmpty()
                || tableCode == null || tableCode.isEmpty()) {
            return;
        }
        try {
            Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(targetConnectId);
            Connection connection = (Connection) connResult.get("connection");
            DatabaseType dbType = (DatabaseType) connResult.get("dbType");
            // 通过元数据判断表是否存在，避免直接 DROP 抛错
            Map<String, Object> tableDetail = DatabaseUtil.getTableDetail(connection, dbType,
                    (String) connResult.get("db_username"), tableCode);
            if (tableDetail != null && !tableDetail.isEmpty()) {
                DatabaseUtil.dropTable(connection, tableCode, dbType);
                log.info("删除资料集时级联删除目标库物理表[{}]，连接ID[{}]", tableCode, targetConnectId);
            }
        } catch (Exception e) {
            // 目标库连接失败或删表失败不阻断主库删除，只记录日志
            log.error("级联删除目标库物理表[{}]失败，连接ID[{}]", tableCode, targetConnectId, e);
        }
    }
}
