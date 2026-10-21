<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectTaskDepByTaskId" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点的上游依赖列表
            ## 流程级依赖的 up_task_id 是资料集ID(bdst_rescatalog_record.rescatalog_record_id)，
            ## 额外带出资料集名称 / 物理表名，供运行前置校验的日志使用；节点级依赖仍取 catalog 名称。
            SELECT
                d.dep_id,
                d.task_id,
                d.up_task_id,
                c.node_name  AS up_node_name,
                c.node_type  AS up_node_type,
                c.catalog_id AS up_catalog_id,
                r.rescatalog_name     AS up_rescatalog_name,
                r.table_code          AS up_rescatalog_table_code
            FROM bdst_dev_task_dep d
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = d.up_task_id
            LEFT JOIN bdst_rescatalog_record r ON r.rescatalog_record_id = d.up_task_id
            WHERE d.task_id = :task_id
            ORDER BY d.creation_date ASC
            
        ]]>
    </database>
</sqlMap>