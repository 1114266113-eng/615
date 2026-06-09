<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="queryById" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/2 14:31:07
            select a.*,b.database_type from bdst_rescatalog_record a,db_config_connect b
            where a.rescatalog_record_id = :rescatalog_record_id
            and a.target_connect_id = b.connect_id
            
        ]]>
    </database>
</sqlMap>