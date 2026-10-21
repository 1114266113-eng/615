<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunSkip" description="" >
        <![CDATA[
            ## 数据映射文件(database)：上游失败 / 流程上游依赖未就绪 → 节点跳过（run_state='skipped'，Q1/D1 已确认新增该值）
            ## error_code 由调用方传入：UPSTREAM_FAILED（上游节点失败）/ UPSTREAM_NOT_READY（上游依赖数据集采集未成功）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'skipped',
                end_time     = now(),
                duration_sec = 0,
                error_code   = :error_code,
                error_msg    = :error_msg,
                log_text     = :log_text
            WHERE node_run_id = :node_run_id
              AND run_state = 'waiting'
            
        ]]>
    </database>
</sqlMap>