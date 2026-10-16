<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectNodeRunByFlowRun" description="" >
        <![CDATA[
            ## 数据映射文件(database)：画布逐节点运行结果（#14）
            SELECT
                n.node_run_id,
                n.run_id,
                n.flow_id,
                n.node_id,
                n.node_name,
                n.node_type,
                n.run_state,
                n.start_time,
                n.end_time,
                n.duration_sec,
                n.read_rows,
                n.write_rows,
                n.fail_rows,
                n.error_code,
                n.error_msg,
                n.log_text,
                n.result_json,
                n.retry_count,
                n.rerun_flag,
                n.creation_date,
                COALESCE(fn.pos_x, c.pos_x)           AS pos_x,
                COALESCE(fn.pos_y, c.pos_y)           AS pos_y,
                COALESCE(fn.node_order, c.node_order) AS node_order
            FROM bdst_dev_node_run n
            LEFT JOIN bdst_dev_flow_node fn ON fn.flow_id = n.flow_id AND fn.catalog_id = n.node_id
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = n.node_id
            WHERE n.run_id = :run_id
            ORDER BY n.creation_date ASC
            
        ]]>
    </database>
</sqlMap>