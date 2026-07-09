<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="dbconfigRecord">
    <database id="insertRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 16:50:45
            INSERT INTO
              bdst_in_config_record (
                bdst_in_config_record_id,
                bdst_in_config_id,
                data_count,
                success_data_count,
                date_time,
                duration_time,
                created_user_name,
                created_user_id
              )
            VALUES
              (
                '#idLong()',
                :bdst_in_config_id,
                :data_count,
                :success_data_count,
                now(),
                :duration_time,
                '$S.name',
                '$S.account'
              )
        ]]>
    </database>
</sqlMap>