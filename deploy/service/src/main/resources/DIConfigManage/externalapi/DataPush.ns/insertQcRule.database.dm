<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertQcRule" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入单条数据质量控制规则（字段级，关联规则组）
            INSERT INTO bdst_qc_rule (
              rule_id,
              rescatalog_id,
              rule_group_id,
              field_name,
              rule_type,
              connector,
              rule_value,
              rule_memo,
              enabled,
              rule_seq,
              created_user_id,
              creation_date,
              last_updated_user_id,
              last_updated_date
            ) VALUES (
              :rule_id,
              :rescatalog_id,
              :rule_group_id,
              :field_name,
              :rule_type,
              :connector,
              :rule_value,
              :rule_memo,
              :enabled,
              :rule_seq,
              :created_user_id,
              :creation_date,
              :last_updated_user_id,
              :last_updated_date
            )
            
        ]]>
    </database>
</sqlMap>