<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogMsg">
    <database id="get" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/23 11:37:55
            select rescatalog_id,rescatalog_name,memo from 
            bdst_rescatalog order by creation_date desc
        ]]>
    </database>
</sqlMap>