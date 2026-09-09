<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectTaskById" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集任务：按 ID 查任务（发布/下架/立即执行前校验用）
            SELECT
              in_db_config_id,
              rescatalog_id,
              in_db_config_name,
              gather_type,
              publish_state,
              incremental,
              incremental_field,
              source_table_name
            FROM
              bdst_in_db_config
            WHERE
              in_db_config_id = :in_db_config_id
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>