<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogFile">
    <database id="selectList" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/18 14:28:28
            select * from bdst_rescatalog_file where rescatalog_id = :rescatalog_id
            order by creation_date desc
        ]]>
    </database>
</sqlMap>