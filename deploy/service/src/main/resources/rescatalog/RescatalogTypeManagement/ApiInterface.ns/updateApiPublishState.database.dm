<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="updateApiPublishState" description="发布/下线接口">
        <![CDATA[
            UPDATE bdst_api_interface SET
              publish_state = :publish_state,
              last_updated_user_id = '$S.account',
              last_updated_date = NOW()
            WHERE api_id = :api_id
        ]]>
    </database>
</sqlMap>
