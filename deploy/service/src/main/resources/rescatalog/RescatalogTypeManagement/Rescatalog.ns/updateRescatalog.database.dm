<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="updateRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 14:23:19
            UPDATE bdst_rescatalog_record
            SET
              rescatalog_code = :rescatalog_code,
              rescatalog_name = :rescatalog_name,
              memo = :memo,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = NOW(),
              last_updated_ip = '$S.ip',
              source_connect_id = :source_connect_id,
              target_connect_id = :target_connect_id,
              table_code = :rescatalog_code,
              table_name = :rescatalog_name,
              createtable = :createtable
            WHERE
              rescatalog_record_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>