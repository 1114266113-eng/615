<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogOwner" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点责任人（只存 account，不存姓名）
            UPDATE bdst_dev_catalog
            SET
                owner_id             = :owner_id,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>