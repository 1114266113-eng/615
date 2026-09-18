<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectTaskById" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集任务：按 ID 查任务（发布/下架/执行/编辑前校验用，需含可变字段原值）
            SELECT
              in_db_config_id,
              rescatalog_id,
              in_db_config_name,
              gather_type,
              publish_state,
              gather_mode,
              incremental_type,
              incremental_field,
              incremental_value,
              incremental_time,
              cron_expr,
              business_system_code,
              memo,
              source_connect_id,
              source_table_name,
              target_connect_id
            FROM
              bdst_in_db_config
            WHERE
              in_db_config_id = :in_db_config_id
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>