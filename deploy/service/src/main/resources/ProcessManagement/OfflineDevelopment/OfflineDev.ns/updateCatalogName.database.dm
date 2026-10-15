<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogName" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点改名
            UPDATE bdst_dev_catalog
            SET
                node_name            = :node_name,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>