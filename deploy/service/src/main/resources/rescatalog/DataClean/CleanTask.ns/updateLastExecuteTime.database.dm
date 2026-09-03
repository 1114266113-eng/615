<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateLastExecuteTime" description="" >
        <![CDATA[
            ## 数据映射文件(database)，回写清洗任务上次执行时间
            UPDATE bdst_clean_task
            SET
              last_execute_time = :last_execute_time,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = NOW()
            WHERE
              clean_task_id = :clean_task_id
            
        ]]>
    </database>
</sqlMap>