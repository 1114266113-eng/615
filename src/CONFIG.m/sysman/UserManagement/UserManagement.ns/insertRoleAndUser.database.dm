<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="insertRoleAndUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 09:40:52
            INSERT INTO
              ts_user_role ( user_id, role_id, create_by, created_at)
            VALUES
              (:user_id, :role_id, :create_by, now())
        ]]>
    </database>
</sqlMap>