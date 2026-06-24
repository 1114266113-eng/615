<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogMsg">
    <database id="getMsg" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/24 10:36:42
            select * from bdst_rescatalog where rescatalog_id = :rescatalog_id
        ]]>
    </database>
</sqlMap>