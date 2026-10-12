<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectSchedulableTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database)：可调度节点（发布 + 配 cron），调度入口 = 节点 cron 触发所属流程
            SELECT
                t.task_id,
                t.catalog_id,
                t.project_id,
                t.node_type,
                t.cycle,
                t.cron,
                t.release_state,
                c.node_name,
                c.parent_id AS flow_id
            FROM bdst_dev_task t
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = t.catalog_id
            WHERE t.release_state = '20'
              AND c.node_state = '10'
              AND t.cron IS NOT NULL
              AND t.cron <> ''
            ORDER BY t.task_id ASC
            
        ]]>
    </database>
</sqlMap>