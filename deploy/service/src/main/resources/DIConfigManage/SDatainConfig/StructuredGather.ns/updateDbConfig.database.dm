<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="updateDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 15:34:42
            update bdst_in_db_config
            set  rescatalog_id = :rescatalog_id,
              in_db_config_name = :in_db_config_name,
              memo = :memo,
              incremental = :incremental,
              incremental_type = :incremental_type,
              incremental_field = :incremental_field,
              source_connect_id = :source_connect_id,
              source_table_name = :source_table_name,
              last_updated_date = now(),
              business_system_code = :business_system_code,
              cron_expr = :cron_expr
            where
              in_db_config_id = :in_db_config_id
            
        ]]>
    </database>
</sqlMap>