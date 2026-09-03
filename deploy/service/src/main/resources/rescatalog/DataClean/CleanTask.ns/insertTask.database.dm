<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="insertTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)，新增清洗任务
            INSERT INTO
              bdst_clean_task (
                clean_task_id,
                task_code,
                task_name,
                source_rescatalog_id,
                target_rescatalog_id,
                rule_json,
                enabled,
                batch_size,
                write_mode,
                upsert_keys,
                created_user_id,
                created_user_name,
                creation_date,
                last_updated_user_id,
                last_updated_user_name,
                last_updated_date
              )
            VALUES
              (
                :clean_task_id,
                :task_code,
                :task_name,
                :source_rescatalog_id,
                :target_rescatalog_id,
                :rule_json,
                :enabled,
                :batch_size,
                :write_mode,
                :upsert_keys,
                '$S.account',
                '$S.name',
                NOW(),
                '$S.account',
                '$S.name',
                NOW()
              )
            
        ]]>
    </database>
</sqlMap>