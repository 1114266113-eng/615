<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="updateMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 16:10:42
            UPDATE bdst_metadata
            SET
              metadata_code = :metadata_code,
              metadata_name = :metadata_name,
              metadata_name_en = :metadata_name_en,
              name_item = :name_item,
              metadata_type = :metadata_type,
              data_type = :data_type,
              data_length = :data_length,
              data_scale = :data_scale,
              metadata_seq = :metadata_seq,
              metadata_memo = :metadata_memo,
              source_table = :source_table,
              source_system = :source_system,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.account_name',
              last_updated_date = NOW(),
              last_updated_ip = '$S.ip'
            WHERE
              metadata_id = :metadata_id
        ]]>
    </database>
</sqlMap>