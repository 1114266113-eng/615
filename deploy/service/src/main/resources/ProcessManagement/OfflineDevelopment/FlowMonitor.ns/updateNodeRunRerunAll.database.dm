<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunRerunAll" description="" >
        <![CDATA[
            ## 数据映射文件(database)：重跑整时次——实例内全部节点重置为等待（正在跑的节点不动）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'waiting',
                rerun_flag   = '10',
                retry_count  = 0,
                start_time   = NULL,
                end_time     = NULL,
                duration_sec = NULL,
                read_rows    = 0,
                write_rows   = 0,
                fail_rows    = 0,
                error_code   = NULL,
                error_msg    = NULL,
                log_text     = NULL,
                result_json  = NULL
            WHERE run_id = :run_id
              AND run_state <> 'running'
            
        ]]>
    </database>
</sqlMap>