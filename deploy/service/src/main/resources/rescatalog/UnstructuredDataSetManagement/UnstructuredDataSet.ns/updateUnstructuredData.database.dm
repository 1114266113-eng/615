<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnstructuredDataSet">
    <database id="updateUnstructuredData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 13:58:50
            UPDATE bdst_rescatalog_record
            SET
              rescatalog_code = :rescatalog_code,
              rescatalog_name = :rescatalog_name,
              memo = :memo,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = NOW(),
              last_updated_ip = '$S.ip',
              storage_method = :storage_method,
              rescatalog_type = :rescatalog_type
            WHERE
              rescatalog_record_id = :rescatalog_record_id
        ]]>
    </database>
</sqlMap>