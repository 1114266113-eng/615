<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="updateNodeRunRetry" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点重试计数（log_text 覆盖为本轮日志）
            UPDATE bdst_dev_node_run
            SET
                retry_count = :retry_count,
                log_text    = :log_text
            WHERE node_run_id = :node_run_id
              AND run_state = 'running'
            
        ]]>
    </database>
</sqlMap>