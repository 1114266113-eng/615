<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="insertConnectUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增数据源连接-可查看人员
            INSERT INTO
              db_config_connect_user (
                id,
                connect_id,
                user_id,
                created_user_id,
                creation_date
              )
            VALUES
              (
                '#idLong()',
                :connect_id,
                :user_id,
                '$S.account',
                now()
              )
            
        ]]>
    </database>
</sqlMap>