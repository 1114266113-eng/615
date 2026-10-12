<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="insertNodeRun" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增节点执行实例（批量：List<Map> 逐条执行，node_run_id 由构件生成）
            INSERT INTO bdst_dev_node_run (
                node_run_id,
                run_id,
                flow_id,
                node_id,
                node_name,
                node_type,
                run_state,
                retry_count,
                rerun_flag,
                read_rows,
                write_rows,
                fail_rows,
                creation_date
            ) VALUES (
                :node_run_id,
                :run_id,
                :flow_id,
                :node_id,
                #if ($P.node_name && $P.node_name != '') :node_name #else NULL #end,
                #if ($P.node_type && $P.node_type != '') :node_type #else NULL #end,
                'waiting',
                0,
                '00',
                0,
                0,
                0,
                now()
            )
            
        ]]>
    </database>
</sqlMap>