<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunFlows" description="" >
        <![CDATA[
            ## 数据映射文件(database)：监控页左树根层（只列有运行时次的流程，一个流程一行）
            ## 历史时次不在这里返回，展开流程时再按 flow_id 懒加载，避免把全量时次一次拉回前端
            SELECT
                g.flow_id,
                COALESCE(c.node_name, g.flow_id) AS flow_name,
                g.run_count,
                g.running_count,
                g.latest_batch,
                l.run_id    AS latest_run_id,
                l.run_state AS latest_state
            FROM (
                SELECT
                    flow_id,
                    COUNT(*) AS run_count,
                    COUNT(CASE WHEN run_state IN ('waiting', 'running') THEN 1 END) AS running_count,
                    MAX(run_batch) AS latest_batch
                FROM bdst_dev_flow_run
                GROUP BY flow_id
            ) g
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = g.flow_id
            LEFT JOIN (
                SELECT
                    flow_id,
                    run_id,
                    run_state,
                    ROW_NUMBER() OVER (PARTITION BY flow_id ORDER BY run_batch DESC, creation_date DESC) AS rn
                FROM bdst_dev_flow_run
            ) l ON l.flow_id = g.flow_id AND l.rn = 1
            ORDER BY g.latest_batch DESC, COALESCE(c.node_name, g.flow_id)
            
        ]]>
    </database>
</sqlMap>