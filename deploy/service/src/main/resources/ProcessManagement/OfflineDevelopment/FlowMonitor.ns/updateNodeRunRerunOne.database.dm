<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunRerunOne" description="" >
        <![CDATA[
            ## 数据映射文件(database)：重跑指定节点（同一时次内逐节点调用，唯一键决定不能插新行）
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
            WHERE node_run_id = :node_run_id
              AND run_state <> 'running'
            
        ]]>
    </database>
</sqlMap>