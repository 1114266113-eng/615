<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)，更新清洗任务（覆盖式更新 rule_json）
            UPDATE bdst_clean_task
            SET
              task_code = :task_code,
              task_name = :task_name,
              source_rescatalog_id = :source_rescatalog_id,
              target_rescatalog_id = :target_rescatalog_id,
              rule_json = :rule_json,
              enabled = :enabled,
              batch_size = :batch_size,
              write_mode = :write_mode,
              upsert_keys = :upsert_keys,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = NOW()
            WHERE
              clean_task_id = :clean_task_id
            
        ]]>
    </database>
</sqlMap>