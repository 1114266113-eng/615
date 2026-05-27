<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaDataType">
    <database id="updateMetaDataTypeName" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 14:37:57
            UPDATE bdst_metadata_type
            SET
              name = :name,
              last_updated_date = now(),
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_ip = '$S.ip'
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>