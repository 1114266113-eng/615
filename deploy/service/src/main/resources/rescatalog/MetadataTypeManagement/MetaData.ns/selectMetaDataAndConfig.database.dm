<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="selectMetaDataAndConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/9 14:25:01
            SELECT 
                icr.*  -- 或者列出具体字段
            FROM 
                bdst_in_config_record icr
            INNER JOIN 
                bdst_in_db_config idc ON icr.bdst_in_config_id = idc.in_db_config_id
            INNER JOIN 
                bdst_catalog_metadata_rel cmr ON idc.rescatalog_id = cmr.rescatalog_id
            WHERE 
                cmr.metadata_id = :metadata_id
        ]]>
    </database>
</sqlMap>