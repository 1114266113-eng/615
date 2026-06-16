<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConfig">
    <database id="deleteFileConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 09:44:36
            delete from bdst_in_file_config
            where
                code = :code
            
        ]]>
    </database>
</sqlMap>