<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectTargetDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/25
            SELECT
              r.rescatalog_id,
              r.rescatalog_type,
              r.table_code,
              r.table_name,
              r.target_connect_id,
              c.connect_name,
              c.database_type,
              c.db_server_ip,
              c.db_server_port,
              c.db_schema,
              c.db_username,
              c.db_password,
              c.url_config
            FROM
              bdst_rescatalog r
            LEFT JOIN db_config_connect c ON r.target_connect_id = c.connect_id
            WHERE
              r.rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>