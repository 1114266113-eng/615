<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="rolePermission">
    <database id="slectRole" description="" >
        <![CDATA[
            SELECT role_id,role_name,description,role_code,enable FROM ts_role
        ]]>
    </database>
</sqlMap>