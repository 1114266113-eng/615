<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="updateCleanRuleTime" description="" >
        <![CDATA[
            ## 数据映射文件(database)，更新资料集清理规则的执行时刻与上次清理时间
            UPDATE bdst_rescatalog_clean_rule
            SET clean_time = :clean_time,
                last_clean_time = :last_clean_time
            WHERE rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>