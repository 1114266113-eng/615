<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConnect">
    <database id="updateFileConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 11:10:26
            update bdst_storage_connect
            set
                storage_name = :storage_name,
                storage_server_ip = :storage_server_ip,
                storage_server_port = :storage_server_port,
                  storage_password = CASE 
                    WHEN :storage_password IS NOT NULL AND :storage_password != '' 
                    THEN :storage_password 
                    ELSE storage_password 
                END,
                storage_username = CASE 
                    WHEN :storage_username IS NOT NULL AND :storage_username != '' 
                    THEN :storage_username 
                    ELSE storage_username 
                END,
                storage_type = :storage_type
            where
                storage_id = :storage_id
            
        ]]>
    </database>
</sqlMap>