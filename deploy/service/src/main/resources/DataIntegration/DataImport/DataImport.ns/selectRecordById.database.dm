<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="selectRecordById" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/23
            SELECT
                r.data_import_record_id,
                r.rescatalog_id,
                r.rescatalog_code,
                r.rescatalog_name,
                r.rescatalog_type_id,
                r.import_mode,
                r.table_source,
                r.table_code,
                r.table_name,
                r.table_remark,
                r.target_connect_id,
                r.create_table_flag,
                r.file_name,
                r.file_path,
                r.file_id,
                r.file_size,
                r.sheet_name,
                r.header_row,
                r.data_count,
                r.success_count,
                r.fail_count,
                r.field_mapping,
                r.import_state,
                r.error_msg,
                r.duration_time,
                r.import_time,
                r.created_user_id,
                r.created_user_name,
                r.created_date,
                r.last_updated_date
            FROM bdst_data_import_record r
            WHERE r.data_import_record_id = :data_import_record_id
            
        ]]>
    </database>
</sqlMap>