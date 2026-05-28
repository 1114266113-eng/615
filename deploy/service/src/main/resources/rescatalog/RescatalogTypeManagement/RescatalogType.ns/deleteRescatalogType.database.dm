<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="deleteRescatalogType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 13:53:45
            DELETE FROM bdst_rescatalog_type
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>