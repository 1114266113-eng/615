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
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.dev.dao.jform.util.JdbcTemplate;
import com.sunsheen.hearken.hkbdst.common.db.util.LogErrorRecord;
import com.sunsheen.hearken.hkbdst.gather.GatherRunningRegistry;
import com.sunsheen.hearken.hkbdst.gather.incremental.IncrementalPlan;
import com.sunsheen.hearken.hkbdst.gather.incremental.IncrementalPlanner;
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
        String sourceConnectId = (String) tableConfig.get("source_connect_id");
        String sourceTableName = (String) tableConfig.get("source_table_name");
        String targetConnectId = (String) tableConfig.get("target_connect_id");
        String targetTableName = (String) tableConfig.get("target_table_name");
        String database_type = (String) addConfigById.run(sourceConnectId);
        String target_database_type = (String) addConfigById.run(targetConnectId);
        String inDbConfigId = tableConfig.get("in_db_config_id") == null ? "" : tableConfig.get("in_db_config_id").toString();

        // 增量计划：解析配置、校验字段、选方言（逻辑都在增量模块内）
        IncrementalPlan incrementalPlan = IncrementalPlanner.resolve(tableConfig, database_type,
                queryDataForList, sourceConnectId, sourceTableName);

        // 全量采集（每次采集清空表）：读取源表前先清空目标表，保证目标表只保留本次数据；清表失败直接阻断
        if (incrementalPlan.truncateBeforeLoad()) {
            truncateTargetTable(targetConnectId, targetTableName, target_database_type);
        }

        //数据总条数（增量启用时与源查询使用同一过滤条件）
        long source_totalCount = getTotalCount(sourceTableName, sourceConnectId, incrementalPlan);
        if(source_totalCount == 0){
            // 无数据：仅刷新增量时间，水位不变
            incrementalPlan.commitWatermark(saveData, inDbConfigId);
            return "无数据采集";
        }
        
        Map fields = getFields(fieldList);
        fields.put("rescatalog_id", tableConfig.get("rescatalog_id"));
        fields.put("sourceTableName", sourceTableName);
        fields.put("sourceConnectId", sourceConnectId);
        fields.put("source_database_type", database_type);
        fields.put("targetConnectId", targetConnectId);
        fields.put("targetTableName", targetTableName);
        fields.put("target_database_type", target_database_type);
        fields.put("in_db_config_id", tableConfig.get("in_db_config_id"));
        fields.put("incrementalPlan", incrementalPlan);
        //记录表id
        fields.put("data_count", source_totalCount);
        fields.put("bdst_in_config_record_id", UUID.randomUUID().toString().replace("-", ""));
        // 定时/免登调用无登录态，getCurrentUser() 可能为 null
        SysUser currentUser = ServiceContexts.getSystemAdapter().getCurrentUser();
        fields.put("username", currentUser == null ? null : currentUser.getName());
        fields.put("user_id", currentUser == null ? null : currentUser.getAccount());
        List<DataTransferInfo> dataTransferInfoList = addDataTransferInfo(tableConfig, fieldList,source_totalCount);
        // 运行中登记（供定时触发判断跳过）：异步提交前登记，提交失败立即释放
        GatherRunningRegistry.register(inDbConfigId);
        //异步采集与插入数据
        try {
            taskExecutor.execute(() -> {
                try {
                    streamData(fields,dataTransferInfoList.get(0));
                    // 采集成功：推进增量水位（有写入失败则不推进，由 Plan 判断）
                    incrementalPlan.commitWatermark(saveData, inDbConfigId);
                } catch (Exception e) {
                    dataTransferInfoList.get(0).setStatus(-1);
                    dataTransferInfoList.get(0).setStatusName("采集失败");
                    log.error("数据采集异常",e);
                } finally {
                    GatherRunningRegistry.release(inDbConfigId);
                }
                
            });
        } catch (RuntimeException | Error e) {
            GatherRunningRegistry.release(inDbConfigId);
            throw e;
        }
        
        return "数据采集启动成功";
    }

    /**
     * 清空目标表（采集方式 gather_mode=0：全量采集-每次采集清空表）。
     * MySQL/MariaDB 用反引号引用表名，其余库裸表名（与 INSERT 语句中目标表口径一致）；
     * TRUNCATE 为 DDL 会自动提交，失败直接抛出以阻断本次采集。
     */
    private void truncateTargetTable(String targetConnectId, String targetTableName,
                                    String targetDatabaseType) {
        DataSource targetDataSource = dataSources.getDataSources().get(targetConnectId);
        if (targetDataSource == null) {
            throw new RuntimeException("未找到目标库数据源连接：" + targetConnectId);
        }
        String lowerType = targetDatabaseType == null ? "" : targetDatabaseType.toLowerCase();
        String quotedTableName = lowerType.contains("mysql") || lowerType.contains("mariadb")
                ? "`" + targetTableName + "`" : targetTableName;
        String truncateSql = "TRUNCATE TABLE " + quotedTableName;
        try (Connection connection = targetDataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(truncateSql);
            log.info("全量采集（每次采集清空表）已清空目标表[{}]", targetTableName);
        } catch (SQLException e) {
            throw new RuntimeException("清空目标表[" + targetTableName + "]失败：" + e.getMessage(), e);
        }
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

    /**
     * 数据总量。增量启用时与源查询使用同一过滤条件，保证进度分母与实际采集数一致；
     * 具体 SQL 与返回值归一化（各库 COUNT(*) 的 JDBC 返回类型不同）收口在增量模块 IncrementalPlan#count。
     */
    private long getTotalCount(String tableName, String systemPersistenceUnit, IncrementalPlan plan) {
        return plan.count(queryDataForList, tableName, systemPersistenceUnit);
    }

    public void streamData(Map param,DataTransferInfo dataTransferInfo){
        IncrementalPlan plan = (IncrementalPlan) param.get("incrementalPlan");
        String sourceConnectId = (String) param.get("sourceConnectId");
        String source_database_type = (String) param.get("source_database_type");
        // 源查询 SQL：增量时由计划追加过滤与升序
        String sql = plan.selectSql((String) param.get("sourceTableName"));
        String insertSql = getInsertSql(param);
        // 插入记录表
        saveData.run("Bdst_base.insert_record_data", param);

        DataSource ds = dataSources.getDataSources().get(sourceConnectId);
        List<Map<String, Object>> buffer = new ArrayList<>(500);
        // 本次实际读取行数，用于流程结束后的进度收口
        long readRows = 0L;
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
            // 流式游标配置 + 水位绑定：多库差异由增量方言处理
            plan.configureStreaming(conn, ps, source_database_type);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = buildRow(rs);
                    plan.trackRow(row);
                    buffer.add(row);
                    readRows++;
                    if (buffer.size() >= 500) {
                        List<Map<String, Object>> chunk = new ArrayList<>(buffer);
                        buffer.clear();
                        chunkQueue.put(chunk);
                    }
                }
            } finally {
                // 恢复被方言改动的连接状态（如 PG/金仓/达梦 的 autoCommit）
                plan.releaseStreaming(conn);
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

        // 收口：实际行数与 COUNT 不一致时进度行不会进终态（界面卡在「正在传输」）
        dataTransferInfo.finish(readRows);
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
            row.put(columnName, readColumnValue(rs, metaData, i));
        }
        return row;
    }

    /**
     * 按 JDBC 标准类型读取字段值，避免把驱动私有对象（如 oracle.sql.TIMESTAMP、DmdbTimestamp）
     * 原样交给目标库驱动，导致整批写入失败。
     */
    private Object readColumnValue(ResultSet rs, ResultSetMetaData metaData, int index) throws SQLException {
        int columnType = metaData.getColumnType(index);
        String typeName = metaData.getColumnTypeName(index);
        String upperTypeName = typeName == null ? "" : typeName.toUpperCase(Locale.ROOT);

        // 带时区的时间类型：保留带偏移的原始文本，转成 Timestamp 会丢失时区信息
        if (columnType == Types.TIMESTAMP_WITH_TIMEZONE
                || columnType == Types.TIME_WITH_TIMEZONE
                || upperTypeName.contains("WITH TIME ZONE")
                || upperTypeName.contains("WITH LOCAL TIME ZONE")
                || upperTypeName.contains("TIMESTAMPTZ")
                || upperTypeName.contains("TIMETZ")
                || upperTypeName.contains("DATETIMEOFFSET")) {
            return rs.getString(index);
        }

        // 区间类型不能用时间点表示
        if (upperTypeName.contains("INTERVAL")) {
            return rs.getString(index);
        }

        switch (columnType) {
            case Types.TIMESTAMP:
            case Types.DATE:
                // Oracle 的 DATE 含时分秒，用 getTimestamp 读取可避免丢失时间部分
                return readTimestamp(rs, index);
            case Types.TIME:
                return rs.getTime(index);
            default:
                return rs.getObject(index);
        }
    }

    private Object readTimestamp(ResultSet rs, int index) throws SQLException {
        try {
            return rs.getTimestamp(index);
        } catch (SQLException e) {
            // MySQL 零日期（0000-00-00 00:00:00）等非法时间值：置空，避免一条脏数据导致整批失败
            String value = rs.getString(index);
            if (value == null) {
                return null;
            }
            String trimmed = value.trim();
            if (trimmed.matches("0{4}-0{2}-0{2}([ T]0{2}:0{2}:0{2}(\\.[0-9]+)?)?")) {
                return null;
            }
            // 其它无法转成 Timestamp 的文本值交给目标库按文本转换
            return value;
        }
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
                // 目标表写入失败：本次不推进水位，避免数据被跳过
                IncrementalPlan plan = (IncrementalPlan) param.get("incrementalPlan");
                if (plan != null) {
                    plan.markInsertFailed();
                }
                dataTransferInfo.setFailSize(chunk.size());
                //记录错误的数据
                LogErrorRecord.recordError(chunk, param.get("in_db_config_id").toString());
                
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
        updateData.put("rescatalog_id", param.get("rescatalog_id"));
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
