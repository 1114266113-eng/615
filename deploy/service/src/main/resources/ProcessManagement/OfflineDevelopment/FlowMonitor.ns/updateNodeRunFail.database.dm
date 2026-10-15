<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunFail" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点失败（CAS，error_code 分类：TIMEOUT / RUNTIME_NOT_DEPLOYED 等）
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
            
        ]]>
    </database>
</sqlMap>