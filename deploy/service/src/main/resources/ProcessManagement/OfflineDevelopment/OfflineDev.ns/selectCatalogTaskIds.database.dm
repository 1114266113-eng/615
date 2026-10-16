<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogTaskIds" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程归属节点的 task_id（提交快照/发布用）
            ## 流程归属 = bdst_dev_flow_node（可能是挂在流程目录下的节点，也可能是从别的目录被本流程引用的节点）
            SELECT
                c.catalog_id,
                c.node_name,
                t.task_id
            FROM bdst_dev_flow_node fn
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE fn.flow_id = :flow_id
              AND c.node_state = '10'
            
        ]]>
    </database>
</sqlMap>