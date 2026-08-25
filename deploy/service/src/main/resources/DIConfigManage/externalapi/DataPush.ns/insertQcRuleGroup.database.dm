<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="insertQcRuleGroup" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入单条数据质量控制规则组
            INSERT INTO bdst_qc_rule_group (
              rule_group_id,
              rescatalog_id,
              required,
              unique_flag,
              group_seq,
              created_user_id,
              creation_date
            ) VALUES (
              :rule_group_id,
              :rescatalog_id,
              :required,
              :unique_flag,
              :group_seq,
              :created_user_id,
              :creation_date
            )
            
        ]]>
    </database>
</sqlMap>