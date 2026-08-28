<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertQcRule" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入单条数据质量控制规则（字段级：必填/判重/正则均落在字段上）
            ## 规则组已废弃，rule_group_id、connector 停止使用（列保留可空，不再传值）
            INSERT INTO bdst_qc_rule (
              rule_id,
              rescatalog_id,
              metadata_id,
              field_name,
              rule_type,
              required,
              unique_flag,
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
              :metadata_id,
              :field_name,
              :rule_type,
              :required,
              :unique_flag,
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