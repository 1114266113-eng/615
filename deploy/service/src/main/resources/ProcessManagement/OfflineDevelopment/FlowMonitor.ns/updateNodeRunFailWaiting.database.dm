<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunFailWaiting" description="" >
        <![CDATA[
            ## 数据映射文件(database)：尚未开始执行的节点直接置失败（流程有环、装图失败等入口级异常）
            ## 只动 waiting 行：running 行的终态写入必须走 updateNodeRunFail / updateNodeRunFinish（带 CAS，B1）
            UPDATE bdst_dev_node_run
            SET
                run_state    = 'failed',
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