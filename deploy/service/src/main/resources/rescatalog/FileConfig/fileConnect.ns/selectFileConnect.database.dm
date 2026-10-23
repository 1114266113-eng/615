<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConnect">
    <database id="selectFileConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 11:07:12
            select
                storage_id,
                storage_name,
                storage_server_ip,
                storage_server_port,
                web_server_port,
                storage_username,
                storage_password,
                storage_type
            from
                bdst_storage_connect
               where 1=1
                #if ($P.storage_name && $P.storage_name != '')
               AND storage_name LIKE CONCAT('%', :storage_name, '%')
                #end
                #if ($P.storage_type && $P.storage_type != '')
               AND storage_type = :storage_type
                #end
                order by storage_id desc
        ]]>
    </database>
</sqlMap>