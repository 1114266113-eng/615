<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaDataType">
    <database id="deleteMetaDataType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 15:15:20
            DELETE FROM bdst_metadata_type
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>