<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userPermisson">
    <database id="deleteUserAndPermisson" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 16:29:08
            DELETE FROM ts_user_resource
            WHERE
              user_id = :user_id
        ]]>
    </database>
</sqlMap>