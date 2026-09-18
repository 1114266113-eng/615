<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="insertDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速创建采集任务：新增采集任务配置（快速采集专用，gather_type 固定 1，创建即未发布 publish_state=0）
            INSERT INTO
              bdst_in_db_config (
                in_db_config_id,
                rescatalog_id,
                in_db_config_name,
                created_user_id,
                created_user_name,
                created_date,
                memo,
                gather_mode,
                incremental_type,
                incremental_field,
                source_connect_id,
                source_table_name,
                target_table_name,
                target_connect_id,
                business_system_code,
                gather_type,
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
                :gather_mode,
                :incremental_type,
                :incremental_field,
                :source_connect_id,
                :source_table_name,
                :table_code,
                :target_connect_id,
                :business_system_code,
                '1',
                :cron_expr,
                '0'
              )
            
        ]]>
    </database>
</sqlMap>