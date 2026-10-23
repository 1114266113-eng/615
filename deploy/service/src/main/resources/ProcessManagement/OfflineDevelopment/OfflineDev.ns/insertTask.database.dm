<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertTask" description="新增节点配置（task_id 与 catalog_id 同值，由构件生成后传入）" >
        <![CDATA[
            ## 数据映射文件(database)：新增节点配置（task_id 与 catalog_id 同值，由构件生成后传入）
            INSERT INTO bdst_dev_task (
                task_id,
                catalog_id,
                project_id,
                node_type,
                code_content,
                cycle,
                cron,
                retry_times,
                retry_interval,
                timeout_value,
                timeout_unit,
                resource_group,
                target_connect_id,
                output_mode,
                output_provider,
                output_statement,
                output_table,
                output_empty_policy,
                release_state,
                created_user_id,
                creation_date,
                last_updated_user_id,
                last_updated_date
            ) VALUES (
                :task_id,
                :catalog_id,
                :project_id,
                :node_type,
                #if ($P.code_content && $P.code_content != '') :code_content #else NULL #end,
                #if ($P.cycle && $P.cycle != '') :cycle #else NULL #end,
                #if ($P.cron && $P.cron != '') :cron #else NULL #end,
                #if ($P.retry_times) :retry_times #else 0 #end,
                #if ($P.retry_interval) :retry_interval #else 5 #end,
                #if ($P.timeout_value) :timeout_value #else NULL #end,
                #if ($P.timeout_unit && $P.timeout_unit != '') :timeout_unit #else 'minute' #end,
                #if ($P.resource_group && $P.resource_group != '') :resource_group #else NULL #end,
                #if ($P.target_connect_id && $P.target_connect_id != '') :target_connect_id #else NULL #end,
                #if ($P.output_mode && $P.output_mode != '') :output_mode #else 'auto' #end,
                #if ($P.output_provider && $P.output_provider != '') :output_provider #else 'engine' #end,
                #if ($P.output_statement) :output_statement #else 0 #end,
                #if ($P.output_table && $P.output_table != '') :output_table #else NULL #end,
                #if ($P.output_empty_policy && $P.output_empty_policy != '') :output_empty_policy #else 'empty' #end,
                '10',
                '$S.account',
                now(),
                '$S.account',
                now()
            )
        ]]>
    </database>
</sqlMap>
