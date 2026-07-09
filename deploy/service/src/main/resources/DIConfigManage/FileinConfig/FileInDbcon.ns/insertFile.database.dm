<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="insertFile" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/17 15:05:29
            INSERT INTO bdst_rescatalog_file (
                file_id,
            	in_file_config_id,
                rescatalog_id,
                origin_file_name,
                origin_file_path,
                file_name,
                file_path,
                file_download_url,
                file_size,
                file_type,
                memo,
                created_user_id,
                created_user_name,
                creation_date,
                storage_id,
                file_modifyTime,
                duration_time
            ) VALUES (
                '#idString()',
            	:in_file_config_id,
                :rescatalog_id,
                :origin_file_name,
                :origin_file_path,
                :file_name,
                :file_path,
                :file_download_url,
                :file_size,
                :file_type,
                :memo,
                '$S.account',
                '$S.name',
                now(),
                :storage_id,
                :file_modifyTime,
                :duration_time
            )
        ]]>
    </database>
</sqlMap>