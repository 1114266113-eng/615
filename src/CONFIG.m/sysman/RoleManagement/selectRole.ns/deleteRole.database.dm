<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="deleteRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 15:20:59
            DELETE FROM ts_role
            WHERE
              role_id = :role_id 
        ]]>
    </database>
</sqlMap>