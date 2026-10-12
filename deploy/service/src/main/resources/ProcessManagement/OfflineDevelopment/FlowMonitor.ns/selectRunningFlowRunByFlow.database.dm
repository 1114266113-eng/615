<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectRunningFlowRunByFlow" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程下等待/运行中的实例（删除保护、并发提交校验）
            SELECT
                run_id,
                flow_id,
                run_batch,
                run_state,
                trigger_type,
                start_time
            FROM bdst_dev_flow_run
            WHERE flow_id = :flow_id
              AND run_state IN ('waiting', 'running')
            ORDER BY creation_date DESC
            
        ]]>
    </database>
</sqlMap>