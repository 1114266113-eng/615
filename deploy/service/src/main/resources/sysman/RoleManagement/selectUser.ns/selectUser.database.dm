<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectUser">
    <database id="selectUser" description="" >
        <![CDATA[
            SELECT
                u.user_id,
                u.account,
                u.user_name,
                u.password,
                u.user_status,
                u.create_by,
                u.create_time,
                u.update_by,
                u.update_time,
                u.change_password,
                u.is_deleted,
                u.phone,
                d.id AS department_id,
                d.text AS department_name,
                d.belongto AS parent_department_id,
                d.grade AS department_grade,
                d.address AS department_address,
                d.tel AS department_tel,
                d.email AS department_email
            FROM
                ts_user u
            LEFT JOIN ts_user_department ud ON u.user_id = ud.user_id
            LEFT JOIN ts_department d ON ud.department_id = d.id
            WHERE
                u.is_deleted = 0  
                and u.user_status = 1
                 #if($P.department_name && $P.department_name != '')
              AND d.text LIKE CONCAT('%', :department_name, '%')
              #end
               #if($P.user_name && $P.user_name != '')
              AND u.user_name LIKE CONCAT('%', :user_name, '%')
              #end
            ORDER BY u.user_id;
        ]]>
    </database>
</sqlMap>