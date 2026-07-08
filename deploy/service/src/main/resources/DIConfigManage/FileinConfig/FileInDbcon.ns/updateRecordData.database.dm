<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="updateRecordData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 15:47:56
            update bdst_in_config_record set 
            duration_time = :duration_time,
            success_data_count = success_data_count + 1,
            where bdst_in_config_record_id = :bdst_in_config_record_id
        ]]>
    </database>
</sqlMap>