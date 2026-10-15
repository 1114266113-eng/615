<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectRunningFlowRuns" description="" >
        <![CDATA[
            ## 数据映射文件(database)：全部 running 实例（启动自愈扫描，构件再按 start_time 早于本次启动判定）
            SELECT
                run_id,
                flow_id,
                run_batch,
                run_state,
                trigger_type,
                start_time,
                creation_date
            FROM bdst_dev_flow_run
            WHERE run_state = 'running'
            ORDER BY start_time ASC
            
        ]]>
    </database>
</sqlMap>