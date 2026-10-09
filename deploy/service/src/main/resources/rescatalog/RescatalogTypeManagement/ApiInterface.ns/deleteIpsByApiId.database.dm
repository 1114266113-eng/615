<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="deleteIpsByApiId" description="按接口ID清空IP白名单">
        <![CDATA[
            DELETE FROM bdst_api_ip WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
