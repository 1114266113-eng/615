<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowNodesWithTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)：执行器装图（节点 + 脚本 + 调度 + 执行目标库 + 输出契约一次取全）
            ## 与 selectFlowNodes 同口径：只装本流程画布上的节点（bdst_dev_flow_node 中 flow_id 是本流程且 pos_x 非空），
            ## 归属本流程但已从画布移除（pos_x 为空）的节点不参与执行
            SELECT
                c.catalog_id,
                c.node_name,
                fn.node_order,
                fn.pos_x,
                fn.pos_y,
                fn.node_alias,
                t.task_id,
                t.node_type,
                t.code_content,
                t.retry_times,
                t.retry_interval,
                t.timeout_value,
                t.timeout_unit,
                t.resource_group,
                t.target_connect_id,
                t.output_mode,
                t.output_provider,
                t.output_statement,
                t.output_table,
                t.output_empty_policy,
                t.output_schema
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