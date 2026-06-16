<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnRescatalogRecord">
    <database id="select" description="" >
        <![CDATA[
            
            select a.rel_id,a.rescatalog_type_id,a.rescatalog_id,b.text,b.id as bdst_rescatalog_type_id,d.*,e.text as storage_type_name 
            from bdst_catalog_type_rel a LEFT JOIN bdst_rescatalog_type b 
            on a.rescatalog_type_id = b.id
            LEFT JOIN bdst_rescatalog_record c on a.rescatalog_id=c.rescatalog_record_id
            LEFT JOIN bdst_storage_connect d on c.storage_id = d.storage_id
            LEFT JOIN ts_dict e on d.storage_type = e.code
            where a.rescatalog_id=:rescatalog_record_id and e.type='storage_code'
            
        ]]>
    </database>
</sqlMap>