<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogParent" description="" >
        <![CDATA[
            ## 数据映射文件(database)：把节点改挂到新的上级（保存流程时「从流程解绑」用）
            UPDATE bdst_dev_catalog
            SET
                parent_id            = :parent_id,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>