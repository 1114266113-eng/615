<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="pub" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/4 15:20:11
            update bdst_rescatalog_record set rescatalog_state = '20' 
            where rescatalog_record_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>