<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Connention">
    <database id="getConfigById" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/1 17:04:45
            SELECT
              connect_id,
              connect_name,
              database_type,
              database_driver_jar AS driverPath,
              database_driver as driverClassName,
              db_server_ip,
              db_server_port,
              db_schema,
              db_username,
              db_password,
              url_config
            FROM
              db_config_connect
            WHERE
              connect_id = :connect_id
            
        ]]>
    </database>
</sqlMap>