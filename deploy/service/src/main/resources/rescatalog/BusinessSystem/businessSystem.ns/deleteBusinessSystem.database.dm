<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="businessSystem">
    <database id="deleteBusinessSystem" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/7 10:22:18
            delete from business_system
            where business_system_code = :business_system_code
            
        ]]>
    </database>
</sqlMap>