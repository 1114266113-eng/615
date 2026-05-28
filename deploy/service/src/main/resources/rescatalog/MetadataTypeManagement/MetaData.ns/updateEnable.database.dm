<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="updateEnable" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 16:24:12
            update bdst_metadata
            set
              metadata_state = :metadata_state,
              last_updated_user_id = '$S.account',
              last_updated_user_name = '$S.name',
              last_updated_date = now(),
              last_updated_ip = '$S.ip'
            where
              metadata_id = :metadata_id
            
        ]]>
    </database>
</sqlMap>