<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="insertConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 10:41:37
            INSERT INTO
              db_config_connect (
                connect_id,
                application_type,
                database_type,
                instance_name,
                connect_method,
                connect_name,
                database_name,
                db_server_ip,
                db_server_port,
                db_username,
                db_password,
                database_driver,
                db_classify,
                created_user_name,
                creation_date,
                last_updated_date,
                db_encoded,
                db_schema,
                db_public,
                database_driver_jar,
                url_config,
                storage_type
              )
            VALUES
              (
                #if ($P.connect_id && $P.connect_id != '') :connect_id #else '#idLong()' #end,
                null,
                COALESCE((SELECT text FROM db_config_code WHERE code = :database_type), :database_type),
                null,
                null,
                :connect_name,
                :database_name,
                :db_server_ip,
                :db_server_port,
                :db_username,
                :db_password,
                :database_driver,
                :db_classify,
                '$S.name',
                now(),
                now(),
                null,
                :db_schema,
                :db_public,
                :database_driver_jar,
                :url_config,
                :storage_type
              )
        ]]>
    </database>
</sqlMap>