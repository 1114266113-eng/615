<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectNodeRunState" description="" >
        <![CDATA[
            ## 数据映射文件(database)：单节点实例状态（重试/重跑前重读，B2）
            SELECT
                node_run_id,
                run_id,
                node_id,
                node_name,
                node_type,
                run_state,
                execution_token,
                retry_count,
                rerun_flag
            FROM bdst_dev_node_run
            WHERE node_run_id = :node_run_id
            
        ]]>
    </database>
</sqlMap>