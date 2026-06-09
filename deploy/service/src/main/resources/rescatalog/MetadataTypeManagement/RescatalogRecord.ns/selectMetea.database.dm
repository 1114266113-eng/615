<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="selectMetea" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/2 14:34:38
            select * from bdst_catalog_metadata_rel
            where rescatalog_id = :rescatalog_record_id
        ]]>
    </database>
</sqlMap>