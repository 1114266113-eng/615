<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="deleteApi" description="删除接口主表">
        <![CDATA[
            DELETE FROM bdst_api_interface WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
