<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConnect">
    <database id="deleteFileConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 11:13:20
            delete from bdst_storage_connect
            where
                storage_id = :storage_id
            
        ]]>
    </database>
</sqlMap>