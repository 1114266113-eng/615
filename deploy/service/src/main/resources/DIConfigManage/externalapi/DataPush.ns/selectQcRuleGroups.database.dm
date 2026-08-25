<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectQcRuleGroups" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询资料集数据质量控制规则组（组合级必填/判重）
            SELECT
              rule_group_id,
              rescatalog_id,
              required,
              unique_flag,
              group_seq
            FROM
              bdst_qc_rule_group
            WHERE
              rescatalog_id = :rescatalog_id
            ORDER BY group_seq ASC, rule_group_id ASC
            
        ]]>
    </database>
</sqlMap>