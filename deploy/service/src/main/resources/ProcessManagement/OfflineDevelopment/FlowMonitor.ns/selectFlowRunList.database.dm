<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunList" description="" >
        <![CDATA[
            ## 数据映射文件(database)：监控页左树子层（按 flow_id 懒加载某流程的时次），时次标签取 run_batch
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
            WHERE 1=1
            #if ($P.project_id && $P.project_id != '')
              AND r.project_id = :project_id
            #end
            #if ($P.flow_id && $P.flow_id != '')
              AND r.flow_id = :flow_id
            #end
            #if ($P.run_state && $P.run_state != '')
              AND r.run_state = :run_state
            #end
            #if ($P.run_batch && $P.run_batch != '')
              AND r.run_batch = :run_batch
            #end
            #if ($P.run_batch_begin && $P.run_batch_begin != '')
              AND r.run_batch >= :run_batch_begin
            #end
            #if ($P.run_batch_end && $P.run_batch_end != '')
              AND r.run_batch <= :run_batch_end
            #end
            ORDER BY r.run_batch DESC, r.creation_date DESC
            
        ]]>
    </database>
</sqlMap>