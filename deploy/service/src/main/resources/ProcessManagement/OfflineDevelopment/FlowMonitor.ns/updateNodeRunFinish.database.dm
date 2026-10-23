<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunFinish" description="节点成功（CAS：只覆盖仍处于 running 且令牌一致的本轮执行）" >
        <![CDATA[
            ## 数据映射文件(database)：节点成功（CAS：只覆盖仍处于 running 且令牌一致的本轮执行）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'success',
                end_time     = now(),
                duration_sec = :duration_sec,
                read_rows    = :read_rows,
                write_rows   = :write_rows,
                fail_rows    = :fail_rows,
                error_code   = NULL,
                error_msg    = NULL,
                log_text     = :log_text,
                result_json  = :result_json
            WHERE node_run_id = :node_run_id
              AND run_state = 'running'
            #if ($P.execution_token && $P.execution_token != '')
              AND execution_token = :execution_token
            #end
        ]]>
    </database>
</sqlMap>
