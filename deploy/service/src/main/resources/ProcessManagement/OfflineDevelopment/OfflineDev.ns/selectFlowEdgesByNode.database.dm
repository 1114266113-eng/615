<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowEdgesByNode" description="" >
        <![CDATA[
            ## 数据映射文件(database)：查询涉及某节点的所有流程连线（删除节点级联判断用）
            SELECT
                edge_id,
                flow_id,
                from_node_id,
                to_node_id
            FROM bdst_dev_flow_edge
            WHERE from_node_id = :catalog_id
               OR to_node_id   = :catalog_id
            
        ]]>
    </database>
</sqlMap>