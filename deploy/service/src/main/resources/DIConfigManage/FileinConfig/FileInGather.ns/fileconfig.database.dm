<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="fileconfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/11 09:40:24
            select * from bdst_in_file_config
            where in_file_config_id = :in_file_config_id
        ]]>
    </database>
</sqlMap>