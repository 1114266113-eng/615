<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)，清洗任务详情（含 rule_json）
            ## 双用途：
            ##   1) 详情查询 —— 传 clean_task_id，返回完整任务含 rule_json；
            ##   2) 编码查重 —— 只传 task_code，用于 CleanTaskSave 新增时校验任务编码唯一。
            SELECT
              t.clean_task_id,
              t.task_code,
              t.task_name,
              t.source_rescatalog_id,
              s.rescatalog_name AS source_rescatalog_name,
              s.table_code AS source_table_code,
              s.target_connect_id AS source_target_connect_id,
              t.target_rescatalog_id,
              d.rescatalog_name AS target_rescatalog_name,
              d.table_code AS target_table_code,
              d.target_connect_id AS target_target_connect_id,
              t.rule_json,
              t.enabled,
              t.batch_size,
              t.write_mode,
              t.upsert_keys,
              t.cron_expr,
              t.last_execute_time,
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
            WHERE
              1 = 1
              #if ($P.clean_task_id && $P.clean_task_id != '')
              AND t.clean_task_id = :clean_task_id
              #end
              #if ($P.task_code && $P.task_code != '')
              AND t.task_code = :task_code
              #end
            
        ]]>
    </database>
</sqlMap>