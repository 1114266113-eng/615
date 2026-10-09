<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="deleteConditionsByApiId" description="按接口ID删除全部筛选条件">
        <![CDATA[
            DELETE FROM bdst_api_condition WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
