<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="dbconfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/9 14:37:34
            select a.*,b.storage_type,b.db_server_ip,
            b.db_server_port,b.db_username,b.db_password,b.database_driver,b.url_config,b.db_schema 
            from bdst_in_db_config a,db_config_connect b where 
            a.in_db_config_id = :in_db_config_id
            and a.target_connect_id = b.connect_id
        ]]>
    </database>
</sqlMap>