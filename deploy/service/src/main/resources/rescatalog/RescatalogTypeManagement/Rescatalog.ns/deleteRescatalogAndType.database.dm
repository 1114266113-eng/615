<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deleteRescatalogAndType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 16:24:20
            DELETE FROM bdst_catalog_type_rel
            WHERE
              rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>