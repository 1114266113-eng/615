<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="selectRoleEnableAll" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/22 09:16:40
            SELECT
              role_id,
              role_name,
              description,
              role_code,
              enable,
              sort,
              remark
            FROM
              ts_role
            WHERE
              enable = 1
              #if($P.role_id && $P.role_id != '')
              AND role_id = :role_id
              #end
              #if($P.role_name && $P.role_name != '')
              AND role_name LIKE CONCAT('%', :role_name, '%')
              #end
        ]]>
    </database>
</sqlMap>