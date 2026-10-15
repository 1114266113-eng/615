<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateFlowRunStart" description="" >
        <![CDATA[
            ## 数据映射文件(database)：抢占执行权（CAS：影响 0 行说明已有执行线程在跑 → 直接 return）
            UPDATE bdst_dev_flow_run
            SET
                run_state  = 'running',
                start_time = now()
            WHERE run_id = :run_id
              AND run_state IN ('waiting', 'failed', 'success')
            
        ]]>
    </database>
</sqlMap>