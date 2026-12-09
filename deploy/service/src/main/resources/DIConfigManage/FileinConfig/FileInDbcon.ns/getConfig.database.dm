<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="getConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 14:31:15
            ## 存储配置为可选关联：ODS 资料集（bdst_rescatalog_record）没有 storage_id 时也要能取到采集配置
            select a.*,b.storage_id,c.storage_name,c.storage_password,c.storage_server_ip,c.storage_server_port,c.storage_type,c.storage_username,d.text as storage_type_name 
            from bdst_in_file_config a
            LEFT JOIN bdst_rescatalog b on a.rescatalog_id = b.rescatalog_id
            LEFT JOIN bdst_storage_connect c on b.storage_id = c.storage_id
            LEFT JOIN ts_dict d on d.code = c.storage_type and d.type='storage_code'
            where in_file_config_id = :in_file_config_id
        ]]>
    </database>
</sqlMap>