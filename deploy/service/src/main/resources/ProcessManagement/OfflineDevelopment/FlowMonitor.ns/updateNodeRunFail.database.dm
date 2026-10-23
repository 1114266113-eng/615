<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunFail" description="节点失败（CAS，只覆盖仍处于 running 且令牌一致的本轮执行）" >
        <![CDATA[
            ## 数据映射文件(database)：节点失败（CAS，只覆盖仍处于 running 且令牌一致的本轮执行）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'failed',
                end_time     = now(),
                duration_sec = :duration_sec,
                read_rows    = :read_rows,
                write_rows   = :write_rows,
                fail_rows    = :fail_rows,
                error_code   = :error_code,
                error_msg    = :error_msg,
                log_text     = :log_text
            WHERE node_run_id = :node_run_id
              AND run_state = 'running'
            #if ($P.execution_token && $P.execution_token != '')
              AND execution_token = :execution_token
            #end
        ]]>
    </database>
</sqlMap>
