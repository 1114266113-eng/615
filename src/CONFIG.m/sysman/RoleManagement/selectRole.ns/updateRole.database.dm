<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="updateRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 10:43:54
            UPDATE ts_role
            SET
              role_name = :role_name,
              description = :description,
              sort = :sort,
              remark = :remark
            WHERE
              role_id = :role_id
        ]]>
    </database>
</sqlMap>