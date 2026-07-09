<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="insertRecordData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 15:30:47
            insert into bdst_in_config_record (bdst_in_config_record_id,bdst_in_config_id,data_count,date_time,success_data_count,created_user_name,created_user_id)
            values (:bdst_in_config_record_id,:bdst_in_config_id,:data_count,now(),0,'$S.name','$S.account')
            
        ]]>
    </database>
</sqlMap>