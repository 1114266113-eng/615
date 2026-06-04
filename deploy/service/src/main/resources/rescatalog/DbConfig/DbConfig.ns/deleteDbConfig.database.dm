<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConfig">
    <database id="deleteDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/3 15:05:51
            DELETE FROM db_config_code
            WHERE
              code = :code
        ]]>
    </database>
</sqlMap>