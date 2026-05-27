<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userAccess">
    <database id="selectUser" description="" >
        <![CDATA[
            SELECT
            u.user_id,
                u.user_name,
                u.account,
                u.create_time,
                u.user_status,
                d.text AS department_name
            FROM
                ts_user u
            LEFT JOIN ts_user_department ud
                ON u.user_id = ud.user_id
            LEFT JOIN ts_department d
                ON ud.department_id = d.id
            WHERE
                u.user_name LIKE CONCAT('%', :userName, '%')
                AND u.account LIKE CONCAT('%', :account, '%')
        ]]>
    </database>
</sqlMap>