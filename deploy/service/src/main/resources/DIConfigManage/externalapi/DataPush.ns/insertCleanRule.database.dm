<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertCleanRule" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入/覆盖资料集数据清理规则主记录
            INSERT INTO bdst_rescatalog_clean_rule (
              clean_rule_id,
              rescatalog_id,
              enabled,
              clean_time,
              created_user_id,
              creation_date,
              last_updated_user_id,
              last_updated_date
            ) VALUES (
              :clean_rule_id,
              :rescatalog_id,
              :enabled,
              :clean_time,
              :created_user_id,
              :creation_date,
              :last_updated_user_id,
              :last_updated_date
            )
            
        ]]>
    </database>
</sqlMap>