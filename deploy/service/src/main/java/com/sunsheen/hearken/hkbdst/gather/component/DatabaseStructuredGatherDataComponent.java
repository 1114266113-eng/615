package com.sunsheen.hearken.hkbdst.gather.component;



import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.dev.dao.jform.util.JdbcTemplate;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferInfo;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferProgress;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集采集构件
 */
@Service("DatabaseStructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
@Slf4j
public class DatabaseStructuredGatherDataComponent extends ABaseComponent {
    
    @Autowired  
    DynamicDataSourceConfig dataSources;

    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addConfigById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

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
        
        
        return singleSelectInsertData(tableConfig, fieldList);
    }

    private String singleSelectInsertData(Map tableConfig, List<Map<String, Object>> fieldList) {
        // TODO Auto-generated method stub
        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        String sourceTableName = (String) tableConfig.get("source_table_name");
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetTableName = (String) tableConfig.get("target_table_name");
        String database_type = (String) addConfigById.run(sourceConnectId);
        String target_database_type = (String) addConfigById.run(targetConnectId);
        String dmName = database_type.substring(0, 1).toUpperCase() + database_type.substring(1) + "_DataBase";
        //数据总条数
        long source_totalCount = getTotalCount(sourceTableName,sourceConnectId,dmName);
        if(source_totalCount == 0){
            return "无数据采集";
        }
        
        Map fields = getFields(fieldList);
        fields.put("sourceTableName", sourceTableName);
        fields.put("sourceConnectId", sourceConnectId);
        fields.put("source_database_type", database_type);
        fields.put("targetConnectId", targetConnectId);
        fields.put("targetTableName", targetTableName);
        fields.put("target_database_type", target_database_type);
        fields.put("in_db_config_id", tableConfig.get("in_db_config_id"));
        //记录表id
        fields.put("data_count", source_totalCount);
        fields.put("bdst_in_config_record_id", UUID.randomUUID().toString().replace("-", ""));
        fields.put("username", ServiceContexts.getSystemAdapter().getCurrentUser().getName());
        fields.put("user_id", ServiceContexts.getSystemAdapter().getCurrentUser().getAccount());
        List<DataTransferInfo> dataTransferInfoList = addDataTransferInfo(tableConfig, fieldList,source_totalCount);
        //异步采集与插入数据
        taskExecutor.execute(() -> {
            try {
                streamData(fields,dataTransferInfoList.get(0));
            } catch (Exception e) {
                dataTransferInfoList.get(0).setStatus(-1);
                dataTransferInfoList.get(0).setStatusName("采集失败");
                log.error("数据采集异常",e);
            }
            
        });
        
        return "数据采集启动成功";
    }

    private List<DataTransferInfo> addDataTransferInfo(Map tableConfig, List<Map<String, Object>> fieldList,long source_totalCount) {
        // TODO Auto-generated method stub
        DataTransferInfo dataTransferInfo = new DataTransferInfo();
        dataTransferInfo.setIn_db_config_id((String) tableConfig.get("in_db_config_id"));
        dataTransferInfo.setIn_db_config_name((String) tableConfig.get("in_db_config_name"));
        dataTransferInfo.setSize(source_totalCount);
        dataTransferInfo.setStatusName("正在传输");
        dataTransferInfo.setStatus(0);
        dataTransferInfo.setName("数据库数据");
        List<DataTransferInfo> dataInfoList = new ArrayList<>();
        dataInfoList.add(dataTransferInfo);
        DataTransferProgress.addDataInfoListForCurrentUser(dataInfoList);
        return dataInfoList;
    }

    private Map getFields(List<Map<String, Object>> fieldList){
        String sourceFields = "";
        String targetFields = "";
        //插入语句中的参数字段
        String targetParamFields = "";
        for (Map<String, Object> field : fieldList) {
            String sourceField = (String) field.get("source_field");
            String targetField = (String) field.get("target_field");
            if (sourceField != null && !sourceField.trim().isEmpty() && targetField != null && !targetField.trim().isEmpty()) {
                sourceFields += sourceField + ",";
                targetFields += targetField + ",";
                targetParamFields += ":"+sourceField + ",";
            }
        }
        if (sourceFields.isEmpty()) {
            throw new RuntimeException("字段映射配置不能为空");
        }
        sourceFields = sourceFields.substring(0, sourceFields.length() - 1);
        targetFields = targetFields.substring(0, targetFields.length() - 1);
        targetParamFields = targetParamFields.substring(0, targetParamFields.length() - 1);
        
        Map fields = new HashMap<>();
        fields.put("sourceFields", sourceFields);
        fields.put("targetFields", targetFields);
        fields.put("targetParamFields", targetParamFields);
        return fields;
    }

    private long getTotalCount(String table_name,String system_persistenceUnit,String dmName){
        long totalCount = 0;
        Map param = new HashMap<>();
        param.put("table_name", table_name);
        param.put("system_persistenceUnit", system_persistenceUnit);
        param.put("dataId", "Bdst_base.select_count");
        List<Map<String, Object>> countList = (List<Map<String, Object>>) queryDataForList.run(param);
        if (countList != null && !countList.isEmpty()) {
            totalCount = (long) countList.get(0).get("count");
        }
        return totalCount;
    }

    public void streamData(Map param,DataTransferInfo dataTransferInfo){
        String sql = "select * from " + param.get("sourceTableName");
        String sourceConnectId = (String) param.get("sourceConnectId");
        String source_database_type = (String) param.get("source_database_type");
        String insertSql = getInsertSql(param);
        // 插入记录表
        saveData.run("Bdst_base.insert_record_data", param);

        DataSource ds = dataSources.getDataSources().get(sourceConnectId);
        List<Map<String, Object>> buffer = new ArrayList<>(500);
        AtomicInteger pendingChunks = new AtomicInteger(0);
        Object completionMonitor = new Object();
        BlockingQueue<List<Map<String, Object>>> chunkQueue = new ArrayBlockingQueue<>(4);
        AtomicBoolean producerFinished = new AtomicBoolean(false);

        Thread consumerThread = new Thread(() -> {
            while (!producerFinished.get() || !chunkQueue.isEmpty()) {
                try {
                    List<Map<String, Object>> chunk = chunkQueue.poll(200, TimeUnit.MILLISECONDS);
                    if (chunk != null && !chunk.isEmpty()) {
                        submitInsert(chunk, insertSql, param, dataTransferInfo, pendingChunks, completionMonitor);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "data-chunk-consumer");
        consumerThread.start();

        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {
            if (source_database_type.equals("mysql")) {
                ps.setFetchSize(Integer.MIN_VALUE);
            } else {
                ps.setFetchSize(100);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = buildRow(rs);
                    buffer.add(row);
                    if (buffer.size() >= 500) {
                        List<Map<String, Object>> chunk = new ArrayList<>(buffer);
                        buffer.clear();
                        chunkQueue.put(chunk);
                    }
                }
            }
        } catch (Exception e) {
            producerFinished.set(true);
            throw new RuntimeException("流式读取数据失败", e);
        }

        producerFinished.set(true);
        if (!buffer.isEmpty()) {
            try {
                chunkQueue.put(new ArrayList<>(buffer));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("写入数据池失败", e);
            }
            buffer.clear();
        }

        try {
            consumerThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("等待数据消费线程完成失败", e);
        }

        if (pendingChunks.get() > 0) {
            synchronized (completionMonitor) {
                while (pendingChunks.get() > 0) {
                    try {
                        completionMonitor.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("等待数据写入完成失败", e);
                    }
                }
            }
        }
    }

    private Map<String, Object> buildRow(ResultSet rs) throws java.sql.SQLException {
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();
        Map<String, Object> row = new HashMap<>(columnCount);
        for (int i = 1; i <= columnCount; i++) {
            String columnName = metaData.getColumnLabel(i);
            if (columnName == null || columnName.isEmpty()) {
                columnName = metaData.getColumnName(i);
            }
            row.put(columnName, rs.getObject(i));
        }
        return row;
    }

    private void submitInsert(List<Map<String, Object>> chunk, String insertSql, Map param,
                              DataTransferInfo dataTransferInfo, AtomicInteger pendingChunks,
                              Object completionMonitor) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }
        pendingChunks.incrementAndGet();
        taskExecutor.execute(() -> {
            try {
                insertdata(chunk, insertSql, param, dataTransferInfo);
                chunk.clear();
            } catch (Exception ex) {
                dataTransferInfo.setFailSize(chunk.size());
                //记录错误的数据
                recordError(chunk,param);
                
                log.error("insertdata failed for chunk size={}", chunk.size(), ex);
                chunk.clear();
            } finally {
                int remaining = pendingChunks.decrementAndGet();
                if (remaining == 0) {
                    synchronized (completionMonitor) {
                        completionMonitor.notifyAll();
                    }
                }
            }
        });
    }

    private void recordError(List<Map<String, Object>> chunk, Map param) {
        // TODO Auto-generated method stub
        try {
            String in_db_config_id = (String) param.get("in_db_config_id");
            String dateString = in_db_config_id + "_" + new SimpleDateFormat("yyyyMMdd").format(new Date());
            String filepath = "/app/data/hkbdst2026/gather/error_"+dateString+".txt";
            if(!Files.exists(Paths.get(filepath))){
                Files.createFile(Paths.get(filepath));
            }
            Path path = Paths.get(filepath);
            Files.write(path, chunk.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    public void insertdata(List<Map<String, Object>> dataList,String insertSql, Map param,DataTransferInfo dataTransferInfo) {
        if (dataList == null || dataList.isEmpty()) {
            return;
        }

        Map pa = new HashMap<>();
        String targetConnectId = (String) param.get("targetConnectId");
        pa.put("system_persistenceUnit", targetConnectId);
        String targetTableName = (String) param.get("targetTableName");
        pa.put("$SQL", insertSql);
        for(Map<String, Object> data : dataList){
            data.put(targetTableName+"_id", UUID.randomUUID().toString().replace("-", ""));
            data.put("in_db_config_id", param.get("in_db_config_id"));
        }
        pa.put("data", dataList);
        pa.put("dataId", "Bdst_base.insert_data");
        saveData.run(pa);
        log.info(Thread.currentThread().getName()+"已插入数据："+dataList.size()+"条");
        //更新进度
        dataTransferInfo.setSuccessSize(dataList.size());
        Map updateData = new HashMap<>();
        //更新采集记录
        updateData.put("success_data_count", dataTransferInfo.getSuccessSize());
        updateData.put("sum_count", dataTransferInfo.getSize());
        updateData.put("fail_count", dataTransferInfo.getFailSize());
        updateData.put("in_db_config_id", param.get("in_db_config_id"));
        saveData.run("Bdst_base.update_data_count",updateData);
        //记录本次数据采集情况
        updateData.put("bdst_in_config_record_id", param.get("bdst_in_config_record_id"));
        saveData.run("Bdst_base.update_record_data",updateData);
    }


    private String getInsertSql(Map fields) {
        // TODO Auto-generated method stub
        String targetTableName = (String) fields.get("targetTableName");
        String target_database_type = (String) fields.get("target_database_type");
        String targetFields = (String) fields.get("targetFields");
        if(target_database_type.equals("mysql")){
            targetFields = "`" + targetFields.replaceAll( ",","`, `") + "`";
        }else{//其他的先用双引号，使用oracle与postgresql
            targetFields = "\"" + targetFields.replaceAll( ",","\", \"") + "\"";
        }
        String id = targetTableName + "_id";
        String sql = "INSERT INTO " + targetTableName + " (" + id + "," + targetFields + ",bdst_in_config_id) VALUES (:" + id + "," + fields.get("targetParamFields") + ",:in_db_config_id)";
        
        return sql;
    }
}
