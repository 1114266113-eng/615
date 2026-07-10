<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="selectUserByRoleId" description="" >
        <![CDATA[
            SELECT
              u.user_id,
              u.account,
              u.user_name,
              u.phone,
              u.user_status
            FROM
              ts_user_role ur
            INNER JOIN ts_user u ON ur.user_id = u.user_id
            WHERE
              ur.role_id = :role_id
              #if($P.account && $P.account != '')
               AND account LIKE CONCAT('%', :account, '%')
              #end
                 #if($P.user_id && $P.user_id != '')
              AND u.user_id = :user_id
              #end
        ]]>
    </database>
</sqlMap>