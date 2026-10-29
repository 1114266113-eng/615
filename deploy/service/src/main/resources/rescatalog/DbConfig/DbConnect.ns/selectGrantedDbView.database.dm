<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectGrantedDbView" description="" >
        <![CDATA[
            ## 数据映射文件(database)：按当前登录人查询已授予的数据库查看（人员数据库权限表）
            SELECT
              cu.id,
              cu.connect_id,
              c.connect_name,
              c.database_type,
              c.storage_type,
              c.db_server_ip,
              c.db_server_port,
              c.db_schema,
              c.db_public,
              c.db_username,
              c.db_classify,
              cu.created_user_id AS granted_user_id,
              gu.user_name AS granted_user_name,
              cu.creation_date AS granted_date
            FROM
              db_config_connect_user cu
              INNER JOIN db_config_connect c ON c.connect_id = cu.connect_id
              INNER JOIN ts_user u ON u.user_id = cu.user_id
              LEFT JOIN ts_user gu ON gu.account = cu.created_user_id
            WHERE
              u.account = :account
              #if($P.connect_name && $P.connect_name != '')
                AND c.connect_name LIKE CONCAT('%', :connect_name, '%')
              #end
            ORDER BY cu.creation_date DESC
            
        ]]>
    </database>
</sqlMap>