<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="inserterror" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/2 10:56:16
            INSERT INTO bdst_rescatalog_file_error (
                file_id,
            	in_file_config_id,
                rescatalog_id,
                origin_file_name,
                origin_file_path,
                file_size,
                file_type,
                created_user_id,
                created_user_name,
                creation_date,
                storage_id,
                file_modifyTime,
                error_msg,
                bdst_in_config_record_id,
                duration_time
            ) VALUES (
                '#idString()',
            	:in_file_config_id,
                :rescatalog_id,
                :origin_file_name,
                :origin_file_path,
                :file_size,
                :file_type,
                '$S.account',
                '$S.name', 
                now(),
                :storage_id,
                :file_modifyTime,
                :msg,
                :bdst_in_config_record_id,
                :duration_time
            )
        ]]>
    </database>
</sqlMap>