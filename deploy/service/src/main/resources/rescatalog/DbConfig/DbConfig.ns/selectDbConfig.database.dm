<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConfig">
    <database id="selectDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/3 14:55:28
            SELECT
              code,
              text,
              sequence,
              memo,
              database_driver_jar,
              database_driver,
              database_driver_jar_name,
              url_config,
              storage_type
            FROM
              db_config_code
            WHERE 1=1
              #if ($P.text && $P.text != '')
                AND text LIKE CONCAT('%', :text, '%')
              #end
              #if ($P.memo && $P.memo != '')
                AND memo LIKE CONCAT('%', :memo, '%')
              #end
                #if ($P.code && $P.code != '')
                AND code = :code
              #end
              order by sequence
        ]]>
    </database>
</sqlMap>