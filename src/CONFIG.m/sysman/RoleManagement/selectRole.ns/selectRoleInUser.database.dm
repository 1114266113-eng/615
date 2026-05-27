<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="selectRoleInUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/13 09:07:31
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
            WHERE 1=1
              AND role_name NOT IN ('系统管理员', '普通用户')
              #if($P.role_id && $P.role_id != '')
              AND role_id = :role_id
              #end
              #if($P.role_name && $P.role_name != '')
              AND role_name LIKE CONCAT('%', :role_name, '%')
              #end
              #if($P.sort && $P.sort != '')
              AND sort = :sort
              #end
              #if($P.remark && $P.remark != '')
              AND remark LIKE CONCAT('%', :role_name, '%')
              #end
        ]]>
    </database>
</sqlMap>