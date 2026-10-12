<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="selectSubmitById" description="" >
        <![CDATA[
            ## 数据映射文件(database)：提交详情（审核页右侧：提交快照 + 审核态；姓名 join 带出，Q9）
            SELECT
                s.submit_id,
                s.project_id,
                s.biz_type,
                s.biz_id,
                s.biz_name,
                s.content_snapshot,
                s.submit_user_id,
                usr.user_name AS submit_user_name,
                s.submit_date,
                s.audit_state,
                s.auditor_id,
                aud.user_name AS auditor_name,
                s.audit_date,
                s.audit_reason,
                c.parent_id,
                c.node_name,
                c.node_state,
                t.node_type,
                t.cycle,
                t.cron,
                t.retry_times,
                t.retry_interval,
                t.timeout_value,
                t.timeout_unit,
                t.resource_group,
                t.target_connect_id,
                t.release_state
            FROM bdst_dev_submit s
            LEFT JOIN bdst_dev_catalog c ON c.catalog_id = s.biz_id
            LEFT JOIN bdst_dev_task    t ON t.catalog_id = s.biz_id
            LEFT JOIN ts_user usr ON usr.account = s.submit_user_id
            LEFT JOIN ts_user aud ON aud.account = s.auditor_id
            WHERE s.submit_id = :submit_id
            
        ]]>
    </database>
</sqlMap>