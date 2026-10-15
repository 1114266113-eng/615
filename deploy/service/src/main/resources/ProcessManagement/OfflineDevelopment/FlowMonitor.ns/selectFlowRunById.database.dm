<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectFlowRunById" description="" >
        <![CDATA[
            ## 数据映射文件(database)：实例详情
            SELECT
                r.run_id,
                r.flow_id,
                r.project_id,
                r.run_batch,
                r.biz_date,
                r.run_state,
                r.trigger_type,
                r.start_time,
                r.end_time,
                r.duration_sec,
                r.created_user_id,
                u.user_name AS created_user_name,
                r.creation_date,
                c.node_name AS flow_name
            FROM bdst_dev_flow_run r
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = r.flow_id
            LEFT JOIN ts_user u ON u.account = r.created_user_id
            WHERE r.run_id = :run_id
            
        ]]>
    </database>
</sqlMap>