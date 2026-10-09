<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectFieldsByApiId" description="按接口ID查询输出字段">
        <![CDATA[
            SELECT field_id, api_id, field_name, field_alias, field_type, field_desc, field_seq
            FROM bdst_api_field
            WHERE api_id = :api_id
            ORDER BY field_seq ASC
        ]]>
    </database>
</sqlMap>
