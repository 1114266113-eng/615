<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowOwnedNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：作业流程归属的全部节点（画布成员 + 已从画布移除但仍在流程目录下的节点）
            ## 保存流程图时用它做「归属校验 / 同名复用 / 识别已从画布移除的节点」：
            SELECT
                c.catalog_id,
                c.parent_id,
                c.project_id,
                c.node_type,
                c.node_name,
                fn.node_order,
                fn.pos_x,
                fn.pos_y,
                fn.flow_id,
                t.task_id,
                t.release_state
            FROM bdst_dev_flow_node fn
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
            LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE fn.flow_id = :flow_id
              AND c.node_state = '10'
            ORDER BY fn.node_order ASC, c.node_name ASC
            
        ]]>
    </database>
</sqlMap>