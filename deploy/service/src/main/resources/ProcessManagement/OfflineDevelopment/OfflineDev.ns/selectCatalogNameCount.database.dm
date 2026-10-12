<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogNameCount" description="" >
        <![CDATA[
            ## 数据映射文件(database)：同级重名校验
            SELECT
                COUNT(*) AS name_count
            FROM bdst_dev_catalog
            WHERE parent_id = :parent_id
              AND node_name = :node_name
              AND node_state = '10'
            #if ($P.catalog_id && $P.catalog_id != '')
              AND catalog_id <> :catalog_id
            #end
            
        ]]>
    </database>
</sqlMap>