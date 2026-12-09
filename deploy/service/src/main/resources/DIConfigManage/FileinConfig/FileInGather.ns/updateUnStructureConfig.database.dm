<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="updateUnStructureConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 16:14:22
            UPDATE
              bdst_in_file_config
            SET
              in_file_config_name = :in_file_config_name,
              inway = :inway,
              username = :username,
              passwd = :passwd,
              bucket_name = :bucket_name,
              server_ip = :server_ip,
              source_file_path = :source_file_path,
              filename_rule = :filename_rule,
              is_contain_sub_directory = :is_contain_sub_directory,
              sub_directory_filename_rule = :sub_directory_filename_rule,
              incremental = :incremental,
              last_updated_date = NOW(),
              last_updated_id = '$S.account',
              memo = :memo,
              rescatalog_id = :rescatalog_id,
              business_system_code = :business_system_code
            WHERE
              in_file_config_id = :in_file_config_id
        ]]>
    </database>
</sqlMap>