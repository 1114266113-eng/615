<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunStat" description="" >
        <![CDATA[
            ## 数据映射文件(database)：时次级汇总（计数一律聚合，主表不存冗余计数）
            SELECT
                r.run_id,
                r.run_batch,
                r.run_state,
                COUNT(n.node_run_id)                                                     AS node_count,
                SUM(CASE WHEN n.run_state = 'success' THEN 1 ELSE 0 END)                 AS success_count,
                SUM(CASE WHEN n.run_state IN ('failed', 'skipped') THEN 1 ELSE 0 END)    AS fail_count,
                SUM(CASE WHEN n.run_state = 'running' THEN 1 ELSE 0 END)                 AS running_count,
                SUM(CASE WHEN n.run_state = 'waiting' THEN 1 ELSE 0 END)                 AS waiting_count,
                SUM(CASE WHEN n.run_state = 'skipped' THEN 1 ELSE 0 END)                 AS skipped_count,
                SUM(NVL(n.write_rows, 0))                                                AS write_rows
            FROM bdst_dev_flow_run r
            LEFT JOIN bdst_dev_node_run n ON n.run_id = r.run_id
            WHERE r.run_id = :run_id
            GROUP BY r.run_id, r.run_batch, r.run_state
            
        ]]>
    </database>
</sqlMap>