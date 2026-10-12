<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowNodesWithTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)：执行器装图（节点 + 脚本 + 调度 + 执行目标库一次取全）
            SELECT
                c.catalog_id,
                c.node_name,
                c.node_order,
                c.pos_x,
                c.pos_y,
                t.task_id,
                t.node_type,
                t.code_content,
                t.retry_times,
                t.retry_interval,
                t.timeout_value,
                t.timeout_unit,
                t.resource_group,
                t.target_connect_id
            FROM bdst_dev_catalog c
            INNER JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.parent_id = :flow_id
              AND c.node_state = '10'
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>