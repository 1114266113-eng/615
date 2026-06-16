<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConnect">
    <database id="insertFileConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 11:09:22
            INSERT INTO
              bdst_storage_connect (
                storage_id,
                storage_name,
                storage_server_ip,
                storage_server_port,
                storage_username,
                storage_password,
                storage_type
              )
            VALUES
              (
                '#idString()',
                :storage_name,
                :storage_server_ip,
                :storage_server_port,
                :storage_username,
                :storage_password,
                :storage_type
              )
        ]]>
    </database>
</sqlMap>