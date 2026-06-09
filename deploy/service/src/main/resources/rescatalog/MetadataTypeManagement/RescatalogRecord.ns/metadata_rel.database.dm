<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="metadata_rel" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/9 11:20:14
            INSERT INTO
              bdst_catalog_metadata_rel (
                rescatalog_id,
                metadata_id,
                revitem_id,
                metadata_seq,
                memo,
                created_user_id,
                created_user_name,
                creation_date,
                data_type,
                data_item_type,
                data_item_type2,
                data_length,
                data_state,
                data_state_text,
                data_item_memo
              )
            VALUES
              (
                :rescatalog_id,
                :metadata_id,
                :revitem_id,
                :metadata_seq,
                :memo,
                :created_user_id,
                :created_user_name,
                now(),
                :data_type,
                :data_item_type,
                :data_item_type2,
                :data_length,
                :data_state,
                :data_state_text,
                :data_item_memo
              );
        ]]>
    </database>
</sqlMap>