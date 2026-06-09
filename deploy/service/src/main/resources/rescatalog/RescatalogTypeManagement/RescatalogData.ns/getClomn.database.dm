<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogData">
    <database id="getClomn" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/8 10:43:16
            select * from bdst_catalog_metadata_rel where rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>