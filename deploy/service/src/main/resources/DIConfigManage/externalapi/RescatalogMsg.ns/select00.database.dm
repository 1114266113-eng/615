<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogMsg">
    <database id="select00" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/24 11:23:07
            SELECT
              b.*,
              CONCAT (b.url_config, b.db_server_ip, ':', b.db_server_port) AS url,
              database_driver AS 'driver-class-name',
              db_username AS username,
              db_password AS 'password',
              a.table_code
            FROM
              bdst_rescatalog a,
              db_config_connect b
            WHERE
              a.target_connect_id = b.connect_id
              AND a.rescatalog_id = :rescatalog_id
        ]]>
    </database>
</sqlMap>