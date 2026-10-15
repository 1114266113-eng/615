<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteEdgesByNodeId" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除与某节点相关的连线（级联删节点用）
            DELETE FROM bdst_dev_flow_edge
            WHERE from_node_id = :node_id
               OR to_node_id   = :node_id
            
        ]]>
    </database>
</sqlMap>