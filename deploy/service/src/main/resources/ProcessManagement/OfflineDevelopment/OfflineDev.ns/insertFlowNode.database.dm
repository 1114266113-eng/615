<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertFlowNode" description="" >
        <![CDATA[
            ## 数据映射文件(database)：插入流程与节点关联行
            INSERT INTO bdst_dev_flow_node (
                flow_id,
                catalog_id,
                pos_x,
                pos_y,
                node_order,
                node_alias,
                creation_date
            ) VALUES (
                :flow_id,
                :catalog_id,
                #if ($P.pos_x) :pos_x #else NULL #end,
                #if ($P.pos_y) :pos_y #else NULL #end,
                #if ($P.node_order) :node_order #else 0 #end,
                #if ($P.node_alias && $P.node_alias != '') :node_alias #else NULL #end,
                now()
            )
            
        ]]>
    </database>
</sqlMap>