<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConfig">
    <database id="updateDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/4 09:17:20
            UPDATE db_config_code
            SET
              text = :text,
              sequence = :sequence,
              memo = :memo,
              database_driver_jar = :database_driver_jar,
              database_driver = :database_driver,
              database_driver_jar_name = :database_driver_jar_name,
              url_config = :url_config
            WHERE
              code = :code
        ]]>
    </database>
</sqlMap>