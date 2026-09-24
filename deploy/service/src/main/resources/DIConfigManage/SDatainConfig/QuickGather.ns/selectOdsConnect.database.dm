<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectOdsConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速创建采集任务：按连接ID校验系统 ODS 目标连接（ID由配置 hearken.gather.ods.connect-id 指定）
            SELECT
              connect_id,
              connect_name,
              database_type,
              db_schema,
              db_server_ip,
              db_server_port
            FROM
              db_config_connect
            WHERE
              connect_id = :connect_id
            
        ]]>
    </database>
</sqlMap>
