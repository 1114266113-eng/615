<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConfig">
    <database id="insertConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 09:18:49
            insert into bdst_storage_code
            (   code,
                text,
                sequence,
                memo
            ) 
            values
            (
                '#idString()',
                :text,
                :sequence,
                :memo
            )
        ]]>
    </database>
</sqlMap>