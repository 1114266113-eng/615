<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="updateAudit" description="" >
        <![CDATA[
            ## 数据映射文件(database)：审核三态（并发安全：WHERE 带 audit_state='10'，影响 0 行即已被他人处理）
            UPDATE bdst_dev_submit
            SET
                audit_state  = :audit_state,
                auditor_id   = '$S.account',
                audit_date   = now(),
                audit_reason = :audit_reason
            WHERE submit_id = :submit_id
              AND audit_state = '10'
            
        ]]>
    </database>
</sqlMap>