<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectIpsByApiId" description="按接口ID查询IP白名单">
        <![CDATA[
            SELECT ip_id, api_id, ip_value, creation_date
            FROM bdst_api_ip
            WHERE api_id = :api_id
            ORDER BY creation_date ASC
        ]]>
    </database>
</sqlMap>
