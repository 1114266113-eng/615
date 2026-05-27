<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="deleteDepartment" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 15:00:22
            DELETE FROM ts_department
            WHERE
              id = :department_id
            
        ]]>
    </database>
</sqlMap>