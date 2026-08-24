<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataPush">
    <database id="selectMetadataFields" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/21
            SELECT
              me.metadata_id,
              me.metadata_code,
              me.metadata_name,
              me.name_item,
              me.data_type,
              me.data_length,
              me.data_scale,
              me.dataitemfmt,
              me.metadata_memo,
              mt.data_item_memo
            FROM
              bdst_catalog_metadata_rel_record mt,
              bdst_metadata me
            WHERE
              mt.metadata_id = me.metadata_id
              AND mt.rescatalog_id = :rescatalog_id
              AND me.metadata_state = '20'
            ORDER BY mt.metadata_seq ASC
            
        ]]>
    </database>
</sqlMap>