<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogData">
    <database id="getRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/8 10:41:10
            select * from bdst_rescatalog where rescatalog_id = :rescatalog_id
        ]]>
    </database>
</sqlMap>