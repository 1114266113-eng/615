<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="updateRecordFinish" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/23
            UPDATE bdst_data_import_record
            SET
                import_state = :import_state,
                data_count = :data_count,
                success_count = :success_count,
                fail_count = :fail_count,
                duration_time = :duration_time,
                error_msg = :error_msg,
                last_updated_date = now()
            WHERE data_import_record_id = :data_import_record_id
            
        ]]>
    </database>
</sqlMap>