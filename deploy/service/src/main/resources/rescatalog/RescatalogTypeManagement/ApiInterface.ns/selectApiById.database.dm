<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectApiById" description="按ID查询单条接口主表">
        <![CDATA[
            SELECT
              api_id, api_name, data_layer, table_code, table_remark,
              api_url, http_method, output_format, content_type,
              async_flag, page_flag, compress_flag, publish_state,
              created_user_id, creation_date, last_updated_user_id, last_updated_date
            FROM bdst_api_interface
            WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
