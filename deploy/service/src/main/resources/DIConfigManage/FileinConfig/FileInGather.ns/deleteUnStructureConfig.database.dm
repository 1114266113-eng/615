<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="deleteUnStructureConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 16:15:11
            delete from bdst_in_file_config
            where in_file_config_id = :in_file_config_id
            
        ]]>
    </database>
</sqlMap>