<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogMemo" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点描述
            UPDATE bdst_dev_catalog
            SET
                memo                 = :memo,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>