<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunFailAfterRestart" description="" >
        <![CDATA[
            ## 数据映射文件(database)：启动自愈——重启前处于 running 的节点实例置失败（可重跑）
            ## 由构件先查出自愈目标节点实例，再逐条调用本映射（避免依赖库方言的多表 UPDATE）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'failed',
                end_time     = now(),
                duration_sec = :duration_sec,
                error_code   = 'PROCESS_RESTARTED',
                error_msg    = :error_msg,
                log_text     = :log_text
            WHERE node_run_id = :node_run_id
              AND run_state = 'running'
            
        ]]>
    </database>
</sqlMap>