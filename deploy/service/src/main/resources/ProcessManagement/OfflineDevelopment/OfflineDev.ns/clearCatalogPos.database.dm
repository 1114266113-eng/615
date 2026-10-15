<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="clearCatalogPos" description="" >
        <![CDATA[
            ## 数据映射文件(database)：把节点从流程画布上摘下来（只清坐标，节点定义/脚本/调度配置全部保留）
            ## 「从画布移除」不等于「删除节点」：目录树里仍能看到它，之后还能再拖回画布
            UPDATE bdst_dev_catalog
            SET
                pos_x                = NULL,
                pos_y                = NULL,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>