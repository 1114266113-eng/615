<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="selectErrorByRecordId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/23
            SELECT
                data_import_record_error_id,
                data_import_record_id,
                row_no,
                row_data,
                error_msg,
                created_date
            FROM bdst_data_import_record_error
            WHERE data_import_record_id = :data_import_record_id
            ORDER BY row_no ASC
            
        ]]>
    </database>
</sqlMap>