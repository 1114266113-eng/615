<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectPermission">
    <database id="deleteByRoleCode" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 16:16:17
            DELETE FROM ts_role_resource
            WHERE
              role_code = :role_code
        ]]>
    </database>
</sqlMap>