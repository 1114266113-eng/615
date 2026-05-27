<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="updateEnable" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 14:57:59
            UPDATE ts_department
            SET
              enable = :enable
            WHERE
              id = :id
            
        ]]>
    </database>
</sqlMap>