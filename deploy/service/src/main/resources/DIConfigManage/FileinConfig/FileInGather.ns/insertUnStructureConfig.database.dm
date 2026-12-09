<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="insertUnStructureConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 14:44:23
            INSERT INTO
              bdst_in_file_config (
                in_file_config_id,
                rescatalog_id,
                in_file_config_name,
                inway,
                username,
                passwd,
                bucket_name,
                server_ip,
                source_file_path,
                filename_rule,
                is_contain_sub_directory,
                sub_directory_filename_rule,
                incremental,
                created_user_id,
                creation_date,
                memo,
                rescatalog_type_id,
                business_system_code
              )
            VALUES
              (
                :in_file_config_id,
                :rescatalog_id,
                :in_file_config_name,
                :inway,
                :username,
                :passwd,
                :bucket_name,
                :server_ip,
                :source_file_path,
                :filename_rule,
                :is_contain_sub_directory,
                :sub_directory_filename_rule,
                :incremental,
                '$S.account',
                NOW(),
                :memo,
                :rescatalog_type_id,
                :business_system_code
              )
        ]]>
    </database>
</sqlMap>