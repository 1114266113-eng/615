<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deleteRescatalogAndMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 16:26:24
            delete from bdst_catalog_metadata_rel_record
            where
              rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>