<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="deleteDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 10:51:22
            ## 达梦不支持 MySQL 多表 DELETE 语法（DELETE c, f FROM ... JOIN），改用两条独立 DELETE
            DELETE FROM bdst_in_db_fieldmapping WHERE in_db_config_id = :in_db_config_id;
            DELETE FROM bdst_in_db_config       WHERE in_db_config_id = :in_db_config_id;
            
        ]]>
    </database>
</sqlMap>