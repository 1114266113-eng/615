<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertCleanCondition" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入单条数据清理条件
            INSERT INTO bdst_rescatalog_clean_condition (
              condition_id,
              clean_rule_id,
              rescatalog_id,
              field_name,
              operator,
              condition_value,
              condition_seq
            ) VALUES (
              :condition_id,
              :clean_rule_id,
              :rescatalog_id,
              :field_name,
              :operator,
              :condition_value,
              :condition_seq
            )
            
        ]]>
    </database>
</sqlMap>