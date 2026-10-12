<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunByFlow" description="" >
        <![CDATA[
            ## 数据映射文件(database)：按流程查历史时次（监控页）
            SELECT
                r.run_id,
                r.flow_id,
                r.project_id,
                r.run_batch,
                r.biz_date,
                r.run_state,
                r.trigger_type,
                r.start_time,
                r.end_time,
                r.duration_sec,
                r.creation_date
            FROM bdst_dev_flow_run r
            WHERE r.flow_id = :flow_id
            #if ($P.run_batch && $P.run_batch != '')
              AND r.run_batch = :run_batch
            #end
            #if ($P.run_state && $P.run_state != '')
              AND r.run_state = :run_state
            #end
            ORDER BY r.run_batch DESC, r.creation_date DESC
            
        ]]>
    </database>
</sqlMap>