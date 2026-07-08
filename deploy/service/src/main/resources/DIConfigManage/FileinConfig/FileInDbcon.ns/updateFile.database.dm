<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="updateFile" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/1 15:22:38
            update bdst_rescatalog_file
            set 
                origin_file_name = :origin_file_name,
                origin_file_path = :origin_file_path,
                file_name = :file_name,
                file_path = :file_path,
                file_download_url = :file_download_url,
                file_size = :file_size,
                file_type = :file_type,
                file_type = :file_type,
                memo = :memo,   
                last_updated_user_id = '$S.account',
                last_updated_user_name = '$S.name',
                last_updated_date = now(),
                last_updated_ip = '$S.ip',
                file_modifyTime = :file_modifyTime,
                duration_time = :duration_time
            where file_id = :file_id
        ]]>
    </database>
</sqlMap>