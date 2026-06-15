<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnstructuredDataSet">
    <database id="insetUnstructuredData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 13:40:36
            INSERT INTO
              bdst_rescatalog_record (
                rescatalog_record_id,
                rescatalog_code,
                rescatalog_name,
                memo,
                created_user_id,
                created_user_name,
                creation_date,
                storage_method,
                rescatalog_type
              )
            VALUES
              (
                '#idString()',
                :rescatalog_code,
                :rescatalog_name,
                :memo,
                '$S.account',
                '$S.name',
                NOW(),
                :storage_method,
                :rescatalog_type
              )
        ]]>
    </database>
</sqlMap>