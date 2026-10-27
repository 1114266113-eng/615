<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectActiveNodeOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：查询节点可用输出
            ## 只认「产出它的那次执行仍是该节点的当前成功尝试」的一行：
            ##   o.execution_token = bdst_dev_node_run.execution_token 且该实例 run_state = 'success'
            ## 这样同一 run 内节点重跑过多次时，消费者不会读到旧尝试（或已被重建的同名 staging 表）的输出
            SELECT
                o.output_id,
                o.run_id,
                o.flow_id,
                o.node_id,
                o.node_alias,
                o.output_name,
                o.output_kind,
                o.provider,
                o.managed,
                o.status,
                o.execution_token,
                o.attempt_no,
                o.connect_id,
                o.table_name,
                o.row_count,
                o.column_json,
                o.inline_json,
                o.source_sql,
                o.error_msg,
                o.creation_date,
                o.expire_date
            FROM bdst_dev_node_output o
            INNER JOIN bdst_dev_node_run nr
                    ON nr.run_id = o.run_id
                   AND nr.node_id = o.node_id
            WHERE o.run_id = :run_id
              AND o.node_id = :node_id
              AND o.output_name = :output_name
              AND o.status = 'active'
              AND nr.run_state = 'success'
              AND nr.execution_token = o.execution_token
            ORDER BY o.creation_date DESC
            
        ]]>
    </database>
</sqlMap>