<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectRescatalogConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/21
            SELECT
              a.rescatalog_id,
              a.rescatalog_name,
              a.rescatalog_type,
              a.table_code,
              a.table_name,
              a.target_connect_id,
              a.storage_id,
              c.database_type
            FROM
              bdst_rescatalog a
            LEFT JOIN db_config_connect c ON a.target_connect_id = c.connect_id
            WHERE
              a.rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>