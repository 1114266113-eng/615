<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectInstance" description="" >
        <![CDATA[
            ## 数据映射文件(database)，单个执行实例详情（进度轮询用）
            ## stale_flag = 1 表示「状态仍是运行中，但心跳已超过 5 分钟」，即僵尸实例，
            ## 前端应按「异常」展示，而不是继续显示运行中。
            SELECT
              i.instance_id,
              i.clean_task_id,
              i.task_code,
              i.task_name,
              i.source_rescatalog_id,
              i.target_rescatalog_id,
              i.source_table,
              i.target_table,
              i.status,
              i.trigger_type,
              i.stop_flag,
              i.estimate_total,
              i.processed_count,
              i.passed_count,
              i.filtered_count,
              i.failed_count,
              i.progress,
              i.start_time,
              i.end_time,
              i.duration_ms,
              i.heartbeat_time,
              i.error_msg,
              i.created_user_id,
              i.created_user_name,
              i.creation_date,
              CASE
                WHEN i.status IN ('0', '1')
                 AND COALESCE(i.heartbeat_time, i.creation_date) < DATE_SUB(NOW(), INTERVAL 5 MINUTE)
                THEN '1'
                ELSE '0'
              END AS stale_flag
            FROM
              bdst_clean_task_instance i
            WHERE
              i.instance_id = :instance_id
            
        ]]>
    </database>
</sqlMap>