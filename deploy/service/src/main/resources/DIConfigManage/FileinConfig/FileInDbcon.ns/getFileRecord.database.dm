<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="getFileRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 14:38:57
            select * from bdst_rescatalog_file where rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>