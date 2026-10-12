<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="insertFlowRun" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增流程执行实例（提交时 waiting，start_time 由执行器写入）
            INSERT INTO bdst_dev_flow_run (
                run_id,
                flow_id,
                project_id,
                run_batch,
                biz_date,
                run_state,
                trigger_type,
                start_time,
                end_time,
                duration_sec,
                created_user_id,
                creation_date
            ) VALUES (
                :run_id,
                :flow_id,
                :project_id,
                :run_batch,
                #if ($P.biz_date && $P.biz_date != '') :biz_date #else NULL #end,
                'waiting',
                #if ($P.trigger_type && $P.trigger_type != '') :trigger_type #else 'manual' #end,
                NULL,
                NULL,
                NULL,
                '$S.account',
                now()
            )
            
        ]]>
    </database>
</sqlMap>