<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程画布上的节点（含画布坐标与别名）
            ## 画布成员口径 = bdst_dev_flow_node 中 flow_id 是本流程 且 pos_x 非空（放到画布上才有坐标）
            SELECT
                c.catalog_id,
                c.catalog_id   AS node_id,
                c.project_id,
                c.parent_id,
                fn.flow_id,
                c.node_type,
                c.node_name,
                fn.node_order,
                fn.node_alias,
                c.owner_id,
                c.memo,
                fn.pos_x,
                fn.pos_y,
                t.task_id,
                t.node_type    AS task_node_type,
                t.release_state,
                t.cron,
                t.output_mode,
                t.output_provider,
                t.output_statement,
                t.output_table,
                t.output_empty_policy,
                t.code_content,
                CASE WHEN t.code_content IS NULL OR t.code_content = '' THEN '0' ELSE '1' END AS script_flag
            FROM bdst_dev_flow_node fn
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
            LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE fn.flow_id = :flow_id
              AND fn.pos_x IS NOT NULL
              AND c.node_state = '10'
            ORDER BY fn.node_order ASC
            
        ]]>
    </database>
</sqlMap>