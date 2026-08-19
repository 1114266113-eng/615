<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="businessSystem">
    <database id="selectBusinessSystem" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/7 10:19:16
            SELECT
              business_system_code,
              business_system_name,
              created_user_name,
              created_date,
              last_updated_date
            FROM
              business_system
            WHERE 1=1
              #if ($P.business_system_name && $P.business_system_name != '')
                AND business_system_name LIKE CONCAT('%', :business_system_name, '%')
              #end
              order by created_date desc
        ]]>
    </database>
</sqlMap>