<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="updateDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集：更新任务可变属性（限定仅快速采集任务可改）
            UPDATE
              bdst_in_db_config
            SET
              in_db_config_name = :in_db_config_name,
              incremental = :incremental,
              incremental_field = :incremental_field,
              cron_expr = :cron_expr,
              business_system_code = :business_system_code,
              memo = :memo,
              last_updated_date = now()
            WHERE
              in_db_config_id = :in_db_config_id
              AND gather_type = '1'
            
        ]]>
    </database>
</sqlMap>