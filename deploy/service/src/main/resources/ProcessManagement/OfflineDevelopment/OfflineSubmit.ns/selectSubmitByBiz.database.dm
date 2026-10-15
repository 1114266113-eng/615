<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="selectSubmitByBiz" description="" >
        <![CDATA[
            ## 数据映射文件(database)：某流程/节点最近一次提交
            SELECT
                s.submit_id,
                s.project_id,
                s.biz_type,
                s.biz_id,
                s.biz_name,
                s.submit_user_id,
                s.submit_date,
                s.audit_state,
                s.auditor_id,
                s.audit_date,
                s.audit_reason
            FROM bdst_dev_submit s
            WHERE s.biz_type = :biz_type
              AND s.biz_id   = :biz_id
            ORDER BY s.submit_date DESC
            
        ]]>
    </database>
</sqlMap>