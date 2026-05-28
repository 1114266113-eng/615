<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaDataType">
    <database id="insertMetaDataType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 14:38:43
            INSERT INTO
              bdst_metadata_type (
                id,
                code,
                name,
                grade,
                belongto,
                sequence,
                memo,
                created_user_id,
                created_user_name,
                creation_date,
                last_updated_user_id,
                last_updated_user_name,
                last_updated_date,
                last_updated_ip
              )
            VALUES
              (
                '#idLong()',
                :code,
                :name,
                :grade,
                :belongto,
                :sequence,
                :memo,
                '$S.account',
                '$S.name',
                now(),
                '$S.account',
                '$S.name',
                now(),
                '$S.ip'
              )
        ]]>
    </database>
</sqlMap>