<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectNoMetaDataByRescatalogId" description="" >
        <![CDATA[
            SELECT
              me.metadata_id,
              me.metadata_state,
              me.metadata_code,
              me.metadata_name,
              me.metadata_name_en,
              me.name_item,
              me.metadata_type,
              me.data_type,
              me.data_length,
              me.data_scale,
              me.unit,
              me.dataitemfmt,
              me.sharescopeid,
              me.sharewayid,
              me.metadata_seq,
              me.metadata_memo,
              me.source_table,
              me.source_system,
              me.created_user_id,
              me.created_user_name,
              me.creation_date,
              me.last_updated_user_id,
              me.last_updated_user_name,
              me.last_updated_date,
              me.last_updated_ip,
              me.metadata_type_id,
              me.is_del
            FROM
              bdst_metadata me
            WHERE
             #if ($P.name && $P.name != '')
                  AND (me.metadata_name LIKE CONCAT('%', :name, '%') 
                       OR me.name_item LIKE CONCAT('%', :name, '%'))
             #end
              #if ($P.rescatalog_record_id && $P.rescatalog_record_id != '')
                NOT EXISTS (
                  SELECT 1 
                  FROM bdst_catalog_metadata_rel_record mt 
                  WHERE mt.metadata_id = me.metadata_id 
                    AND mt.rescatalog_id = :rescatalog_record_id
                )
              #else
                1 = 1
              #end
        ]]>
    </database>
</sqlMap>