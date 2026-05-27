<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="selectUser" description="" >
        <![CDATA[
                SELECT
                    u.user_id,
                    u.user_name,
                    u.account,
                    u.create_time,
                    u.user_status,
                    u.phone,
            
                    d.text AS department_name,
                    d.id AS department_id,
                    u.remark,
                    u.is_network
                FROM ts_user u
                LEFT JOIN ts_user_department ud
                    ON u.user_id = ud.user_id
                LEFT JOIN ts_department d
                    ON ud.department_id = d.id
                WHERE is_deleted = 0
            
                #if ($P.user_name && $P.user_name != '')
                    and u.user_name like CONCAT('%', :user_name, '%')
                #end
            
                #if ($P.account && $P.account != '')
                    and u.account like CONCAT('%', :account, '%')
                #end
            
                #if ($P.departmentIds)
                and FIND_IN_SET(d.id, :departmentIds)
                #end
        ]]>
    </database>
</sqlMap>