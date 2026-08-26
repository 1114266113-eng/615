<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectCleanRule" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询资料集数据清理规则主记录
            SELECT
              clean_rule_id,
              rescatalog_id,
              enabled,
              clean_time,
              last_clean_time
            FROM
              bdst_rescatalog_clean_rule
            WHERE
              rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>