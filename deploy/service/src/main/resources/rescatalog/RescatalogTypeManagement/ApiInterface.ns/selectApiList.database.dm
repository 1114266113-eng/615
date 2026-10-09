<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectApiList" description="数据API接口列表">
        <![CDATA[
            SELECT
              a.api_id,
              a.api_name,
              a.data_layer,
              a.table_code,
              a.table_remark,
              a.api_url,
              a.http_method,
              a.output_format,
              a.content_type,
              a.async_flag,
              a.page_flag,
              a.compress_flag,
              a.publish_state,
              a.creation_date,
              a.last_updated_date,
              (
                SELECT LISTAGG(f.field_name, ', ') WITHIN GROUP (ORDER BY f.field_seq)
                FROM bdst_api_field f
                WHERE f.api_id = a.api_id
              ) AS params
            FROM
              bdst_api_interface a
            WHERE 1=1
              #if ($P.api_name && $P.api_name != '')
                AND a.api_name LIKE CONCAT('%', :api_name, '%')
              #end
              #if ($P.data_layer && $P.data_layer != '')
                AND a.data_layer = :data_layer
              #end
              #if ($P.publish_state && $P.publish_state != '')
                AND a.publish_state = :publish_state
              #end
            ORDER BY a.creation_date DESC
        ]]>
    </database>
</sqlMap>
