<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="deleteMenuAndUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:47:40
            DELETE FROM ts_user_resource
            WHERE
              resource_id = :id
        ]]>
    </database>
</sqlMap>