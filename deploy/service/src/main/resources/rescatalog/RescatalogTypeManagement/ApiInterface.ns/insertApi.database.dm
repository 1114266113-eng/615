<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="insertApi" description="新增接口主表">
        <![CDATA[
            INSERT INTO bdst_api_interface (
              api_id, api_name, data_layer, table_code, table_remark,
              api_url, http_method, output_format, content_type,
              async_flag, page_flag, compress_flag, publish_state,
              created_user_id, creation_date, last_updated_user_id, last_updated_date
            ) VALUES (
              :api_id, :api_name, :data_layer, :table_code, :table_remark,
              :api_url, :http_method, :output_format, :content_type,
              :async_flag, :page_flag, :compress_flag, :publish_state,
              '$S.account', :creation_date, '$S.account', :last_updated_date
            )
        ]]>
    </database>
</sqlMap>
