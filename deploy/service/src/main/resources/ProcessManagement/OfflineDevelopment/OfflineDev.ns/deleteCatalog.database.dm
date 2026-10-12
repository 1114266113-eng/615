<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteCatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)：软删目录/流程/节点（保留运行历史可追溯）
            UPDATE bdst_dev_catalog
            SET
                node_state           = '00',
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>