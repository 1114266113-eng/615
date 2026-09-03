<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectLogList" description="" >
        <![CDATA[
            ## 数据映射文件(database)，清洗任务执行日志列表（供 /data/GridData.json 分页）
            SELECT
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
            FROM
              bdst_clean_task_log
            WHERE
              1 = 1
              #if ($P.clean_task_id && $P.clean_task_id != '')
              AND clean_task_id = :clean_task_id
              #end
              #if ($P.status && $P.status != '')
              AND status = :status
              #end
            ORDER BY creation_date DESC
            
        ]]>
    </database>
</sqlMap>