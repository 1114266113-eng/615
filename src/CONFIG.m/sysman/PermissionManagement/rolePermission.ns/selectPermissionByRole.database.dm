<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="rolePermission">
    <database id="selectPermissionByRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/13 09:07:31
            SELECT role_id,role_name,description,role_code,enable FROM ts_role where enable = 0
        ]]>
    </database>
</sqlMap>