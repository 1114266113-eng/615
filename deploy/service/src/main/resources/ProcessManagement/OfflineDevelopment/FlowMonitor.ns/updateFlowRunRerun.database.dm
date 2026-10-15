<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateFlowRunRerun" description="" >
        <![CDATA[
            ## 数据映射文件(database)：重跑时把实例置回等待（#20，不新建实例）
            UPDATE bdst_dev_flow_run
            SET
                run_state    = 'waiting',
                end_time     = NULL,
                duration_sec = NULL
            WHERE run_id = :run_id
            
        ]]>
    </database>
</sqlMap>