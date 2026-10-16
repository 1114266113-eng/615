<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogById" description="" >
        <![CDATA[
            ## 数据映射文件(database)：单个目录/流程/节点详情
            SELECT
                c.catalog_id,
                c.project_id,
                c.parent_id,
                c.node_type,
                c.node_name,
                c.node_order,
                c.owner_id,
                c.memo,
                c.pos_x,
                c.pos_y,
                c.flow_id,
                COALESCE(fn_stat.flow_count, 0)   AS flow_count,
                COALESCE(fn_stat.canvas_count, 0) AS canvas_count,
                c.node_state,
                t.task_id,
                t.task_id          AS task_code,
                t.node_type        AS task_node_type,
                t.release_state,
                COALESCE(c.cycle, t.cycle) AS cycle,
                COALESCE(c.cron, t.cron)   AS cron
            FROM bdst_dev_catalog c
            LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            LEFT JOIN (
                SELECT
                    catalog_id,
                    COUNT(flow_id) AS flow_count,
                    COUNT(CASE WHEN pos_x IS NOT NULL THEN 1 END) AS canvas_count
                FROM bdst_dev_flow_node
                GROUP BY catalog_id
            ) fn_stat ON fn_stat.catalog_id = c.catalog_id
            WHERE c.catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>