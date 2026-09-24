<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="updateRecordStart" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/23
            UPDATE bdst_data_import_record
            SET
                import_state = '10',
                data_count = :data_count,
                error_msg = null,
                last_updated_date = now()
            WHERE data_import_record_id = :data_import_record_id
            
        ]]>
    </database>
</sqlMap>