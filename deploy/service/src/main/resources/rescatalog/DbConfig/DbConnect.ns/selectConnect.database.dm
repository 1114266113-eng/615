<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectConnect" description=""  >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/24 10:44:46
            ## 数据映射文件(database)，创建于2026/7/6 10:12:48
            SELECT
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
            FROM
              db_config_connect
              where 1=1
                   #if ($P.connect_name && $P.connect_name != '')
                AND connect_name LIKE CONCAT('%', :connect_name, '%')
              #end
              #if ($P.storage_type && $P.storage_type != '')
                AND storage_type = :storage_type
              #end
              order by last_updated_date desc
            
        ]]>
    </database>
</sqlMap>