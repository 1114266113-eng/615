<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="deleteQcRuleGroupsByRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，删除某资料集的全部质量控制规则组（覆盖式保存前调用）
            DELETE FROM bdst_qc_rule_group
            WHERE rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>