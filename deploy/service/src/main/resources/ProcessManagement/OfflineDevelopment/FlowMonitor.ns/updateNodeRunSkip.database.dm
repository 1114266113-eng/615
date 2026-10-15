<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunSkip" description="" >
        <![CDATA[
            ## 数据映射文件(database)：上游失败 → 下游节点跳过（run_state='skipped'，Q1/D1 已确认新增该值）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'skipped',
                end_time     = now(),
                duration_sec = 0,
                error_code   = 'UPSTREAM_FAILED',
                error_msg    = :error_msg,
                log_text     = :log_text
            WHERE node_run_id = :node_run_id
              AND run_state = 'waiting'
            
        ]]>
    </database>
</sqlMap>