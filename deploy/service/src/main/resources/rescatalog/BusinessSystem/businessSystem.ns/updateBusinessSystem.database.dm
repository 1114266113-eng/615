<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="businessSystem">
    <database id="updateBusinessSystem" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/7 10:21:11
            UPDATE business_system
            SET
              business_system_name = :business_system_name,
              created_user_name = '$P.name',
              last_updated_date = now()
            WHERE
              business_system_code = :business_system_code
        ]]>
    </database>
</sqlMap>