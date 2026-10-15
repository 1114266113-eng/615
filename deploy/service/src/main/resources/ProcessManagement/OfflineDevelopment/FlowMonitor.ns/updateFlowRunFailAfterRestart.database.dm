<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateFlowRunFailAfterRestart" description="" >
        <![CDATA[
            ## 数据映射文件(database)：启动自愈——清理重启留下的 running 僵尸实例（耗时由构件按 start_time 计算后传入）
            UPDATE bdst_dev_flow_run
            SET
                run_state    = 'failed',
                end_time     = now(),
                duration_sec = :duration_sec
            WHERE run_id = :run_id
              AND run_state = 'running'
            
        ]]>
    </database>
</sqlMap>