<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectInstanceList" description="" >
        <![CDATA[
            ## 数据映射文件(database)，清洗执行实例列表（供 /data/GridData.json 分页）
            ##
            ## query_type：running 正在执行 | success 成功 | exception 异常（失败）| all 全部（默认）
            ##
            ## 分类口径（与 selectStatistic 严格一致，两处需同步修改）：
            ##   正在执行 = status IN ('0','1') 且心跳未超时（5 分钟）
            ##   成功     = status = '2'
            ##   异常     = status IN ('3','4')
            ##              或（status IN ('0','1') 但心跳超时 —— 进程被 kill 残留的僵尸实例）
            ##
            ## start_date / end_date 按 creation_date 过滤，用于「今日 / 本周」等时间维度查询。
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
              1 = 1
              #if ($P.query_type && $P.query_type == 'running')
              AND i.status IN ('0', '1')
              AND COALESCE(i.heartbeat_time, i.creation_date) >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)
              #end
              #if ($P.query_type && $P.query_type == 'success')
              AND i.status = '2'
              #end
              #if ($P.query_type && $P.query_type == 'exception')
              AND (
                    i.status IN ('3', '4')
                    OR (
                          i.status IN ('0', '1')
                          AND COALESCE(i.heartbeat_time, i.creation_date) < DATE_SUB(NOW(), INTERVAL 5 MINUTE)
                        )
                  )
              #end
              #if ($P.clean_task_id && $P.clean_task_id != '')
              AND i.clean_task_id = :clean_task_id
              #end
              #if ($P.task_name && $P.task_name != '')
              AND i.task_name LIKE CONCAT('%', :task_name, '%')
              #end
              #if ($P.start_date && $P.start_date != '')
              AND DATE(i.creation_date) >= :start_date
              #end
              #if ($P.end_date && $P.end_date != '')
              AND DATE(i.creation_date) <= :end_date
              #end
            ORDER BY i.creation_date DESC
        ]]>
    </database>
</sqlMap>