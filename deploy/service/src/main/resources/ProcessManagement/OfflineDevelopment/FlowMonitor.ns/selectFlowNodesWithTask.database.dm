<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowNodesWithTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)：执行器装图（节点 + 脚本 + 调度 + 执行目标库一次取全）
            ## 与 selectFlowNodes 同口径：只装本流程画布上的节点（flow_id 是本流程且 pos_x 非空），
            ## 归属本流程但已从画布移除（pos_x 为空）的节点不参与执行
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
            WHERE c.flow_id = :flow_id
              AND c.pos_x IS NOT NULL
              AND c.node_state = '10'
            ORDER BY c.node_order ASC
            
        ]]>
    </database>
</sqlMap>