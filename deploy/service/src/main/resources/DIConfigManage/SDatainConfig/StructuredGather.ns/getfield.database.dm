<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="getfield" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/9 14:41:14
            select * from bdst_in_db_fieldmapping
            where in_db_config_id = :in_db_config_id
        ]]>
    </database>
</sqlMap>