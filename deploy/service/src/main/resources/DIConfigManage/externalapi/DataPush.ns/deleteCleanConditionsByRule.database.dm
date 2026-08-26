<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="deleteCleanConditionsByRule" description="" >
        <![CDATA[
            ## 数据映射文件(database)，删除某清理规则下的全部清理条件（覆盖式保存前调用）
            DELETE FROM bdst_rescatalog_clean_condition
            WHERE clean_rule_id = :clean_rule_id
            
        ]]>
    </database>
</sqlMap>