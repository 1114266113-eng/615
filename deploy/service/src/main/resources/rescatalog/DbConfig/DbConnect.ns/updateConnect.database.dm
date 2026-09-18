<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="updateConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 10:40:33
            UPDATE db_config_connect
            SET
              application_type = null,
              database_type = COALESCE((SELECT text FROM db_config_code WHERE code = :database_type), :database_type),
              instance_name = null,
              connect_method = null,
              connect_name = :connect_name,
              database_name = :database_name,
              db_server_ip = :db_server_ip,
              db_server_port = :db_server_port,
              db_username = :db_username,
              db_password = :db_password,
              database_driver = :database_driver,
              db_classify = :db_classify,
              created_user_name = '$S.name',
              creation_date = now(),
              last_updated_date = now(),
              db_encoded = null,
              db_schema = :db_schema,
              db_public = :db_public,
              database_driver_jar = :database_driver_jar,
              url_config = :url_config,
              storage_type = :storage_type
            WHERE
              connect_id = :connect_id
        ]]>
    </database>
</sqlMap>