<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="insertMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 16:44:37
            INSERT INTO
              bdst_metadata (
                metadata_id,
                metadata_state,
                metadata_code,
                metadata_name,
                metadata_name_en,
                name_item,
                metadata_type,
                data_type,
                data_length,
                data_scale,
                metadata_seq,
                metadata_memo,
                created_user_id,
                created_user_name,
                creation_date,
                metadata_type_id
              )
            VALUES
              (
                '#idLong()',
                :metadata_state,
                :metadata_code,
                00,
                :metadata_name_en,
                :name_item,
                :metadata_type,
                :data_type,
                :data_length,
                :data_scale,
                :metadata_seq,
                :metadata_memo,
                '$S.account',
                '$S.name',
                now(),
                :id
              )
        ]]>
    </database>
</sqlMap>