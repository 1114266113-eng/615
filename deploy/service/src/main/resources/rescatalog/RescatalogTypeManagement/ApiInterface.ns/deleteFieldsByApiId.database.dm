<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="deleteFieldsByApiId" description="按接口ID删除全部输出字段">
        <![CDATA[
            DELETE FROM bdst_api_field WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
