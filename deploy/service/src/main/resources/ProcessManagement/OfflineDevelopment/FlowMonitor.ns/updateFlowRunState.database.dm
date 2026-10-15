<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateFlowRunState" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程实例终态流转（running / success / failed，含耗时与结束时间）
            ## CAS：只有仍处于 running 的实例能被写终态，重跑已把状态置回 waiting 时不会被旧执行体覆盖
            UPDATE bdst_dev_flow_run
            SET
                run_state    = :run_state,
                end_time     = now(),
                duration_sec = :duration_sec
            WHERE run_id = :run_id
              AND run_state = 'running'
            
        ]]>
    </database>
</sqlMap>