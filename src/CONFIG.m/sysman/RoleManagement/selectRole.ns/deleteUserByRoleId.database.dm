<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="deleteUserByRoleId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 09:51:39
            DELETE FROM ts_user_role
            WHERE
              role_id = :role_id
              and user_id = :user_id
        ]]>
    </database>
</sqlMap>