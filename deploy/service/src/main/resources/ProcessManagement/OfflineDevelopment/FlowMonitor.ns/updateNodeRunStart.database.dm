<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunStart" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点开始执行（生成本次执行令牌 execution_token）
            UPDATE bdst_dev_node_run
            SET
                run_state       = 'running',
                start_time      = now(),
                execution_token = :execution_token
            WHERE node_run_id = :node_run_id
            
        ]]>
    </database>
</sqlMap>