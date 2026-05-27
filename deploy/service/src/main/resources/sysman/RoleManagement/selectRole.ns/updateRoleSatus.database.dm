<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="updateRoleSatus" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 10:23:51
            UPDATE
              ts_role
            SET
              enable = :enable
            WHERE
              role_id = :role_id
        ]]>
    </database>
</sqlMap>