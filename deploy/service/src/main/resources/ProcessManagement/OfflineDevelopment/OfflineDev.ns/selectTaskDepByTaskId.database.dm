<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectTaskDepByTaskId" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点的上游依赖列表
            SELECT
                d.dep_id,
                d.task_id,
                d.up_task_id,
                c.node_name  AS up_node_name,
                c.node_type  AS up_node_type,
                c.catalog_id AS up_catalog_id
            FROM bdst_dev_task_dep d
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = d.up_task_id
            WHERE d.task_id = :task_id
            ORDER BY d.creation_date ASC
            
        ]]>
    </database>
</sqlMap>