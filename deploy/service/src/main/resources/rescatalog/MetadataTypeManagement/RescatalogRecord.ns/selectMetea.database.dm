<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="selectMetea" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/2 14:34:38
            select a.rescatalog_id,b.*, b.metadata_code as name_item
            from bdst_catalog_metadata_rel_record a,bdst_metadata b
            where a.metadata_id = b.metadata_id
            and a.rescatalog_id = :rescatalog_record_id
        ]]>
    </database>
</sqlMap>