<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectEnabledCleanRules" description="" >
        <![CDATA[
            ## 数据映射文件(database)，查询所有已开启的数据清理规则（含资料集目标库信息，定时任务用）
            SELECT
              r.clean_rule_id,
              r.rescatalog_id,
              r.enabled,
              r.clean_time,
              r.last_clean_time,
              a.rescatalog_name,
              a.rescatalog_type,
              a.table_code,
              a.target_connect_id,
              c.database_type
            FROM
              bdst_rescatalog_clean_rule r
              JOIN bdst_rescatalog a ON r.rescatalog_id = a.rescatalog_id
              LEFT JOIN db_config_connect c ON a.target_connect_id = c.connect_id
            WHERE
              r.enabled = '1'
            
        ]]>
    </database>
</sqlMap>