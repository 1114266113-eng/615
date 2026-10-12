<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNodeIds" description="" >
        <![CDATA[
            ## 数据映射文件(database)：执行器装图用的节点ID + 任务ID（轻量：只取依赖关系所需字段）
            SELECT
                c.catalog_id,
                c.node_name,
                c.node_order,
                t.task_id,
                t.node_type
            FROM bdst_dev_catalog c
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.parent_id = :flow_id
              AND c.node_state = '10'
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>