<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectVisibleConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)：按人员查询其可查看的数据源连接（数据表）
            SELECT
              c.connect_id,
              c.database_type,
              c.connect_name,
              c.db_server_ip,
              c.db_server_port,
              c.db_username,
              c.database_driver,
              c.db_classify,
              c.db_schema,
              c.db_public,
              c.database_driver_jar,
              c.url_config,
              c.storage_type,
              c.created_user_name,
              c.creation_date,
              c.last_updated_date
            FROM
              db_config_connect c
            WHERE
              c.connect_id IN (
                SELECT cu.connect_id
                FROM db_config_connect_user cu
                WHERE cu.user_id = :user_id
              )
              #if($P.connect_name && $P.connect_name != '')
                AND c.connect_name LIKE CONCAT('%', :connect_name, '%')
              #end
            ORDER BY c.last_updated_date DESC
            
        ]]>
    </database>
</sqlMap>