<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogTaskIds" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程下节点的 task_id（提交快照/发布用）
            SELECT
                c.catalog_id,
                c.node_name,
                t.task_id
            FROM bdst_dev_catalog c
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.parent_id = :flow_id
              AND c.node_state = '10'
            
        ]]>
    </database>
</sqlMap>