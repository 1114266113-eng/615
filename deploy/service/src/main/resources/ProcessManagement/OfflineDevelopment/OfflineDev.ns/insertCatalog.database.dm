<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertCatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增目录 / 流程 / 节点（主键由构件生成后传入，便于同一次请求写 bdst_dev_task）
            INSERT INTO bdst_dev_catalog (
                catalog_id,
                project_id,
                parent_id,
                node_type,
                node_name,
                node_order,
                owner_id,
                memo,
                pos_x,
                pos_y,
                node_state,
                created_user_id,
                creation_date,
                last_updated_user_id,
                last_updated_date
            ) VALUES (
                :catalog_id,
                :project_id,
                :parent_id,
                :node_type,
                :node_name,
                #if ($P.node_order) :node_order #else 0 #end,
                #if ($P.owner_id && $P.owner_id != '') :owner_id #else NULL #end,
                #if ($P.memo && $P.memo != '') :memo #else NULL #end,
                #if ($P.pos_x) :pos_x #else NULL #end,
                #if ($P.pos_y) :pos_y #else NULL #end,
                '10',
                '$S.account',
                now(),
                '$S.account',
                now()
            )
            
        ]]>
    </database>
</sqlMap>