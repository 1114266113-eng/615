<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="insertDepartmentAndUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 09:32:44
            INSERT INTO
              ts_user_department (user_id, department_id)
            VALUES
              (:user_id, :department_id)
        ]]>
    </database>
</sqlMap>