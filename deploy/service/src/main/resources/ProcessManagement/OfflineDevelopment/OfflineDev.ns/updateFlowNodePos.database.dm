<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateFlowNodePos" description="更新节点在流程画布上的坐标与排序" >
        <![CDATA[
            ## 数据映射文件(database)：更新节点在流程画布上的坐标与排序
            UPDATE bdst_dev_flow_node
            SET
                pos_x      = :pos_x,
                pos_y      = :pos_y,
                node_order = #if ($P.node_order) :node_order #else 0 #end
                #if ($P.node_alias && $P.node_alias != '') , node_alias = :node_alias #end
            WHERE flow_id    = :flow_id
              AND catalog_id = :catalog_id
        ]]>
    </database>
</sqlMap>
