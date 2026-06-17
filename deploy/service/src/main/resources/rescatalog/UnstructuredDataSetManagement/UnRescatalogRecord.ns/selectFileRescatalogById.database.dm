<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnRescatalogRecord">
    <database id="selectFileRescatalogById" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/17 17:40:42
            ## 数据映射文件(database)，创建于2026/6/17 17:36:46
            select  
                *
            from 
                bdst_rescatalog_file
                where rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>