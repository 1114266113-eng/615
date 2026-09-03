<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectTaskList" description="" >
        <![CDATA[
            ## 数据映射文件(database)，清洗任务列表（供 /data/GridData.json 分页）
            ## 注意：SELECT 列刻意排除 rule_json（longtext），列表场景不需要且浪费带宽。
            ## rule_json 仅在 selectTask（详情）中返回。
            ## last_execute_status：最近一次执行结果，取自每个任务最新一条 bdst_clean_task_log 的 status（0成功/1失败）；从未执行过则为 NULL。
            SELECT
              t.clean_task_id,
              t.task_code,
              t.task_name,
              t.source_rescatalog_id,
              s.rescatalog_name AS source_rescatalog_name,
              s.table_code AS source_table_code,
              t.target_rescatalog_id,
              d.rescatalog_name AS target_rescatalog_name,
              d.table_code AS target_table_code,
              t.enabled,
              t.batch_size,
              t.write_mode,
              t.upsert_keys,
              t.cron_expr,
              t.last_execute_time,
              last_log.status AS last_execute_status,
              last_log.error_msg AS last_execute_error_msg,
              t.created_user_id,
              t.created_user_name,
              t.creation_date,
              t.last_updated_user_id,
              t.last_updated_user_name,
              t.last_updated_date
            FROM
              bdst_clean_task t
              LEFT JOIN bdst_rescatalog s ON t.source_rescatalog_id = s.rescatalog_id
              LEFT JOIN bdst_rescatalog d ON t.target_rescatalog_id = d.rescatalog_id
              LEFT JOIN bdst_clean_task_log last_log
                ON last_log.log_id = (
                  SELECT MAX(ll.log_id) FROM bdst_clean_task_log ll WHERE ll.clean_task_id = t.clean_task_id
                )
            WHERE
              1 = 1
              #if ($P.task_name && $P.task_name != '')
              AND t.task_name LIKE CONCAT('%', :task_name, '%')
              #end
              #if ($P.task_code && $P.task_code != '')
              AND t.task_code LIKE CONCAT('%', :task_code, '%')
              #end
              #if ($P.source_rescatalog_id && $P.source_rescatalog_id != '')
              AND t.source_rescatalog_id = :source_rescatalog_id
              #end
              #if ($P.target_rescatalog_id && $P.target_rescatalog_id != '')
              AND t.target_rescatalog_id = :target_rescatalog_id
              #end
              #if ($P.enabled && $P.enabled != '')
              AND t.enabled = :enabled
              #end
            ORDER BY t.last_updated_date DESC
            
        ]]>
    </database>
</sqlMap>