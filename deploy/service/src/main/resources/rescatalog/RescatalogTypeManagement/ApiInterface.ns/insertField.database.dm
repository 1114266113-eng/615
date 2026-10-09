<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="insertField" description="新增输出字段">
        <![CDATA[
            INSERT INTO bdst_api_field (
              field_id, api_id, field_name, field_alias, field_type, field_desc, field_seq
            ) VALUES (
              :field_id, :api_id, :field_name, :field_alias, :field_type, :field_desc, :field_seq
            )
        ]]>
    </database>
</sqlMap>
