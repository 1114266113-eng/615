<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInToBean">
    <database id="getConfig" description="" resultMap="com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig">
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 14:31:15
            select a.*,b.storage_id,c.storage_name,c.storage_password,c.storage_server_ip,c.storage_server_port,c.storage_type,c.storage_username,d.text as storage_type_name 
            from bdst_in_file_config a
            LEFT JOIN bdst_rescatalog b on a.rescatalog_id = b.rescatalog_id
            LEFT JOIN bdst_storage_connect c on b.storage_id = c.storage_id
            LEFT JOIN ts_dict d on d.code = c.storage_type
            where in_file_config_id = :in_file_config_id and d.type='storage_code'
        ]]>
    </database>
	
	<database id="selectPublishedRescatalog" description="">
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 14:31:15
            select * from bdst_rescatalog where rescatalog_id in 
			(select distinct rescatalog_id from bdst_rescatalog_file)
        ]]>
    </database>
</sqlMap>