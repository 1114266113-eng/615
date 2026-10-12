<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程下的节点（含画布坐标）
            SELECT
                c.catalog_id,
                c.catalog_id   AS node_id,
                c.project_id,
                c.parent_id,
                c.node_type,
                c.node_name,
                c.node_order,
                c.owner_id,
                c.memo,
                c.pos_x,
                c.pos_y,
                t.task_id,
                t.node_type    AS task_node_type,
                t.release_state,
                t.cron,
                CASE WHEN t.code_content IS NULL OR t.code_content = '' THEN '0' ELSE '1' END AS script_flag
            FROM bdst_dev_catalog c
            LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.parent_id = :flow_id
              AND c.node_state = '10'
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>