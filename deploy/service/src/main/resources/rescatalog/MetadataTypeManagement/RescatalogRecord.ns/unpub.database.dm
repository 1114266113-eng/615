<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogRecord">
    <database id="unpub" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 资料集撤回：发布状态改回未发布(00)
            update bdst_rescatalog_record set rescatalog_state = '00'
            where rescatalog_record_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>