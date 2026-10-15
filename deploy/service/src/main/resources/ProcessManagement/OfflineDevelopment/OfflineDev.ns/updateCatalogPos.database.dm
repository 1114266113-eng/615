<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogPos" description="" >
        <![CDATA[
            ## 数据映射文件(database)：画布坐标
            UPDATE bdst_dev_catalog
            SET
                pos_x                = :pos_x,
                pos_y                = :pos_y,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>