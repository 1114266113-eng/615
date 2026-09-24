<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="selectRecord" description="" >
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
                r.file_size,
                r.sheet_name,
                r.header_row,
                r.data_count,
                r.success_count,
                r.fail_count,
                r.import_state,
                r.error_msg,
                r.duration_time,
                r.import_time,
                r.created_user_id,
                r.created_user_name,
                r.created_date,
                r.last_updated_date
            FROM bdst_data_import_record r
            WHERE 1=1
            #if ($P.data_import_record_id && $P.data_import_record_id != '')
                AND r.data_import_record_id = :data_import_record_id
            #end
            #if ($P.rescatalog_id && $P.rescatalog_id != '')
                AND r.rescatalog_id = :rescatalog_id
            #end
            #if ($P.file_name && $P.file_name != '')
                AND r.file_name LIKE CONCAT('%', :file_name, '%')
            #end
            #if ($P.table_code && $P.table_code != '')
                AND r.table_code LIKE CONCAT('%', :table_code, '%')
            #end
            #if ($P.table_name && $P.table_name != '')
                AND r.table_name LIKE CONCAT('%', :table_name, '%')
            #end
            #if ($P.import_mode && $P.import_mode != '')
                AND r.import_mode = :import_mode
            #end
            #if ($P.import_state && $P.import_state != '')
                AND r.import_state = :import_state
            #end
            #if ($P.import_time_begin && $P.import_time_begin != '')
                AND r.import_time >= :import_time_begin
            #end
            #if ($P.import_time_end && $P.import_time_end != '')
                AND r.import_time <= :import_time_end
            #end
            ORDER BY r.import_time DESC
            
        ]]>
    </database>
</sqlMap>