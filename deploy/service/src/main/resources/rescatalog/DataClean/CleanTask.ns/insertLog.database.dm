<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="insertLog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，写入清洗任务执行日志
            INSERT INTO
              bdst_clean_task_log (
                log_id,
                clean_task_id,
                start_time,
                end_time,
                duration_ms,
                total_count,
                passed_count,
                filtered_count,
                failed_count,
                status,
                error_msg,
                created_user_id,
                creation_date
              )
            VALUES
              (
                :log_id,
                :clean_task_id,
                :start_time,
                :end_time,
                :duration_ms,
                :total_count,
                :passed_count,
                :filtered_count,
                :failed_count,
                :status,
                :error_msg,
                '$S.account',
                NOW()
              )
            
        ]]>
    </database>
</sqlMap>