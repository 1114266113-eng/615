<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程画布上的节点（含画布坐标）
            ## 画布成员口径 = flow_id 是本流程 且 pos_x 非空（放到画布上才有坐标）：
            ## 节点在目录树里的位置由 parent_id 决定（可能仍挂在原目录下，被本流程「引用」），
            ## 因此不能再按 parent_id 认成员，只按 flow_id；归属本流程但已从画布移除（pos_x 为空）的节点不参与
            SELECT
                c.catalog_id,
                c.catalog_id   AS node_id,
                c.project_id,
                c.parent_id,
                c.flow_id,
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
            WHERE c.flow_id = :flow_id
              AND c.pos_x IS NOT NULL
              AND c.node_state = '10'
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>