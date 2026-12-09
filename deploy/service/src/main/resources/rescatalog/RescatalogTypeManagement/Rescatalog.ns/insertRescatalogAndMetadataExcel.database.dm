<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="insertExcelMetadata" description="Excel 导入时新建 bdst_metadata 字段" >
        <![CDATA[
            INSERT INTO
              bdst_metadata (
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
              )
            VALUES
              (
                :metadata_id,
                '20',
                :metadata_code,
                :metadata_name,
                null,
                null,
                'EXCEL',
                :data_type,
                :data_length,
                null,
                null,
                'Excel 导入字段',
                null,
                null,
                '$S.account',
                '$S.name',
                NOW(),
                '$S.account',
                '$S.name',
                NOW(),
                '$S.ip',
                null,
                '0'
              )
        ]]>
    </database>
</sqlMap>
