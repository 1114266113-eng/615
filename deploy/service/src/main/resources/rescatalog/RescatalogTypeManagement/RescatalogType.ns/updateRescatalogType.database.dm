<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="updateRescatalogType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 13:54:40
            UPDATE bdst_rescatalog_type
            SET
              text = :text,
              last_updated_user_id ='$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = NOW(),
              last_updated_ip = '$S.ip',
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>