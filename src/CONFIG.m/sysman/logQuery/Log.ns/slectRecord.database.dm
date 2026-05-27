<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Log">
    <database id="slectRecord" description="" >
        <![CDATA[
            SELECT
              r.id,
              r.account,
              r.user_name,
              r.content,
              r.create_time,
              r.ip,
              d.text AS unit,  
              r.log_type
            FROM
              ts_user_record r
            LEFT JOIN ts_user u ON r.account = u.account  
            LEFT JOIN ts_user_department ud ON u.user_id = ud.user_id 
            LEFT JOIN ts_department d ON ud.department_id = d.id  
            WHERE
              1 = 1
              #if($P.log_type && $P.log_type != '')
              AND log_type = :log_type
              #end
              #if($P.start_time && $P.start_time != '')
              AND r.create_time >= :start_time
              #end
              #if($P.end_time && $P.end_time != '')
              AND r.create_time <= :end_time
              #end
              #if($P.account && $P.account != '')
              AND r.account LIKE CONCAT('%', :account, '%')
              #end
                #if($P.unit && $P.unit != '')
              AND d.text LIKE CONCAT('%', :unit, '%')
              #end
              #if($P.user_name && $P.user_name != '')
              AND r.user_name LIKE CONCAT('%', :user_name, '%')
              #end
               ORDER BY r.create_time DESC
        ]]>
    </database>
</sqlMap>