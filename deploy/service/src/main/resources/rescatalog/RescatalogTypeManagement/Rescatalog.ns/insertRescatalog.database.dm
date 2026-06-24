<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="insertRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 14:57:47
            INSERT INTO
              bdst_rescatalog_record (
                rescatalog_record_id,
                rescatalog_code,
                rescatalog_name,
                memo,
                created_user_id,
                created_user_name,
                creation_date,
                source_connect_id,
                target_connect_id,
                table_code,
                table_name,
                createtable
            
              )
            VALUES
              (
                :rescatalog_record_id,
                :rescatalog_code,
                :rescatalog_name,
                :memo,
                '$S.account',
                '$S.name',
                NOW(),
                :source_connect_id,
                :target_connect_id,
                :rescatalog_code,
                :rescatalog_name,
                :createtable
              )
        ]]>
    </database>
</sqlMap>