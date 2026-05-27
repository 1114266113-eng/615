<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectMetaDataType">
    <database id="selectMetaDataType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/27 14:27:15
            SELECT
              id,
              code,
              name,
              grade,
              belongto,
              sequence,
              memo,
              created_user_id,
              created_user_name,
              creation_date,
              last_updated_user_id,
              last_updated_user_name,
              last_updated_date,
              last_updated_ip
            FROM
              bdst_metadata_type
            WHERE
              1=1
            #if ($P.name && $P.name != '')
                AND name LIKE CONCAT('%', :name, '%')
            #end
            ORDER BY grade, sequence
            
        ]]>
    </database>
</sqlMap>