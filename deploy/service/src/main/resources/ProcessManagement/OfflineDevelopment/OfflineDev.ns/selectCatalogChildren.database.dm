<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogChildren" description="" >
        <![CDATA[
            ## 数据映射文件(database)：直接子节点（删除级联、上级节点校验）
            SELECT
                c.catalog_id,
                c.project_id,
                c.parent_id,
                c.node_type,
                c.node_name,
                c.node_state,
                c.pos_x,
                c.flow_id,
                COALESCE(fn_stat.flow_count, 0)   AS flow_count,
                COALESCE(fn_stat.canvas_count, 0) AS canvas_count,
                t.task_id,
                t.release_state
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
            WHERE c.node_state = '10'
            #if ($P.parent_id && $P.parent_id != '')
                AND c.parent_id = :parent_id
            #end
            #if ($P.project_id && $P.project_id != '')
                AND c.project_id = :project_id
            #end
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>