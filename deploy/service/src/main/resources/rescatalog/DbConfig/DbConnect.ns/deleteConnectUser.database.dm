<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="deleteConnectUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除某数据源连接的全部可查看人员
            DELETE FROM db_config_connect_user
            WHERE connect_id = :connect_id
            
        ]]>
    </database>
</sqlMap>