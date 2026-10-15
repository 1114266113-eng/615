<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogTaskIds" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程归属节点的 task_id（提交快照/发布用）
            ## 流程归属 = bdst_dev_catalog.flow_id（可能是挂在流程目录下的节点，也可能是从别的目录被本流程引用的节点）
            ## 与旧口径的差别：不再按 parent_id 认「流程下的节点」，否则被引用的节点（树上的家不在流程目录下）会漏掉
            SELECT
                c.catalog_id,
                c.node_name,
                t.task_id
            FROM bdst_dev_catalog c
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.flow_id = :flow_id
              AND c.node_state = '10'
            
        ]]>
    </database>
</sqlMap>