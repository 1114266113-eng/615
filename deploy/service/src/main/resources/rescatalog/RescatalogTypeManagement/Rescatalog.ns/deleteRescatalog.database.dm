<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deleteRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 14:22:24
            DELETE FROM bdst_rescatalog_record
            WHERE
            
              rescatalog_record_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>