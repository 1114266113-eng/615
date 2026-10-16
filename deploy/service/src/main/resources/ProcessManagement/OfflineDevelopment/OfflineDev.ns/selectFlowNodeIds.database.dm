<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNodeIds" description="" >
        <![CDATA[
            ## 数据映射文件(database)：执行器装图用的节点ID + 任务ID（轻量：只取依赖关系所需字段）
            ## 与 selectFlowNodes 同口径：flow_id 是本流程 且已放置到画布（pos_x 非空）
            SELECT
                c.catalog_id,
                c.node_name,
                fn.node_order,
                t.task_id,
                t.node_type
            FROM bdst_dev_flow_node fn
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE fn.flow_id = :flow_id
              AND fn.pos_x IS NOT NULL
              AND c.node_state = '10'
            ORDER BY fn.node_order ASC
            
        ]]>
    </database>
</sqlMap>