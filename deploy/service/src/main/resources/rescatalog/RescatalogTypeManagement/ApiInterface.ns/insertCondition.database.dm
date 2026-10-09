<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="insertCondition" description="新增筛选条件(树节点扁平行)">
        <![CDATA[
            INSERT INTO bdst_api_condition (
              condition_id, api_id, parent_id, node_kind, logic,
              field_name, operator, condition_value, connector, condition_seq
            ) VALUES (
              :condition_id, :api_id, :parent_id, :node_kind, :logic,
              :field_name, :operator, :condition_value, :connector, :condition_seq
            )
        ]]>
    </database>
</sqlMap>
