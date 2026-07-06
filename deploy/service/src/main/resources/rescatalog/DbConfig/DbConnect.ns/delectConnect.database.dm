<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="delectConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 10:36:59
            delete from db_config_connect
            where connect_id = :connect_id
            
        ]]>
    </database>
</sqlMap>