<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="selectMetaDataByMetaDataTpyeId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 15:32:55
            SELECT
              metadata_id,
              metadata_state,
              metadata_code,
              metadata_name,
              metadata_name_en,
              name_item,
              metadata_type,
              data_type,
              data_length,
              data_scale,
              unit,
              dataitemfmt,
              sharescopeid,
              sharewayid,
              metadata_seq,
              metadata_memo,
              source_table,
              source_system,
              created_user_id,
              created_user_name,
              creation_date,
              last_updated_user_id,
              last_updated_user_name,
              last_updated_date,
              last_updated_ip,
              metadata_type_id
            FROM
              bdst_metadata
            WHERE 1=1
            #if ($P.id && $P.id != '' && $P.id != '0' && $P.id != 0 )
              AND metadata_type_id = :id
            #end
              #if ($P.source_table && $P.source_table != '')
                AND source_table LIKE CONCAT('%', :source_table, '%')
            #end
              #if ($P.source_system && $P.source_system != '')
                AND source_system LIKE CONCAT('%', :source_system, '%')
            #end
              #if ($P.metadata_name_en && $P.metadata_name_en != '')
                AND metadata_name_en LIKE CONCAT('%', :metadata_name_en, '%')
            #end
              #if ($P.metadata_name && $P.metadata_name != '')
                AND metadata_name LIKE CONCAT('%', :metadata_name, '%')
            #end
              #if ($P.metadata_state && $P.metadata_state != '')
                AND metadata_state = :metadata_state
            #end
            ORDER BY creation_date DESC
             
        ]]>
    </database>
</sqlMap>