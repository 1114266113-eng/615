<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="updateApi" description="更新接口主表">
        <![CDATA[
            UPDATE bdst_api_interface SET
              api_name = :api_name,
              data_layer = :data_layer,
              table_code = :table_code,
              table_remark = :table_remark,
              api_url = :api_url,
              http_method = :http_method,
              output_format = :output_format,
              content_type = :content_type,
              async_flag = :async_flag,
              page_flag = :page_flag,
              compress_flag = :compress_flag,
              publish_state = :publish_state,
              last_updated_user_id = '$S.account',
              last_updated_date = :last_updated_date
            WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
