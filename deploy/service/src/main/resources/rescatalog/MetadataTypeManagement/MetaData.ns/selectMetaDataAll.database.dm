<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="selectMetaDataAll" description="" >
        <![CDATA[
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
              metadata_type_id,
              is_del
            FROM
              bdst_metadata
            ORDER BY
              metadata_id  -- 建议添加排序字段，保证分页结果稳定
            LIMIT 10 OFFSET :size
        ]]>
    </database>
</sqlMap>