<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConfig">
    <database id="updateFileConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 09:43:19
            update bdst_in_file_config
            set
                text = :text,
                sequence = :sequence,
                memo = :memo
            where
                code = :code
            
        ]]>
    </database>
</sqlMap>