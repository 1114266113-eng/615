<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="insertRescatalogAndMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 15:06:45
            INSERT INTO
              bdst_catalog_metadata_rel_record (
                rescatalog_id,
                metadata_id,
                created_user_id,
                created_user_name,
                creation_date
              )
            VALUES
              (
                :rescatalog_record_id,
                :metadata_id,
                '$S.account',
                '$S.name',
                NOW()
              )
        ]]>
    </database>
</sqlMap>