<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertPushRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/21
            INSERT INTO bdst_data_push_record (
              data_push_record_id,
              rescatalog_id,
              rescatalog_name,
              rescatalog_type,
              target_type,
              table_code,
              data_count,
              success_count,
              fail_count,
              push_status,
              push_time,
              duration_time,
              push_data,
              error_msg,
              created_user_id
            ) VALUES (
              :data_push_record_id,
              :rescatalog_id,
              :rescatalog_name,
              :rescatalog_type,
              :target_type,
              :table_code,
              :data_count,
              :success_count,
              :fail_count,
              :push_status,
              :push_time,
              :duration_time,
              :push_data,
              :error_msg,
              :created_user_id
            )
            
        ]]>
    </database>
</sqlMap>