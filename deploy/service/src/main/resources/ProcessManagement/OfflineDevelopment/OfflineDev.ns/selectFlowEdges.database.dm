<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowEdges" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程连线
            SELECT
                edge_id,
                flow_id,
                from_node_id,
                to_node_id,
                creation_date
            FROM bdst_dev_flow_edge
            WHERE flow_id = :flow_id
            ORDER BY creation_date ASC
            
        ]]>
    </database>
</sqlMap>