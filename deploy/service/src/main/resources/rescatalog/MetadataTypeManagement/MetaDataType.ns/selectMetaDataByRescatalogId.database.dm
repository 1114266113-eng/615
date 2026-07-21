<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaDataType">
    <database id="selectMetaDataByRescatalogId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/21 14:41:06
            SELECT 
                m.metadata_id,
                m.metadata_code,
                m.metadata_name,
                m.metadata_name_en,
                m.name_item,
                m.metadata_type,
                m.data_type,
                m.data_length,
                m.data_scale,
                m.unit,
                m.dataitemfmt,
                m.sharescopeid,
                m.sharewayid,
                m.metadata_seq,
                m.metadata_memo,
                m.source_table,
                m.source_system,
                m.creation_date,
                m.last_updated_date
            FROM 
                bdst_catalog_metadata_rel r
            JOIN 
                bdst_metadata m ON r.metadata_id = m.metadata_id
            WHERE 
                r.rescatalog_id =:rescatalog_id
            ORDER BY 
                m.metadata_seq;
        ]]>
    </database>
</sqlMap>