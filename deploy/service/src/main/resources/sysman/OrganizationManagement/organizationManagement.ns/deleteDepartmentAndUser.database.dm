<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="deleteDepartmentAndUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 11:48:22
            DELETE FROM ts_user_department
            WHERE
              department_id = :department_id
              
        ]]>
    </database>
</sqlMap>