<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="updateFileConfigTimeAndDataCount" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/8 11:02:41
            update bdst_rescatalog
            set 
              data_count = :data_count,
              collection_time = now()
            where
              rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>