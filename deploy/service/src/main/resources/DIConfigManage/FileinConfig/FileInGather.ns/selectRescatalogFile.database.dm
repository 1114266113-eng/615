<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="selectRescatalogFile" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/17 10:40:20
            SELECT
              *,
              rescatalog_name as origin_file_name
            FROM
              bdst_rescatalog
            WHERE
                  rescatalog_type IN ('03', '04')
        ]]>
    </database>
</sqlMap>