<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="deleteMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 15:52:30
            DELETE FROM bdst_metadata
            WHERE
              metadata_id = :metadata_id
        ]]>
    </database>
</sqlMap>