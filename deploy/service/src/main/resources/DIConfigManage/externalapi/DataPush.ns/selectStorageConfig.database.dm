<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectStorageConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/24
            SELECT
              s.storage_id,
              s.storage_name,
              s.storage_type,
              s.storage_server_ip,
              s.storage_server_port,
              s.web_server_port,
              s.storage_username,
              s.storage_password,
              e.text AS storage_type_name
            FROM
              bdst_storage_connect s
            LEFT JOIN ts_dict e ON s.storage_type = e.code AND e.type = 'storage_code'
            WHERE
              s.storage_id = :storage_id
            
        ]]>
    </database>
</sqlMap>