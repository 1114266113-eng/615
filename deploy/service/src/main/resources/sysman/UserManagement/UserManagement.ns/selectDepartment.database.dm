<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="selectDepartment" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 11:07:38
            SELECT
                id,
                belongto,
                text
            FROM ts_department
        ]]>
    </database>
</sqlMap>