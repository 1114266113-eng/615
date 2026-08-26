<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectCleanConditions" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询某清理规则下的清理条件
            SELECT
              condition_id,
              clean_rule_id,
              rescatalog_id,
              field_name,
              operator,
              condition_value,
              condition_seq
            FROM
              bdst_rescatalog_clean_condition
            WHERE
              clean_rule_id = :clean_rule_id
            ORDER BY condition_seq ASC
            
        ]]>
    </database>
</sqlMap>