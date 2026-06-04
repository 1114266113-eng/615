<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConfig">
    <database id="insertDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/3 09:32:17
            INSERT INTO
              db_config_code (code, text, sequence, memo, database_driver_jar, database_driver, database_driver_jar_name,url_config)
            VALUES
              (
                '#idString()',
                :text,
                :sequence,
                :memo,
                :database_driver_jar,
                :database_driver,
                :database_driver_jar_name,
                :url_config
              )
        ]]>
    </database>
</sqlMap>