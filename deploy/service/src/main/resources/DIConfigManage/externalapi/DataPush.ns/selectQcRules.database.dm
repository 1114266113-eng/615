<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectQcRules" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询资料集数据质量控制规则（字段级规则，含规则组关联与连接关系）
            SELECT
              rule_id,
              rescatalog_id,
              rule_group_id,
              field_name,
              rule_type,
              connector,
              rule_value,
              rule_memo,
              enabled,
              rule_seq
            FROM
              bdst_qc_rule
            WHERE
              rescatalog_id = :rescatalog_id
              AND enabled = '1'
            ORDER BY rule_group_id ASC, rule_seq ASC
            
        ]]>
    </database>
</sqlMap>