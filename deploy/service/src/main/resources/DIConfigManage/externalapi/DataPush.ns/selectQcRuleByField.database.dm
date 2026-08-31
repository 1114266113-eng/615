<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectQcRuleByField" description="" >
        <![CDATA[
            ## 数据映射文件(database)，按资料集 + 元数据ID 精确查询单个字段的管控规则
            ## metadata_id 与 field_name（物理列名）双存：本查询按 metadata_id 直查，无需先映射物理列名
            SELECT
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
              rule_seq
            FROM
              bdst_qc_rule
            WHERE
              rescatalog_id = :rescatalog_id
              AND metadata_id = :metadata_id
              AND enabled = '1'
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>