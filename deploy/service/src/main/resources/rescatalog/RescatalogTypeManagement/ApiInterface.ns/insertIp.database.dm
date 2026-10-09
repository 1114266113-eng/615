<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="insertIp" description="新增IP白名单">
        <![CDATA[
            INSERT INTO bdst_api_ip (ip_id, api_id, ip_value, creation_date)
            VALUES (:ip_id, :api_id, :ip_value, :creation_date)
        ]]>
    </database>
</sqlMap>
