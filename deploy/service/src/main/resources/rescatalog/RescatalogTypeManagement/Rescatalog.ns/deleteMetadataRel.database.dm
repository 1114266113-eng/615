<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deleteMetadataRel" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 删除资料集-元数据关联表 bdst_catalog_metadata_rel
            DELETE FROM bdst_catalog_metadata_rel
            WHERE
              rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>