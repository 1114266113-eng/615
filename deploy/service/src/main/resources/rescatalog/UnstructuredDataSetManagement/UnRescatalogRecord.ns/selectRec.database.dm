<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnRescatalogRecord">
    <database id="selectRec" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 14:09:06
            select a.* from bdst_rescatalog_record a
            where a.rescatalog_record_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>