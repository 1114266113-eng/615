<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="insertRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/23
            INSERT INTO bdst_data_import_record (
                data_import_record_id,
                rescatalog_id,
                rescatalog_code,
                rescatalog_name,
                rescatalog_type_id,
                import_mode,
                table_source,
                table_code,
                table_name,
                table_remark,
                target_connect_id,
                create_table_flag,
                file_id,
                file_name,
                file_path,
                file_size,
                sheet_name,
                header_row,
                data_count,
                field_mapping,
                import_state,
                created_user_id,
                created_user_name,
                import_time,
                created_date
            ) VALUES (
                :data_import_record_id,
                :rescatalog_id,
                :rescatalog_code,
                :rescatalog_name,
                :rescatalog_type_id,
                :import_mode,
                :table_source,
                :table_code,
                :table_name,
                :table_remark,
                :target_connect_id,
                :create_table_flag,
                :file_id,
                :file_name,
                :file_path,
                :file_size,
                :sheet_name,
                :header_row,
                :data_count,
                :field_mapping,
                :import_state,
                :created_user_id,
                :created_user_name,
                now(),
                now()
            )
            
        ]]>
    </database>
</sqlMap>