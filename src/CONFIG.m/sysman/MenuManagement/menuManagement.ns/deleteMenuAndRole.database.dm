<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="deleteMenuAndRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:48:09
            DELETE FROM ts_role_resource
            WHERE
              resource_id = :id
        ]]>
    </database>
</sqlMap>