<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="selectNoUserByRoleId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 16:05:32
            SELECT
              u.user_id,
              u.account,
              u.user_name,
              u.phone,
              u.user_status
            FROM
              ts_user u
            WHERE
              u.is_deleted = 0
              AND u.user_status = 1
              AND NOT EXISTS (
                SELECT 1
                FROM ts_user_role ur
                WHERE ur.user_id = u.user_id
                  AND ur.role_id = :role_id
              )
                #if($P.user_id && $P.user_id != '')
              AND user_id = :user_id
              #end
                 #if($P.user_name && $P.user_name != '')
              AND user_name LIKE CONCAT('%', :user_name, '%')
              #end
            
            
        ]]>
    </database>
</sqlMap>