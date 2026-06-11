<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="MetaData">
    <database id="selectByIdAndCodeAndType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/11 16:50:06
            SELECT
              *
            FROM
              bdst_metadata
            WHERE
              data_type = :data_type
              AND metadata_code = :metadata_code
              AND metadata_type_id = :id
            
        ]]>
    </database>
</sqlMap>