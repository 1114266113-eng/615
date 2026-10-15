<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectRunningNodeRuns" description="" >
        <![CDATA[
            ## 数据映射文件(database)：running 节点实例（启动自愈扫描用，含所属实例的 start_time）
            SELECT
                n.node_run_id,
                n.run_id,
                n.flow_id,
                n.node_id,
                n.node_name,
                n.start_time,
                r.start_time AS flow_start_time
            FROM bdst_dev_node_run n
            INNER JOIN bdst_dev_flow_run r ON r.run_id = n.run_id
            WHERE n.run_state = 'running'
            ORDER BY n.start_time ASC
            
        ]]>
    </database>
</sqlMap>