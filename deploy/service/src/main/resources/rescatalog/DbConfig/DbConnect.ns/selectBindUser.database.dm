<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectBindUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)：权限绑定人员（仅返回必要字段，不含密码）
            SELECT
              u.user_id,
              u.account,
              u.user_name,
              d.text AS department_name
            FROM
              ts_user u
              LEFT JOIN ts_user_department ud ON ud.user_id = u.user_id
              LEFT JOIN ts_department d ON d.id = ud.department_id
            WHERE
              u.is_deleted = 0
              AND u.user_status = 1
              #if ($P.user_name && $P.user_name != '')
                AND u.user_name LIKE CONCAT('%', :user_name, '%')
              #end
              #if ($P.department_name && $P.department_name != '')
                AND d.text LIKE CONCAT('%', :department_name, '%')
              #end
            ORDER BY u.user_name
            
        ]]>
    </database>
</sqlMap>