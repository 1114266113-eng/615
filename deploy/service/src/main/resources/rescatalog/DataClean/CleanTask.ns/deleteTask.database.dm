<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="deleteTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)，删除清洗任务
            ## 注意：不级联删除 bdst_clean_task_log，执行日志历史需保留以便追溯。
            DELETE FROM bdst_clean_task
            WHERE
              clean_task_id = :clean_task_id
            
        ]]>
    </database>
</sqlMap>