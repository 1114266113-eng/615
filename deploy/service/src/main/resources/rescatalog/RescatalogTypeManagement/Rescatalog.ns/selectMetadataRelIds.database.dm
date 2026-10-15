<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectMetadataRelIds" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 查询资料集已存在的元数据关联 metadata_id（发布时防重复插入）
            SELECT metadata_id FROM bdst_catalog_metadata_rel
            WHERE rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>