<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="insertDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 15:00:03
            INSERT INTO
              bdst_in_db_config (
                in_db_config_id,
                rescatalog_id,
                in_db_config_name,
                created_user_id,
                created_user_name,
                created_date,
                memo,
                incremental,
                incremental_type,
                incremental_field,
                source_connect_id,
                source_table_name,
                target_table_name,
                target_connect_id,
                business_system_code,
                cron_expr,
                publish_state
                
              )
            VALUES
              (
                :in_db_config_id,
                :rescatalog_id,
                :in_db_config_name,
                '$S.id',
                '$S.account',
                now(),
                :memo,
                :incremental,
                :incremental_type,
                :incremental_field,
                :source_connect_id,
                :source_table_name,
                :table_code,
                :target_connect_id,
                :business_system_code,
                :cron_expr,
                '0'
              )
        ]]>
    </database>
</sqlMap>