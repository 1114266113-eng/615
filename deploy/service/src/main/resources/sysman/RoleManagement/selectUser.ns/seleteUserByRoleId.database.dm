<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectUser">
    <database id="seleteUserByRoleId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 15:10:04
            SELECT
              user_role_id,
              user_id,
              role_id,
              create_by,
              created_at
            FROM
              ts_user_role
              WHERE
                role_id = :role_id
        ]]>
    </database>
</sqlMap>