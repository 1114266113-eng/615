<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectUser">
    <database id="insetUserAndRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 15:29:45
            INSERT INTO
              ts_user_role ( user_id, role_id,  created_at)
            VALUES
              ( :user_id, :role_id, now())
        ]]>
    </database>
</sqlMap>