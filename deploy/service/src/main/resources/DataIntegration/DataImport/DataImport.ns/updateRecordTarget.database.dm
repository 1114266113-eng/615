<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DataImport">
    <database id="updateRecordTarget" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/9/24
            UPDATE bdst_data_import_record
            SET
                target_connect_id = :target_connect_id,
                last_updated_date = now()
            WHERE data_import_record_id = :data_import_record_id
            
        ]]>
    </database>
</sqlMap>