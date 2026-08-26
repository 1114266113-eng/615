<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="deleteCleanRuleByRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，删除某资料集的清理规则主记录（覆盖式保存前调用）
            DELETE FROM bdst_rescatalog_clean_rule
            WHERE rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>