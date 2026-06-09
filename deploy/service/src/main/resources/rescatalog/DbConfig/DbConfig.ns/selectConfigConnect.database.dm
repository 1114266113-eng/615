<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConfig">
    <database id="selectConfigConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/9 17:12:13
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
              database_driver_jar,
              url_config
            FROM
              db_config_connect
        ]]>
    </database>
</sqlMap>