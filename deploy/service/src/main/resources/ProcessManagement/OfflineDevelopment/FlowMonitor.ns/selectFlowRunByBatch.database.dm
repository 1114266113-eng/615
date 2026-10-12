<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunByBatch" description="" >
        <![CDATA[
            ## 数据映射文件(database)：同一流程同一时次是否已有实例（唯一键 uk_dev_flow_run 的第一道关）
            SELECT
                run_id,
                flow_id,
                project_id,
                run_batch,
                run_state,
                trigger_type,
                start_time,
                end_time,
                duration_sec,
                creation_date
            FROM bdst_dev_flow_run
            WHERE flow_id   = :flow_id
              AND run_batch = :run_batch
            
        ]]>
    </database>
</sqlMap>