<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="updateFileCount" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 16:06:18
            update bdst_rescatalog
            set data_count = data_count + 1,
            collection_time = now()
            where rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>