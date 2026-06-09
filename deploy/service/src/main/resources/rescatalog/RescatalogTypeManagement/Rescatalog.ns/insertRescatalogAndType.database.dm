<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="insertRescatalogAndType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 14:54:58
            INSERT INTO
              bdst_catalog_type_rel (
                rel_id,
                rescatalog_type_id,
                rescatalog_id,
                created_user_id,
                created_user_name,
                creation_date
              )
            VALUES
              (
                '#idLong()',
                :id,
                :rescatalog_record_id,
                '$S.account',
                '$S.name',
                NOW()
              )
        ]]>
    </database>
</sqlMap>