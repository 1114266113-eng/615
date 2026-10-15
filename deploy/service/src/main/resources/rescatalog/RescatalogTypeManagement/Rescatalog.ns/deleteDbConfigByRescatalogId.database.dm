<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deleteDbConfigByRescatalogId" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 按资料集ID级联删除采集任务配置及字段映射
            DELETE FROM bdst_in_db_fieldmapping WHERE in_db_config_id IN (
                SELECT in_db_config_id FROM bdst_in_db_config WHERE rescatalog_id = :rescatalog_record_id
            );
            DELETE FROM bdst_in_db_config WHERE rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>