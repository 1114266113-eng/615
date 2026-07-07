<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="businessSystem">
    <database id="insertBusinessSystem" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/7 10:17:38
            INSERT INTO
              business_system (business_system_code, business_system_name, created_user_name, created_date, last_updated_date)
            VALUES
              ('#idLong()', :business_system_name, '$P.name', now(), now())
            
        ]]>
    </database>
</sqlMap>