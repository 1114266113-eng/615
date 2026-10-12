<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="selectSubmitList" description="" >
        <![CDATA[
            ## 数据映射文件(database)：提交审核记录列表（GridData 分页）
            SELECT
                s.submit_id,
                s.project_id,
                p.project_name,
                s.biz_type,
                s.biz_id,
                s.biz_name,
                s.submit_user_id,
                usr.user_name  AS submit_user_name,
                s.submit_date,
                s.audit_state,
                s.auditor_id,
                aud.user_name  AS auditor_name,
                s.audit_date,
                s.audit_reason
            FROM bdst_dev_submit s
            LEFT JOIN bdst_dev_project p ON p.project_id = s.project_id
            LEFT JOIN ts_user usr ON usr.account = s.submit_user_id
            LEFT JOIN ts_user aud ON aud.account = s.auditor_id
            WHERE 1=1
            #if ($P.submit_id && $P.submit_id != '')
                AND s.submit_id = :submit_id
            #end
            #if ($P.project_id && $P.project_id != '')
                AND s.project_id = :project_id
            #end
            #if ($P.biz_type && $P.biz_type != '')
                AND s.biz_type = :biz_type
            #end
            #if ($P.biz_id && $P.biz_id != '')
                AND s.biz_id = :biz_id
            #end
            #if ($P.biz_name && $P.biz_name != '')
                AND s.biz_name LIKE CONCAT('%', :biz_name, '%')
            #end
            #if ($P.audit_state && $P.audit_state != '')
                AND s.audit_state = :audit_state
            #end
            #if ($P.submit_user_id && $P.submit_user_id != '')
                AND s.submit_user_id = :submit_user_id
            #end
            #if ($P.submit_date_begin && $P.submit_date_begin != '')
                AND s.submit_date >= :submit_date_begin
            #end
            #if ($P.submit_date_end && $P.submit_date_end != '')
                AND s.submit_date <= :submit_date_end
            #end
            ORDER BY s.submit_date DESC
            
        ]]>
    </database>
</sqlMap>