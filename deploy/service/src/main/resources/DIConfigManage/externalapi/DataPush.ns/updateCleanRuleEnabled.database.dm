<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="updateCleanRuleEnabled" description="" >
        <![CDATA[
            ## 数据映射文件(database)，更新资料集清理规则开关状态
            UPDATE bdst_rescatalog_clean_rule
            SET enabled = :enabled,
                last_updated_user_id = :last_updated_user_id,
                last_updated_date = :last_updated_date
            WHERE rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>