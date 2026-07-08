<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="selectNodeByBelongto" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/7 17:07:40
            ## 数据映射文件(database)，创建于2026/5/28 13:39:56
            SELECT
              id,
              belongto
            FROM
              bdst_rescatalog_type
            WHERE
                 belongto = :belongto
            
            
        ]]>
    </database>
</sqlMap>