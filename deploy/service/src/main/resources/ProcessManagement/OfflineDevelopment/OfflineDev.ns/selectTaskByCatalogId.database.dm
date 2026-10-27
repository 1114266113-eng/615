<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectTaskByCatalogId" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点脚本 + 调度配置 + 输出契约
            SELECT
                t.task_id,
                t.catalog_id,
                t.project_id,
                t.node_type,
                t.code_content,
                t.cycle,
                t.cron,
                t.retry_times,
                t.retry_interval,
                t.timeout_value,
                t.timeout_unit,
                t.resource_group,
                t.target_connect_id,
                t.output_mode,
                t.output_provider,
                t.output_statement,
                t.output_table,
                t.output_empty_policy,
                t.output_schema,
                t.release_state,
                c.node_name,
                c.parent_id,
                c.flow_id,
                c.owner_id,
                c.memo
            FROM bdst_dev_task t
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = t.catalog_id
            WHERE t.catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>