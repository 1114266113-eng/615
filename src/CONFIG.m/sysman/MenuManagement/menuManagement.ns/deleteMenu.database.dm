<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="deleteMenu" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:33:48
            DELETE FROM ts_resource
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>