<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="queryclomn" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/9 11:19:36
            select * from bdst_catalog_metadata_rel_record
            where rescatalog_id = :rescatalog_record_id
        ]]>
    </database>
</sqlMap>