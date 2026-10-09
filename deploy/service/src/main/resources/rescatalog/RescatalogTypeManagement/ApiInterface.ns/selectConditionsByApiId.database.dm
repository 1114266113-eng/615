<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectConditionsByApiId" description="按接口ID查询筛选条件树(扁平)">
        <![CDATA[
            SELECT condition_id, api_id, parent_id, node_kind, logic,
                   field_name, operator, condition_value, connector, condition_seq
            FROM bdst_api_condition
            WHERE api_id = :api_id
            ORDER BY condition_seq ASC
        ]]>
    </database>
</sqlMap>
