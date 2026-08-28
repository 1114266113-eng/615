<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectQcRules" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询资料集数据质量控制规则（字段级：必填/判重/正则）
            ## 规则组已废弃，不再查询/依赖 rule_group_id 与 connector，按 rule_seq 排序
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
              AND enabled = '1'
            ORDER BY rule_seq ASC
            
        ]]>
    </database>
</sqlMap>