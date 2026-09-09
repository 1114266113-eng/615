<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectRescatalogByTableCode" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速创建采集任务：按物理表名校验资料集是否重名
            SELECT
              rescatalog_id,
              rescatalog_name,
              table_code
            FROM
              bdst_rescatalog
            WHERE
              table_code = :table_code
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>