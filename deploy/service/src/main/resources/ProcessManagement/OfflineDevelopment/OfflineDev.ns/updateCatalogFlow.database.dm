<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateCatalogFlow" description="" >
        <![CDATA[
            ## 数据映射文件(database)：节点归属的作业流程（画布成员标记）
            ## 入参 flow_id 传空串表示解除引用（节点从流程画布移除、且它的家在别的目录下时用）；
            ## 传流程ID表示本流程引用该节点（节点在树上位置不变，只是出现在本流程画布上）
            UPDATE bdst_dev_catalog
            SET
                flow_id              = #if ($P.flow_id && $P.flow_id != '') :flow_id #else NULL #end,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>