<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectConnectUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)：某数据源连接已绑定的可查看人员
            SELECT
              u.user_id,
              u.account,
              u.user_name
            FROM
              db_config_connect_user cu
              INNER JOIN ts_user u ON u.user_id = cu.user_id
            WHERE
              cu.connect_id = :connect_id
            ORDER BY u.user_name
            
        ]]>
    </database>
</sqlMap>