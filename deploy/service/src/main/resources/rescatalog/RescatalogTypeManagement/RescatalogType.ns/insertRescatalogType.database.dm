<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="insertRescatalogType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 13:58:09
            INSERT INTO
              bdst_rescatalog_type (
                id,
                code,
                text,
                belongto,
                grade,
                sequence,
                pic1,
                pic2,
                pic1name,
                pic2name,
                memo,
                created_user_id,
                created_user_name,
                created_time,
                root_id
              )
            VALUES
              (
                '#idLong()',
                :code,
                :text,
                NULLIF(:belongto, ''),
                :grade,
                :sequence,
                null,
                null,
                null,
                null,
                :memo,
                '$S.account',
                '$S.name',
                NOW(),
                :root_id
              )
        ]]>
    </database>
</sqlMap>